# Implementation Plan: 주변 친구 (Nearby Friends)

**Branch**: `001-nearby-friends` | **Date**: 2026-03-04 | **Spec**: [spec.md](./spec.md)
**Input**: Feature specification from `/specs/001-nearby-friends/spec.md`

## Summary

"가상 면접 사례로 배우는 대규모 시스템 설계 기초 2" 챕터 2의 주변 친구(Nearby Friends) 시스템을 구현한다.
WebSocket(STOMP) 기반 실시간 위치 공유, Redis를 이용한 위치 캐시 및 Pub/Sub, Geohash 기반 공간 인덱싱,
H2 RDB를 이용한 User/Friendship 영속 저장을 핵심으로 한다.

## Technical Context

**Language/Version**: Java 17+
**Framework**: Spring Boot 3.x (spring-boot-starter-websocket, spring-boot-starter-data-redis, spring-boot-starter-data-jpa, spring-boot-starter-web)
**Storage**: H2 (인메모리 RDB, User/Friendship) + Redis (위치 캐시 + Pub/Sub)
**Testing**: JUnit 5, Spring Boot Test, MockMvc
**Target Platform**: 로컬 개발 환경 (macOS/Linux), Docker로 Redis 실행
**Project Type**: web-service (백엔드 API 서버)
**Performance Goals**: 위치 업데이트 전파 < 1초 (학습 환경 기준)
**Constraints**: 단일 서버, 프론트엔드 없음, 시뮬레이션 데이터
**Scale/Scope**: 학습 프로젝트 (소수 사용자 시뮬레이션)

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| 원칙 | 상태 | 검증 |
|------|------|------|
| I. 설계 우선 | PASS | spec.md, tech-stack-rationale.md 작성 완료 후 구현 시작 |
| II. 점진적 구현 | PASS | User Story 우선순위(P1→P2)에 따라 점진적 구현 계획 |
| III. 학습 기록 | PASS | docs/tech-stack-rationale.md 작성됨, 추가 문서 계획 |
| IV. 핵심 집중 | PASS | WebSocket, Geohash, Redis Pub/Sub, 위치 캐시에 집중 |
| 코드 품질 | PASS | 단일 책임 원칙, 도메인 기반 패키지 구조 계획 |
| 테스트 | PASS | Geohash 계산, 거리 판별 등 핵심 로직 단위 테스트 계획 |

**Result**: 모든 게이트 통과. Phase 0 진행 가능.

## Project Structure

### Documentation (this feature)

```text
specs/001-nearby-friends/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── websocket-api.md
│   └── rest-api.md
└── tasks.md
```

### Source Code (repository root)

```text
src/main/java/com/example/nearbyfriendsapi/
├── config/
│   ├── WebSocketConfig.java
│   ├── RedisConfig.java
│   └── AppConfig.java
├── domain/
│   ├── user/
│   │   ├── User.java
│   │   ├── UserRepository.java
│   │   └── UserService.java
│   ├── friendship/
│   │   ├── Friendship.java
│   │   ├── FriendshipRepository.java
│   │   ├── FriendshipService.java
│   │   └── FriendshipController.java
│   └── location/
│       ├── Location.java
│       ├── LocationCacheService.java
│       ├── LocationUpdateHandler.java
│       └── NearbyFriendService.java
├── geohash/
│   └── GeohashUtils.java
├── websocket/
│   ├── WebSocketHandler.java
│   ├── SessionManager.java
│   └── dto/
│       ├── LocationUpdateMessage.java
│       └── NearbyFriendMessage.java
└── pubsub/
    ├── RedisPublisher.java
    └── RedisSubscriber.java

src/main/resources/
├── application.yml
├── schema.sql
└── data.sql

src/test/java/com/example/nearbyfriendsapi/
├── geohash/
│   └── GeohashUtilsTest.java
├── domain/location/
│   ├── LocationCacheServiceTest.java
│   └── NearbyFriendServiceTest.java
└── domain/friendship/
    └── FriendshipServiceTest.java
```

**Structure Decision**: Spring Boot 단일 프로젝트, 도메인 기반 패키지 구조 (user, friendship, location).
공통 유틸(geohash), 인프라(websocket, pubsub, config)를 분리하여 단일 책임 원칙을 유지한다.

## Complexity Tracking

> Constitution Check 위반 없음. 추가 정당화 불필요.
