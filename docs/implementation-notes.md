# 구현 과정 학습 노트

## 핵심 아키텍처 결정

### 1. Geohash 기반 Pub/Sub 채널 설계

책에서 제시한 핵심 아이디어: **Geohash 셀 단위로 Redis Pub/Sub 채널을 분할**

- 각 사용자는 자신의 Geohash + 인접 8개 셀의 채널을 구독 (총 9개)
- 위치가 변경되어 Geohash가 바뀌면, 이전 채널 해제 + 새 채널 구독
- **장점**: 전체 브로드캐스트 대비 메시지 수 대폭 감소
- **트레이드오프**: 정밀도 선택이 성능과 정확도에 직접 영향
  - 정밀도 높을수록 → 채널 수 증가, 메시지 정확도 향상
  - 정밀도 낮을수록 → 채널 수 감소, 불필요한 메시지 증가

### 2. Redis의 이중 역할

| 역할 | 데이터 구조 | 용도 |
|------|------------|------|
| 위치 캐시 | Hash (`location:{userId}`) | 최신 위치 저장, TTL 10분 |
| 메시지 브로커 | Pub/Sub (`geohash:{prefix}`) | 위치 변경 실시간 전파 |

**책과의 차이점**: 책에서는 Redis Pub/Sub 대신 별도 메시지 큐(Kafka 등)를 언급하기도 하지만,
학습용 단일 서버 환경에서는 Redis Pub/Sub이 간결하고 충분함.

### 3. 데이터 저장소 분리

- **H2 (RDB)**: User, Friendship 등 영속적 관계 데이터
- **Redis**: 위치 캐시(임시), Pub/Sub(실시간)

이 분리는 책의 설계 원칙을 따름: "관계형 데이터는 RDB, 위치 데이터는 캐시"

## 구현 중 발견한 트레이드오프

### Haversine 공식 vs Geohash 거리

- Geohash 근접성은 대략적인 필터링용
- 정확한 거리는 Haversine 공식으로 계산 (NearbyFriendService)
- **2단계 필터링**: Geohash로 후보 축소 → Haversine으로 정밀 필터

### WebSocket 세션 관리 & Principal 매핑

- Spring STOMP의 `convertAndSendToUser`는 **Principal 기반**으로 동작
- 처음에 sessionId로 전송을 시도했으나 메시지가 전달되지 않았음
- **해결**: STOMP CONNECT 시점에 `ChannelInterceptor`로 `X-User-Id` 헤더를 읽어 `Principal` 객체 생성
- `UserPrincipalChannelInterceptor`에서 `accessor.setUser(new UserPrincipal(userId))`로 매핑
- 이후 `convertAndSendToUser(String.valueOf(userId), ...)` 로 정상 전달
- 실제 프로덕션에서는 JWT 토큰 검증 후 Principal 설정이 필요

### Redis Pub/Sub 구독 타이밍 이슈

- `RedisMessageListenerContainer.addMessageListener()`는 **비동기**로 구독 활성화
- 같은 트랜잭션 내에서 subscribe → publish 하면, 자기 자신의 메시지는 수신되지만
  다른 사용자가 나중에 보내는 메시지도 정상 수신됨
- **주의**: 테스트 시 이전 테스트의 Redis 캐시가 남아있으면 Geohash가 동일해서
  `subscribe`가 스킵될 수 있음 → 테스트 간 `flushAll()` 필요

### Redis Pub/Sub의 한계

- 메시지 영속성 없음 (구독자가 없으면 메시지 유실)
- 대규모에서는 Redis Cluster + 샤딩 필요
- 프로덕션에서는 Kafka/RabbitMQ 고려

## 책 내용과 구현의 차이

| 항목 | 책 | 구현 |
|------|-----|------|
| 스케일 | 수백만 사용자, 분산 시스템 | 단일 서버, H2 인메모리 |
| 인증 | OAuth2/JWT | X-User-Id 헤더 (학습용 간소화) |
| 메시지 큐 | Kafka/전용 MQ 언급 | Redis Pub/Sub |
| 데이터베이스 | MySQL/PostgreSQL | H2 인메모리 |
| 캐시 | Redis Cluster | Redis 단일 인스턴스 |
| 로드밸런싱 | WebSocket 스티키 세션 | 미구현 (단일 서버) |

## 프로젝트 구조 요약

```
src/main/java/com/example/nearbyfriendsapi/
├── config/          # Redis, WebSocket, 에러 핸들링 설정
├── domain/
│   ├── friendship/  # Friendship 엔티티, Repository, Service, Controller
│   ├── location/    # LocationCache, NearbyFriend, LocationUpdateHandler
│   └── user/        # User 엔티티, Repository, Service
├── geohash/         # GeohashUtils (encode, neighbors, distance)
├── pubsub/          # RedisPublisher, RedisSubscriber
└── websocket/       # WebSocketHandler, SessionManager, DTOs
```
