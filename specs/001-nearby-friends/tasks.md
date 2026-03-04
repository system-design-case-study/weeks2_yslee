# Tasks: 주변 친구 (Nearby Friends)

**Input**: Design documents from `/specs/001-nearby-friends/`
**Prerequisites**: plan.md (required), spec.md (required), research.md, data-model.md, contracts/

## Format: `[ID] [P?] [Story] Description`

- **[P]**: 병렬 실행 가능 (다른 파일, 의존성 없음)
- **[Story]**: 해당 User Story (US1, US2, US3, US4)
- 모든 파일 경로는 `src/main/java/com/example/nearbyfriendsapi/` 기준

## Phase 1: Setup

**Purpose**: Spring Boot 프로젝트 초기화 및 기본 구조 생성

- [x] T001 Spring Initializr로 프로젝트 생성 (Java 17, Gradle, dependencies: web, websocket, data-jpa, data-redis, h2)
- [x] T002 application.yml 설정 (H2, Redis, WebSocket) in src/main/resources/application.yml
- [x] T003 [P] schema.sql 작성 (User, Friendship 테이블) in src/main/resources/schema.sql
- [x] T004 [P] data.sql 작성 (테스트 시드 데이터: user1~3, friendship) in src/main/resources/data.sql

**Checkpoint**: `./gradlew bootRun`으로 서버가 정상 시작되고 H2 콘솔에서 테이블 확인 가능

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: 모든 User Story에서 공유하는 핵심 인프라 구성

**⚠️ CRITICAL**: 이 Phase가 완료되어야 User Story 구현 시작 가능

- [x] T005 [P] User JPA 엔티티 생성 in domain/user/User.java
- [x] T006 [P] Friendship JPA 엔티티 생성 in domain/friendship/Friendship.java
- [x] T007 [P] UserRepository 인터페이스 생성 in domain/user/UserRepository.java
- [x] T008 [P] FriendshipRepository 인터페이스 생성 (findByUserId, existsByUserIdAndFriendId) in domain/friendship/FriendshipRepository.java
- [x] T009 [P] GeohashUtils 유틸리티 클래스 생성 (encode, getNeighbors, distance 계산) in geohash/GeohashUtils.java
- [x] T010 [P] RedisConfig 설정 (RedisTemplate, ConnectionFactory) in config/RedisConfig.java
- [x] T011 [P] WebSocketConfig 설정 (STOMP endpoint, message broker) in config/WebSocketConfig.java
- [x] T012 [P] LocationUpdateMessage DTO 생성 (lat, lng, timestamp) in websocket/dto/LocationUpdateMessage.java
- [x] T013 [P] NearbyFriendMessage DTO 생성 (userId, username, lat, lng, timestamp, distance) in websocket/dto/NearbyFriendMessage.java
- [x] T014 LocationCacheService 생성 (Redis Hash CRUD, TTL 갱신) in domain/location/LocationCacheService.java
- [x] T015 SessionManager 생성 (userId ↔ WebSocket 세션 매핑) in websocket/SessionManager.java
- [x] T016 GeohashUtilsTest 단위 테스트 (encode, neighbors, distance) in src/test/java/.../geohash/GeohashUtilsTest.java
- [x] T017 LocationCacheServiceTest 단위 테스트 (저장, 조회, TTL) in src/test/java/.../domain/location/LocationCacheServiceTest.java

**Checkpoint**: 핵심 엔티티, Redis 캐시, Geohash 유틸리티, WebSocket 설정이 완료되고 단위 테스트 통과

---

## Phase 3: User Story 1 - WebSocket 연결 및 위치 초기화 (Priority: P1) 🎯 MVP

**Goal**: 사용자가 WebSocket으로 연결하고 첫 위치 업데이트를 보내면 주변 친구 목록을 수신한다

**Independent Test**: WebSocket 연결 후 위치 전송 → 주변 친구 목록 응답 수신 확인

- [x] T018 [US1] FriendshipService 생성 (getFriendIds 메서드) in domain/friendship/FriendshipService.java
- [x] T019 [US1] NearbyFriendService 생성 (findNearbyFriends: 친구 ID 목록 + 위치 캐시 조회 + 거리 필터링) in domain/location/NearbyFriendService.java
- [x] T020 [US1] RedisSubscriber 생성 (Geohash 채널 구독, 메시지 수신 시 친구 필터링 + WebSocket 전달) in pubsub/RedisSubscriber.java
- [x] T021 [US1] RedisPublisher 생성 (Geohash 채널에 위치 업데이트 PUBLISH) in pubsub/RedisPublisher.java
- [x] T022 [US1] WebSocketHandler 생성 (STOMP @MessageMapping("/location.update") 핸들러: 캐시 갱신 → Geohash 채널 구독 → PUBLISH → 첫 업데이트 시 nearby friends init 응답) in websocket/WebSocketHandler.java
- [x] T023 [US1] 연결 해제 이벤트 핸들러 (세션 제거, 채널 구독 해제) in websocket/WebSocketHandler.java
- [x] T024 [US1] NearbyFriendServiceTest 단위 테스트 (거리 필터링, 친구만 포함) in src/test/java/.../domain/location/NearbyFriendServiceTest.java

**Checkpoint**: WebSocket 연결 → 위치 전송 → 주변 친구 목록 수신이 동작하는 MVP 완성

---

## Phase 4: User Story 2 - 주기적 위치 업데이트 (Priority: P1)

**Goal**: 사용자의 반복적 위치 업데이트가 캐시에 반영되고 Geohash 채널 변경이 자동 처리된다

**Independent Test**: 같은 사용자가 여러 번 위치를 업데이트하고, Geohash 변경 시 채널 재구독 확인

- [x] T025 [US2] LocationUpdateHandler 생성 (위치 업데이트 전체 흐름 조율: 캐시 갱신 → Geohash 비교 → 채널 재구독 → PUBLISH) in domain/location/LocationUpdateHandler.java
- [x] T026 [US2] WebSocketHandler에 LocationUpdateHandler 통합 (T022의 인라인 로직을 LocationUpdateHandler로 위임) in websocket/WebSocketHandler.java
- [x] T027 [US2] Geohash 변경 감지 및 채널 재구독 로직 (이전 Geohash 저장, 변경 시 unsubscribe + subscribe) in domain/location/LocationUpdateHandler.java

**Checkpoint**: 반복적 위치 업데이트가 정상 처리되고 Geohash 변경 시 채널이 자동 전환됨

---

## Phase 5: User Story 3 - 주변 친구 위치 실시간 수신 (Priority: P1)

**Goal**: 친구의 위치 변경이 Pub/Sub을 통해 실시간으로 전달된다

**Independent Test**: 두 사용자를 같은 반경 내에 배치 → 한 사용자 위치 변경 → 다른 사용자에게 업데이트 수신 확인

- [x] T028 [US3] RedisSubscriber에 친구 필터링 + 거리 검증 로직 강화 (반경 초과 시 무시) in pubsub/RedisSubscriber.java
- [x] T029 [US3] 사용자별 메시지 전달 (SimpMessagingTemplate로 /user/queue/nearby-friends.update 전송) in pubsub/RedisSubscriber.java
- [x] T030 [US3] 반경 밖 이동 시 업데이트 중단 검증 로직 in domain/location/NearbyFriendService.java

**Checkpoint**: 두 사용자 간 실시간 위치 공유가 동작하고 반경 밖 친구는 필터링됨

---

## Phase 6: User Story 4 - 친구 관계 관리 (Priority: P2)

**Goal**: REST API로 친구 추가/삭제/조회가 가능하다

**Independent Test**: curl로 친구 추가 → 목록 조회 → 삭제 → 목록 재확인

- [x] T031 [P] [US4] UserService 생성 (findById) in domain/user/UserService.java
- [x] T032 [US4] FriendshipService에 addFriend, removeFriend 메서드 추가 (양방향 생성/삭제, 중복 검사) in domain/friendship/FriendshipService.java
- [x] T033 [US4] FriendshipController 생성 (GET /api/friends, POST /api/friends/{friendId}, DELETE /api/friends/{friendId}) in domain/friendship/FriendshipController.java
- [x] T034 [US4] NearbyFriendController 생성 (GET /api/friends/nearby) in domain/location/NearbyFriendController.java
- [x] T035 [US4] FriendshipServiceTest 단위 테스트 (추가, 삭제, 중복, 양방향) in src/test/java/.../domain/friendship/FriendshipServiceTest.java

**Checkpoint**: 친구 CRUD API가 동작하고 주변 친구 스냅샷 조회가 가능

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: 통합 검증 및 마무리

- [x] T036 [P] 에러 핸들링 통합 (GlobalExceptionHandler) in config/GlobalExceptionHandler.java
- [x] T037 [P] application.yml에 Geohash 정밀도, 반경, TTL 등 설정값 외부화
- [x] T038 quickstart.md 검증 — 문서 순서대로 실행하여 전체 흐름 확인
- [x] T039 docs/ 폴더에 학습 내용 정리 (구현 과정에서 발견한 트레이드오프, 책과의 차이점)

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: 의존성 없음 — 즉시 시작
- **Foundational (Phase 2)**: Phase 1 완료 후 시작 — 모든 User Story를 블로킹
- **US1 (Phase 3)**: Phase 2 완료 후 시작 — MVP 핵심
- **US2 (Phase 4)**: Phase 3(US1) 완료 후 시작 — US1의 WebSocketHandler를 리팩토링
- **US3 (Phase 5)**: Phase 3(US1) 완료 후 시작 — US1의 RedisSubscriber를 확장
- **US4 (Phase 6)**: Phase 2 완료 후 시작 가능 (US1~3과 독립적)
- **Polish (Phase 7)**: Phase 3~6 완료 후 시작

### User Story Dependencies

```
Phase 1 (Setup)
    │
Phase 2 (Foundational)
    │
    ├── Phase 3 (US1: WebSocket 연결) ──┬── Phase 4 (US2: 주기적 업데이트)
    │                                    └── Phase 5 (US3: 실시간 수신)
    │
    └── Phase 6 (US4: 친구 관리) ← 독립적으로 병렬 진행 가능
    │
Phase 7 (Polish)
```

### Parallel Opportunities

- Phase 2: T005~T013 모두 병렬 실행 가능 (서로 다른 파일)
- Phase 4 + Phase 6: US2와 US4는 병렬 진행 가능
- Phase 5 + Phase 6: US3와 US4도 병렬 진행 가능

---

## Parallel Example: Phase 2 (Foundational)

```bash
# 모든 엔티티와 DTO를 병렬 생성:
Task: "User JPA 엔티티 생성 in domain/user/User.java"
Task: "Friendship JPA 엔티티 생성 in domain/friendship/Friendship.java"
Task: "GeohashUtils 유틸리티 생성 in geohash/GeohashUtils.java"
Task: "LocationUpdateMessage DTO 생성 in websocket/dto/LocationUpdateMessage.java"
Task: "NearbyFriendMessage DTO 생성 in websocket/dto/NearbyFriendMessage.java"
Task: "RedisConfig 설정 in config/RedisConfig.java"
Task: "WebSocketConfig 설정 in config/WebSocketConfig.java"
```

---

## Implementation Strategy

### MVP First (US1 Only)

1. Phase 1: Setup 완료
2. Phase 2: Foundational 완료
3. Phase 3: US1 (WebSocket 연결 + 초기 주변 친구) 완료
4. **STOP and VALIDATE**: WebSocket 연결 → 위치 전송 → 주변 친구 목록 수신 검증
5. MVP 완성!

### Incremental Delivery

1. Setup + Foundational → 인프라 준비 완료
2. US1 → WebSocket 연결 + 초기 주변 친구 (MVP)
3. US2 → 주기적 위치 업데이트 + Geohash 채널 전환
4. US3 → 실시간 친구 위치 수신 (핵심 가치 완성)
5. US4 → 친구 관계 REST API (CRUD)
6. Polish → 에러 핸들링, 설정 외부화, 문서화

---

## Notes

- [P] 태스크는 서로 다른 파일이며 의존성 없음
- [Story] 라벨은 해당 User Story에 태스크를 매핑
- 각 User Story는 독립적으로 완성 및 테스트 가능
- 각 Checkpoint에서 동작을 검증한 후 다음 Phase로 진행
- 커밋은 태스크 또는 논리적 그룹 단위로 수행
