# ERD

```mermaid
erDiagram
    USERS ||--o{ RESERVATIONS : "신청"
    RESOURCES ||--o{ RESERVATIONS : "대상"

    USERS {
        bigint id PK
        varchar email UK "NOT NULL"
        varchar password "BCrypt, NOT NULL"
        varchar name "NOT NULL"
        varchar role "USER, ADMIN"
        datetime created_at
    }
    RESOURCES {
        bigint id PK
        varchar name "NOT NULL"
        varchar type "ROOM, EQUIPMENT"
        varchar status "AVAILABLE, MAINTENANCE, UNAVAILABLE"
        varchar description
        varchar location "NOT NULL"
        int capacity "ROOM 전용"
        varchar amenities "ROOM 전용"
        varchar model_name "EQUIPMENT 전용, 분류·모델명"
        varchar serial_number UK "EQUIPMENT 전용"
        boolean deleted "소프트 삭제"
        datetime created_at
        datetime updated_at
    }
    RESERVATIONS {
        bigint id PK
        bigint user_id FK "NOT NULL"
        bigint resource_id FK "NOT NULL"
        datetime start_at "NOT NULL"
        datetime end_at "NOT NULL"
        varchar purpose "NOT NULL"
        varchar status "PENDING, APPROVED, REJECTED, CANCELED, COMPLETED, NO_SHOW"
        varchar reject_reason
        datetime created_at
        datetime updated_at
    }
```

## 설계 결정
- 회의실과 장비는 `resources` 한 테이블에 두고 `type`으로 구분한다. 유형별 항목은 NULL을 허용하며 애플리케이션에서 검증한다.
- enum 값은 문자열로 저장한다.
- 중복 검사를 위해 `reservations(resource_id, start_at, end_at)` 인덱스를 둔다.
- 자원은 `deleted` 값으로 비활성화하고 행을 지우지 않는다.
