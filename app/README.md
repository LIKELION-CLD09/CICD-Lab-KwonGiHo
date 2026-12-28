# 사내 회의실 · 공용 장비 예약 관리 시스템

> `(주)라이온테크` 총무팀 의뢰 프로젝트 — 공유 자원(회의실/장비)의 이중 예약·노쇼·미반납 문제를 해결하기 위한 예약 관리 백엔드 시스템 (시연용 웹 화면 포함)

**작동 시연 영상**: [https://youtu.be/Mge25zvjxdM](https://youtu.be/Mge25zvjxdM)

---

## 1. 프로젝트 정보
- **개발자**: 권기호
- **개발 기간**: 2026.12.04 (금) ~ 2026.12.11 (금)
- **GitHub Repository**: `LIKELION-CLD09/Proj-Part2-KwonGiHo`

---

## 2. 기술 스택 및 선택 이유
| 영역 | 사용 기술 | 선택 / 설계 이유 |
|---|---|---|
| Backend | Java 21, Spring Boot 3.5 | 과제 요구 버전. 계층(Controller·Service·Repository)을 나누고 업무 규칙은 Service에 둔다 |
| Data / Auth | MySQL 8, Spring Data JPA, Spring Security(JWT, 무상태) | 세션 상태를 서버에 두지 않아 컨테이너 재기동에 강하고 Swagger에서 토큰만 넣으면 바로 시험할 수 있다. 비밀번호는 BCrypt 해시 |
| Docs | Swagger (springdoc OpenAPI) | 모든 API를 JWT 인증 포함해 바로 호출·검증 |
| Infra | Docker, Docker Compose | 멀티 스테이지 Dockerfile로 이미지를 줄이고, 앱과 MySQL을 명령 한 번으로 기동 |
| Frontend | Vite, React 18 | 시연용 웹 화면. 백엔드 API만으로 동작하며 `/api`는 개발 서버 프록시로 전달 |

---

## 3. 실행 방법

### 3-1. 백엔드 (Docker Compose 원클릭 실행)

```bash
# 1. 저장소 클론 및 이동
git clone https://github.com/LIKELION-CLD09/Proj-Part2-KwonGiHo.git
cd Proj-Part2-KwonGiHo

# 2. 환경변수 파일 만들기 (.env 는 커밋하지 않는다)
cp .env.example .env          # Windows PowerShell: Copy-Item .env.example .env

# 3. 빌드 및 실행
docker compose down -v
docker compose up -d --build

# 4. 정상 기동 확인
docker compose ps
docker compose logs -f app
```

- **API 주소**: `http://localhost:8080`
- **Swagger UI 주소**: `http://localhost:8080/swagger-ui/index.html`
- MySQL은 호스트 3307번 포트로 열려 있다(컨테이너 내부 3306).

### 3-2. 웹 화면 (선택, 시연용)
백엔드가 떠 있는 상태에서 Node.js 18 이상으로 실행한다.

```bash
cd frontend
npm install
npm run dev
```

브라우저에서 `http://localhost:5173`을 연다. Windows PowerShell에서 `npm`이 "스크립트를 실행할 수 없습니다"로 막히면 같은 창에서 `Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass`를 먼저 실행한다.

### 초기 테스트 계정 안내
`.env.example`을 그대로 복사했을 때의 값이다. `.env`에서 바꾸면 해당 값이 적용된다.

| 역할 | 이메일 | 비밀번호 | 비고 |
|---|---|---|---|
| 총무 관리자 (`ADMIN`) | `admin@liontech.com` | `change-me-admin` | 자원 관리, 승인/반려, 이용 완료·노쇼 처리 |
| 일반 직원 (`USER`) | `user@liontech.com` | `change-me-user` | 예약 신청, 본인 예약 조회·취소 |
| 일반 직원 2 (`USER`) | 직접 회원가입 | 직접 입력 | 타인 예약 접근·취소 차단(403) 검증용. 화면의 회원가입 또는 `POST /api/auth/signup` 사용 |

---

## 4. 구현 범위 요약 (필수 / 권장 / 선택)

| 우선순위 | 기능 항목 | 구현 여부 | 비고 / 설계 포인트 |
|:---:|---|:---:|---|
| 필수 | 회원가입 · 로그인 · 권한(`USER`/`ADMIN`) 분리 | ✅ | JWT, 가입 계정은 항상 USER, `/api/admin/**`는 ADMIN만 |
| 필수 | 공유 자원(회의실/장비) 등록 · 조회 · 상태 관리 | ✅ | 소프트 삭제, 예약이 남은 자원의 점검·비활성화는 409로 차단 |
| 필수 | 예약 신청 · 과거/점검중 차단 · **이중 예약 차단** | ✅ | 겹침 조건 `기존.시작 < 신규.종료 AND 기존.종료 > 신규.시작`, 맞닿는 시간은 허용, 자원 행 비관적 락 |
| 필수 | 예약 조회 · 본인 취소(403 방어) · 관리자 승인/반려/반납/노쇼 | ✅ | 상태 전이 검증, 회의실 즉시 확정 / 장비 승인 대기 |
| 권장 | 입력값 검증(`@Valid`) & 공통 예외 응답(`400/401/403/404/409`) | ✅ | 모든 오류를 `{status, code, message}` 형식으로 응답 |
| 권장 | 조건 필터 · 검색 · 페이징 + Swagger 문서화 | ✅ | 유형·상태·인원·키워드 검색, 페이지 범위 검증 |
| 권장 | Multi-stage Dockerfile + Docker Compose 원클릭 실행 | ✅ | healthcheck 기반 기동 순서, 전용 네트워크 |
| 선택 | 시연용 웹 화면 · 자원별 일정 조회 API | ✅ | 직원: 예약하기·내 예약, 관리자: 승인 대기·예약 현황·노쇼 현황·자원 관리 |

---

## 5. 설계 및 회고 문서 목록
- [요구사항 정리표 & 정책 정의](./docs/requirements.md)
- [데이터베이스 ERD](./docs/erd.md)
- [시스템 아키텍처 (As-Is / To-Be)](./docs/architecture.md)
- [API 명세서](./docs/api.md)
- [트러블슈팅 & 프로젝트 회고](./docs/RETROSPECTIVE.md)
