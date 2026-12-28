# API 명세

기본 경로: `/api`
인증: `Authorization: Bearer {token}`
날짜 형식: `2026-12-07T10:00:00` (Asia/Seoul)

## 인증
| 메서드 | 경로 | 권한 | 설명 | 성공 | 주요 오류 |
|---|---|---|---|---|---|
| POST | /api/auth/signup | 누구나 | 회원가입 | 201 | 400, 409 |
| POST | /api/auth/login | 누구나 | 로그인, 토큰 발급 | 200 | 400, 401 |

## 자원
| 메서드 | 경로 | 권한 | 설명 | 성공 | 주요 오류 |
|---|---|---|---|---|---|
| GET | /api/resources | 로그인 | 목록·검색 (type, status, minCapacity, keyword, page, size) | 200 | 400 |
| GET | /api/resources/{id} | 로그인 | 상세 | 200 | 404 |
| POST | /api/admin/resources | ADMIN | 등록 | 201 | 400, 409 |
| PUT | /api/admin/resources/{id} | ADMIN | 정보 수정 | 200 | 400, 404, 409 |
| PATCH | /api/admin/resources/{id}/status | ADMIN | 상태 변경 | 200 | 400, 404, 409 |
| DELETE | /api/admin/resources/{id} | ADMIN | 비활성화(소프트 삭제) | 204 | 404, 409 |

## 예약
| 메서드 | 경로 | 권한 | 설명 | 성공 | 주요 오류 |
|---|---|---|---|---|---|
| GET | /api/resources/{id}/schedule | 로그인 | 자원의 예약된 시간대 조회 (from, to 필수, 최대 45일, 예약자 정보 없음) | 200 | 400, 404 |
| POST | /api/reservations | 로그인 | 예약 신청 | 201 | 400, 404, 409 |
| GET | /api/reservations/me | 로그인 | 내 예약 목록 (status, page, size) | 200 | 400 |
| GET | /api/reservations/{id} | 본인, ADMIN | 상세 | 200 | 403, 404 |
| PATCH | /api/reservations/{id}/cancel | 본인 | 취소 | 200 | 403, 404, 409 |
| GET | /api/admin/reservations | ADMIN | 전체 목록 (status, resourceId, from, to, page, size) | 200 | 400 |
| PATCH | /api/admin/reservations/{id}/approve | ADMIN | 승인 | 200 | 404, 409 |
| PATCH | /api/admin/reservations/{id}/reject | ADMIN | 반려 (reason 필수) | 200 | 400, 404, 409 |
| PATCH | /api/admin/reservations/{id}/complete | ADMIN | 반납·이용 완료 | 200 | 404, 409 |
| PATCH | /api/admin/reservations/{id}/no-show | ADMIN | 노쇼 처리 | 200 | 404, 409 |

보호된 API는 미인증 시 401, `/api/admin/**`는 USER 접근 시 403을 반환한다.

## 요청 예시
회원가입
```json
{ "email": "user@liontech.com", "password": "password123!", "name": "홍길동" }
```

회의실 등록
```json
{ "name": "소회의실 A", "type": "ROOM", "location": "3층 301호", "description": "4인용", "capacity": 4, "amenities": "화이트보드, 모니터" }
```

예약 신청
```json
{ "resourceId": 1, "startAt": "2026-12-07T10:00:00", "endAt": "2026-12-07T11:00:00", "purpose": "주간 회의" }
```

상태 변경 / 반려
```json
{ "status": "MAINTENANCE" }
```
```json
{ "reason": "장비 점검 예정" }
```

## 응답 예시
회원가입 (201)
```json
{ "id": 1, "email": "user@liontech.com", "name": "홍길동", "role": "USER" }
```

로그인 (200) — 요청 `{ "email": "user@liontech.com", "password": "password123!" }`
```json
{ "accessToken": "eyJhbGciOi...", "tokenType": "Bearer", "role": "USER", "name": "홍길동" }
```

회의실 등록 (201)
```json
{ "id": 1, "name": "소회의실 A", "type": "ROOM", "status": "AVAILABLE", "location": "3층 301호", "description": "4인용", "capacity": 4, "amenities": "화이트보드, 모니터" }
```

예약 신청 (201)
```json
{ "id": 1, "resourceId": 1, "resourceName": "소회의실 A", "userId": 1, "userName": "홍길동", "startAt": "2026-12-07T10:00:00", "endAt": "2026-12-07T11:00:00", "purpose": "주간 회의", "status": "APPROVED" }
```

일정 조회 (200) — `GET /api/resources/1/schedule?from=2026-12-08T00:00:00&to=2026-12-15T00:00:00`
```json
[ { "startAt": "2026-12-08T10:00:00", "endAt": "2026-12-08T11:00:00", "status": "APPROVED" } ]
```

목록 조회 (200)
```json
{ "content": [], "page": 0, "size": 20, "totalElements": 0, "totalPages": 0 }
```

## 공통 에러 응답
```json
{ "status": 409, "code": "RESERVATION_CONFLICT", "message": "해당 시간에 이미 예약이 있습니다." }
```

## 실패 응답 상태 코드 기준
| 코드 | 기준 | 예시 | 에러 코드 |
|---|---|---|---|
| 400 Bad Request | 요청 값 자체가 잘못됨 | 필수값 누락, 날짜 형식 오류, 과거 시각, 시작 >= 종료, 4시간 초과 | INVALID_INPUT |
| 401 Unauthorized | 인증 실패 | 토큰 없음·만료·위조, 로그인 정보 불일치 | UNAUTHORIZED |
| 403 Forbidden | 인증은 됐으나 권한 없음 | USER의 관리자 API 호출, 타인 예약 조회·취소 | FORBIDDEN |
| 404 Not Found | 대상이 없음 | 없는 자원·예약 ID, 비활성화된 자원 조회 | NOT_FOUND |
| 409 Conflict | 현재 상태와 충돌 | 시간 중복 | RESERVATION_CONFLICT |
| 409 Conflict | 현재 상태와 충돌 | 이메일·관리 번호 중복 | DUPLICATE_VALUE |
| 409 Conflict | 현재 상태와 충돌 | 예약 불가 자원, 잘못된 상태 전이, 예약이 남은 자원의 상태 변경 | INVALID_STATE |
