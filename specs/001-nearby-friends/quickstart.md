# Quickstart: 주변 친구 (Nearby Friends)

## 사전 요구사항

- Java 17+
- Docker (Redis 실행용)
- Gradle 8.x (또는 프로젝트 내 Gradle Wrapper 사용)

## 1. Redis 시작

```bash
docker run -d --name redis -p 6379:6379 redis:7-alpine
```

## 2. 프로젝트 빌드 및 실행

```bash
./gradlew bootRun
```

서버가 `http://localhost:8080`에서 시작된다.

## 3. 초기 데이터

H2 인메모리 DB에 `data.sql`로 다음 테스트 데이터가 자동 생성된다:

| User ID | Username |
|---------|----------|
| 1 | user1 |
| 2 | user2 |
| 3 | user3 |

| Friendship |
|------------|
| user1 ↔ user2 |
| user1 ↔ user3 |

## 4. API 테스트

### 친구 목록 조회

```bash
curl -H "X-User-Id: 1" http://localhost:8080/api/friends
```

### WebSocket 연결 테스트

STOMP 클라이언트 도구(예: wscat, Postman WebSocket, 또는 간단한 HTML 클라이언트)를 사용:

1. `ws://localhost:8080/ws/nearby-friends`에 연결
2. `/app/location.update`로 위치 전송:
   ```json
   {"lat": 37.5665, "lng": 126.9780, "timestamp": 1709510400000}
   ```
3. `/user/queue/nearby-friends.init`에서 주변 친구 목록 수신
4. `/user/queue/nearby-friends.update`에서 실시간 업데이트 수신

### 주변 친구 스냅샷 조회

```bash
curl -H "X-User-Id: 1" "http://localhost:8080/api/friends/nearby?radius=8000"
```

## 5. 테스트 실행

```bash
./gradlew test
```

## 검증 체크리스트

- [ ] Redis가 `localhost:6379`에서 실행 중인가?
- [ ] `./gradlew bootRun`으로 서버가 정상 시작되는가?
- [ ] 친구 목록 API가 초기 데이터를 반환하는가?
- [ ] WebSocket 연결이 수립되는가?
- [ ] 위치 업데이트 전송 후 주변 친구 목록을 수신하는가?
