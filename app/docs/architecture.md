# 시스템 아키텍처

현재 구현된 구성(As-Is)과, 이후 프론트엔드까지 컨테이너로 묶어 AWS에 올리는 목표 구성(To-Be)을 정리한다. To-Be는 설계안이며 이번 과제 범위에서는 구현하지 않았다.

draw.io로 편집할 수 있는 원본은 [`architecture.drawio`](./architecture.drawio)이다(3페이지: As-Is, To-Be 1단계, To-Be 2단계). [diagrams.net](https://app.diagrams.net)에서 파일을 열면 된다.

## 1. As-Is: 현재 구현된 구성

백엔드(Spring Boot)와 DB(MySQL)는 Docker Compose로 한 번에 띄우고, 시연용 웹 화면(React)은 개발자 PC에서 `npm run dev`로 따로 실행한다.

```mermaid
flowchart LR
    user["사용자 브라우저<br/>직원 / 총무 관리자"]

    subgraph pc["개발자 PC (호스트)"]
        vite["Vite 개발 서버 :5173<br/>React 화면<br/>npm run dev<br/>/api 요청을 프록시로 전달"]

        subgraph compose["Docker Compose 네트워크 reservation-net"]
            app["app 컨테이너 :8080<br/>Spring Boot 3.5 / Java 21<br/>멀티 스테이지 Dockerfile"]
            mysql[("mysql 컨테이너 :3306<br/>MySQL 8.0<br/>호스트 포트 3307")]
            vol[("볼륨 mysql-data")]
        end
    end

    swagger["Swagger UI<br/>/swagger-ui/index.html"]

    user -->|"화면 접속 localhost:5173"| vite
    vite -->|"/api/** 프록시"| app
    user -->|"API 직접 시험"| swagger
    swagger --> app
    app -->|"JDBC"| mysql
    mysql --- vol
```

### 백엔드 내부 구조 (app 컨테이너)

요청은 인증 필터, 컨트롤러, 서비스, 저장소 순서로 처리되고, 모든 오류는 공통 예외 처리기가 `{status, code, message}` 형식으로 응답한다.

```mermaid
flowchart TB
    req["HTTP 요청<br/>Authorization: Bearer JWT"] --> sec

    subgraph spring["Spring Boot app"]
        sec["Spring Security<br/>JwtAuthenticationFilter<br/>/api/admin/** 는 ADMIN만"]
        ctrl["Controller 계층<br/>Auth / Resource / Reservation<br/>AdminResource / AdminReservation"]
        svc["Service 계층<br/>예약 규칙, 시간 겹침 검증<br/>상태 전이, 비관적 락"]
        repo["Repository 계층<br/>Spring Data JPA"]
        err["GlobalExceptionHandler<br/>공통 오류 응답"]
        seed["DataInitializer<br/>시드 계정, 샘플 자원, 시연용 예약"]

        sec --> ctrl --> svc --> repo
        ctrl -.->|"예외"| err
        svc -.->|"예외"| err
        sec -.->|"401 / 403"| err
        seed --> repo
    end

    repo -->|"JDBC"| db[("MySQL 8<br/>users / resources / reservations")]
```

### 예약 신청 한 건의 처리 흐름

```mermaid
sequenceDiagram
    autonumber
    participant B as 브라우저 (React)
    participant S as Spring Security
    participant C as ReservationController
    participant V as ReservationService
    participant D as MySQL

    B->>S: POST /api/reservations (JWT)
    S->>S: 토큰 검증, 사용자·역할 확인
    S->>C: 인증된 요청 전달
    C->>V: 입력 검증 통과 후 create 호출
    V->>V: 시간 검증 (과거, 종료 이전, 4시간 초과)
    V->>D: 자원 행 비관적 락 조회 (FOR UPDATE)
    V->>V: 자원 상태가 AVAILABLE 인지 확인
    V->>D: 같은 자원의 대기·확정 예약과 시간 겹침 조회
    alt 겹침 있음
        V-->>B: 409 RESERVATION_CONFLICT
    else 겹침 없음
        V->>D: 예약 저장 (회의실 APPROVED, 장비 PENDING)
        V-->>B: 201 Created
    end
```

## 2. To-Be: 목표 구성

### 2-1. 1단계: 프론트엔드까지 Docker Compose로 통합

화면 빌드 결과를 nginx 컨테이너에 담아 서비스하고, 같은 컨테이너가 `/api` 요청을 백엔드로 넘긴다. 이렇게 하면 `docker compose up -d --build` 한 번으로 화면까지 실행된다.

```mermaid
flowchart LR
    user["사용자 브라우저"]

    subgraph compose["Docker Compose 네트워크"]
        web["web 컨테이너 :80<br/>nginx<br/>React 빌드 결과 정적 서비스<br/>/api 는 app 으로 리버스 프록시"]
        app["app 컨테이너 :8080<br/>Spring Boot"]
        mysql[("mysql 컨테이너<br/>MySQL 8.0")]
        vol[("볼륨 mysql-data")]
    end

    user -->|"HTTP :80"| web
    web -->|"/api/**"| app
    app --> mysql
    mysql --- vol
```

변경 사항은 frontend용 멀티 스테이지 Dockerfile(Node에서 빌드 후 nginx에 복사), nginx 설정, `docker-compose.yml`에 web 서비스 추가 정도이다. 같은 도메인에서 화면과 API를 함께 내주므로 CORS 설정이 필요 없다.

### 2-2. 2단계: AWS 호스팅

컨테이너 이미지를 ECR에 올리고 ECS Fargate로 실행한다. DB는 컨테이너 대신 관리형 RDS를 쓰고, 비밀 값은 Secrets Manager로 분리한다.

```mermaid
flowchart TB
    user["사용자 브라우저"] -->|"HTTPS"| r53["Route 53<br/>도메인"]
    r53 --> alb

    subgraph aws["AWS 리전"]
        subgraph vpc["VPC"]
            subgraph pub["퍼블릭 서브넷"]
                alb["ALB<br/>HTTPS 종료<br/>ACM 인증서"]
            end

            subgraph priv["프라이빗 서브넷"]
                web["ECS Fargate<br/>web 서비스<br/>nginx + React 빌드"]
                app["ECS Fargate<br/>app 서비스<br/>Spring Boot"]
                rds[("RDS for MySQL 8<br/>자동 백업")]
            end
        end

        ecr["ECR<br/>web / app 이미지 저장소"]
        sm["Secrets Manager<br/>DB 비밀번호, JWT_SECRET"]
        cw["CloudWatch Logs<br/>애플리케이션 로그"]
    end

    alb -->|"/ (화면)"| web
    alb -->|"/api/*"| app
    app -->|"JDBC"| rds
    ecr -.->|"이미지 배포"| web
    ecr -.->|"이미지 배포"| app
    sm -.->|"환경변수 주입"| app
    app -.-> cw
    web -.-> cw

    dev["개발자"] -->|"git push"| gh["GitHub Actions<br/>빌드, 이미지 push, 배포"]
    gh -->|"docker push"| ecr
```

대안으로 화면만 S3와 CloudFront로 서비스하고 `/api/*`만 ALB로 보내는 구성도 가능하다. 비용과 관리 부담이 더 작지만, 이번에는 "프론트엔드도 도커로 띄운다"는 방향에 맞춰 컨테이너 방식으로 그렸다.

## 3. As-Is와 To-Be 비교

| 항목 | As-Is (현재) | To-Be 1단계 | To-Be 2단계 (AWS) |
|---|---|---|---|
| 화면 실행 | 개발 PC에서 `npm run dev` | nginx 컨테이너 | ECS Fargate의 nginx 컨테이너 |
| 백엔드 실행 | Docker Compose app | Docker Compose app | ECS Fargate |
| DB | Docker Compose의 MySQL 컨테이너 | 동일 | RDS for MySQL |
| 진입점 | 화면 5173, API 8080 | 80 포트 하나 | ALB와 도메인, HTTPS |
| 비밀 값 | `.env` 파일 | `.env` 파일 | Secrets Manager |
| 배포 방식 | 수동 실행 | `docker compose up` | GitHub Actions와 ECR |
| 로그 | `docker compose logs` | 동일 | CloudWatch Logs |

## 4. 전환할 때 필요한 작업과 주의점

1. frontend 멀티 스테이지 Dockerfile과 nginx 설정 작성, `docker-compose.yml`에 web 서비스 추가
2. 현재 JPA 설정은 `ddl-auto=update`이므로, RDS에서는 Flyway 같은 마이그레이션 도구로 스키마 변경을 관리
3. 시드 계정과 시연용 예약은 개발·시연용이므로 운영 환경에서는 끄거나 별도 프로필로 분리
4. `JWT_SECRET`과 DB 비밀번호는 환경변수가 아닌 Secrets Manager에서 주입
5. 화면의 JWT 저장 위치(localStorage)는 운영에서는 HttpOnly 쿠키 방식 등을 재검토
6. DB는 프라이빗 서브넷에 두고 앱 서비스의 보안 그룹에서만 접근을 허용
