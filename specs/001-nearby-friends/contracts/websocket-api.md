# WebSocket API Contract

**Protocol**: STOMP over WebSocket
**Endpoint**: `/ws/nearby-friends`
**Transport**: SockJS fallback 지원

## 연결

### CONNECT

클라이언트가 WebSocket 연결을 수립한다.

- **URL**: `ws://localhost:8080/ws/nearby-friends`
- **Headers**:
  - `Authorization`: Bearer {token} (간단한 사용자 ID 토큰)

### 연결 성공 시 서버 동작

1. 사용자 세션을 등록한다
2. 클라이언트의 초기 위치 업데이트를 대기한다

---

## 클라이언트 → 서버 메시지

### 위치 업데이트 전송

**Destination**: `/app/location.update`

**Payload**:
```json
{
  "lat": 37.5665,
  "lng": 126.9780,
  "timestamp": 1709510400000
}
```

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| lat | double | Y | 위도 (-90 ~ 90) |
| lng | double | Y | 경도 (-180 ~ 180) |
| timestamp | long | Y | 클라이언트 타임스탬프 (epoch millis) |

**서버 처리**:
1. 위치 캐시(Redis Hash) 갱신
2. Geohash 계산 (정밀도 6)
3. Geohash 변경 시 → 이전 채널 해제, 새 채널(+인접 8개) 구독
4. 해당 Geohash 채널에 PUBLISH
5. 첫 업데이트인 경우 → 주변 친구 목록을 응답으로 전송

---

## 서버 → 클라이언트 메시지

### 주변 친구 목록 (초기)

**Destination**: `/user/queue/nearby-friends.init`

연결 후 첫 위치 업데이트 시 반경 내 친구 목록을 전송한다.

**Payload**:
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
  ]
}
```

### 친구 위치 업데이트 (실시간)

**Destination**: `/user/queue/nearby-friends.update`

친구의 위치가 변경될 때 실시간으로 전달한다.

**Payload**:
```json
{
  "userId": 456,
  "username": "alice",
  "lat": 37.5672,
  "lng": 126.9788,
  "timestamp": 1709510410000,
  "distance": 135.2
}
```

| 필드 | 타입 | 설명 |
|------|------|------|
| userId | long | 친구의 사용자 ID |
| username | String | 친구의 사용자명 |
| lat | double | 친구의 위도 |
| lng | double | 친구의 경도 |
| timestamp | long | 위치 업데이트 시각 |
| distance | double | 나와의 거리 (미터 단위) |

---

## 연결 해제

### DISCONNECT

클라이언트가 연결을 종료하거나 비정상 끊김 시:
1. 사용자 세션 제거
2. Pub/Sub 채널 구독 해제
3. 위치 캐시는 TTL(10분)에 의해 자동 만료
