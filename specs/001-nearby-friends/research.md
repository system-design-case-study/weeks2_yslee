# Research: 주변 친구 (Nearby Friends)

**Date**: 2026-03-04
**Status**: Complete

## 1. WebSocket + STOMP (Spring Boot)

**Decision**: Spring Boot의 spring-boot-starter-websocket + STOMP 프로토콜 사용

**Rationale**:
- Spring Boot와 자연스럽게 통합되며 설정이 간단하다
- STOMP은 메시지 기반 프로토콜로 destination 기반 라우팅을 지원한다
- `@MessageMapping` 어노테이션으로 메시지 핸들러를 선언적으로 정의할 수 있다
- SockJS fallback을 지원하여 WebSocket을 지원하지 않는 환경에서도 동작한다

**Alternatives considered**:
- Raw WebSocket (`TextWebSocketHandler`): STOMP보다 저수준이며 라우팅을 직접 구현해야 함
- Netty: 고성능이지만 Spring 생태계와의 통합이 번거로움
- gRPC streaming: 양방향 스트리밍 가능하나 브라우저 지원이 제한적

## 2. Redis 위치 캐시 구조

**Decision**: Redis Hash로 사용자별 위치 저장, TTL 10분

**Rationale**:
- 키: `location:{userId}`, 필드: `lat`, `lng`, `timestamp`, `geohash`
- Hash 구조로 개별 필드 조회/갱신이 가능하다
- `EXPIRE` 명령으로 비활성 사용자 자동 정리
- 위치 업데이트 시마다 TTL을 갱신하여 활성 사용자의 데이터를 유지한다

**Alternatives considered**:
- Redis String (JSON): 전체 값을 매번 직렬화/역직렬화해야 하므로 비효율적
- Redis GEO: `GEOADD`/`GEORADIUS` 내장 기능이 있으나, Pub/Sub 채널과의 조합이 불편하고
  Geohash 학습 목적에 맞지 않음 (알고리즘을 직접 구현하여 학습)

## 3. Redis Pub/Sub 채널 설계

**Decision**: Geohash 기반 채널명 `geohash:{geohash_prefix}`

**Rationale**:
- Geohash 정밀도 6 (약 1.2km × 0.6km 셀)을 기본으로 사용
- 각 사용자는 자신의 Geohash + 인접 8개 Geohash 채널을 구독 (총 9개 채널)
- 위치 업데이트 시 해당 Geohash 채널에 PUBLISH
- 수신 측에서 친구 관계 확인 + 거리 필터링 후 WebSocket 전달

**Alternatives considered**:
- 사용자별 채널 (`user:{userId}`): 친구 수만큼 PUBLISH 필요, O(N) 비용
- 글로벌 단일 채널: 모든 메시지를 모든 사용자가 수신, 비효율적

## 4. Geohash 구현

**Decision**: ch.hsr.geohash 라이브러리 사용 + 직접 유틸리티 클래스 래핑

**Rationale**:
- `ch.hsr.geohash:geohash` 라이브러리는 Java Geohash 구현으로 널리 사용됨
- 인접 셀 계산(`getAdjacent()`)을 지원한다
- GeohashUtils 래퍼 클래스에서 정밀도와 인접 셀 로직을 캡슐화한다
- 학습 목적으로 Geohash 동작 원리를 docs/에 문서화한다

**Alternatives considered**:
- 직접 구현: 학습에는 좋으나 시간이 오래 걸리고 버그 리스크가 있음
- Uber H3: 육각형 격자 기반으로 더 균일하나, 책의 설계(Geohash)와 맞지 않음

## 5. H2 Database (영속 저장소)

**Decision**: H2 인메모리 모드 + Spring Data JPA

**Rationale**:
- User, Friendship 엔티티는 영속적 관계형 데이터이다
- H2는 별도 설치 없이 Spring Boot에 내장되어 학습에 적합하다
- Spring Data JPA로 Repository 패턴을 간편하게 사용한다
- `data.sql`로 초기 테스트 데이터를 시드할 수 있다

**Alternatives considered**:
- MySQL/PostgreSQL (Docker): 프로덕션에 적합하나 학습 프로젝트에는 과도한 설정
- Redis만 사용: 관계형 쿼리(친구 목록 조회)에 부적합, 영속성 미보장

## 6. 빌드 도구

**Decision**: Gradle (Kotlin DSL)

**Rationale**:
- Spring Initializr 기본 빌드 도구이다
- 의존성 관리와 태스크 정의가 간결하다
- Spring Boot 플러그인과 자연스럽게 통합된다

**Alternatives considered**:
- Maven: XML 기반으로 장황하나 안정적. Gradle의 편의성을 선호
