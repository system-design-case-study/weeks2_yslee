# REST API Contract

**Base URL**: `http://localhost:8080/api`
**Content-Type**: `application/json`

---

## 친구 관리

### GET /api/friends

현재 사용자의 친구 목록을 조회한다.

**Headers**: `X-User-Id: {userId}`

**Response 200**:
```json
{
  "friends": [
    {
      "userId": 456,
      "username": "alice"
    },
    {
      "userId": 789,
      "username": "bob"
    }
  ]
}
```

---

### POST /api/friends/{friendId}

친구를 추가한다. 양방향 관계가 생성된다.

**Headers**: `X-User-Id: {userId}`
**Path Parameter**: `friendId` — 추가할 사용자 ID

**Response 201**:
```json
{
  "userId": 123,
  "friendId": 456,
  "createdAt": "2026-03-04T10:30:00"
}
```

**Response 404**: 대상 사용자가 존재하지 않음
```json
{
  "error": "User not found",
  "userId": 999
}
```

**Response 409**: 이미 친구 관계가 존재
```json
{
  "error": "Friendship already exists",
  "userId": 123,
  "friendId": 456
}
```

---

### DELETE /api/friends/{friendId}

친구를 삭제한다. 양방향 관계가 제거된다.

**Headers**: `X-User-Id: {userId}`
**Path Parameter**: `friendId` — 삭제할 친구 ID

**Response 204**: No Content (삭제 성공)

**Response 404**: 친구 관계가 존재하지 않음

---

## 주변 친구 조회

### GET /api/friends/nearby

현재 사용자의 주변 친구 목록 스냅샷을 조회한다.
WebSocket 연결 없이 현재 시점의 주변 친구 상태를 확인할 때 사용한다.

**Headers**: `X-User-Id: {userId}`
**Query Parameters**:
- `radius` (optional): 탐색 반경 (미터, 기본값 8000)

**Response 200**:
```json
{
  "friends": [
    {
      "userId": 456,
      "username": "alice",
      "lat": 37.5670,
      "lng": 126.9785,
      "timestamp": 1709510380000,
      "distance": 120.5
    }
  ],
  "radius": 8000,
  "totalCount": 1
}
```

---

## 공통 에러 응답

**Response 400**: 잘못된 요청
```json
{
  "error": "Bad Request",
  "message": "Invalid parameter"
}
```

**Response 500**: 서버 내부 오류
```json
{
  "error": "Internal Server Error",
  "message": "Unexpected error occurred"
}
```
