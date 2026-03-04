# Specification Draft

## Workflow Information

### Feature Description
"가상 면접 사례로 배우는 대규모 시스템 설계 기초 2" 챕터 2 - 주변 친구(Nearby Friends) 시스템 구현.
책에서 제시한 API와 아키텍처를 기반으로 핵심 컴포넌트를 구현한다.

### Short Name
nearby-friends

## Collected Information

### 기능명
주변 친구 (Nearby Friends)

### 대상 사용자
본인 학습용 (시스템 설계 케이스 스터디)

### 해결하려는 문제
대규모 시스템에서 실시간 위치 기반 주변 친구 탐색 기능의 설계와 구현을 학습한다.
WebSocket, Geohash, Redis Pub/Sub 등 핵심 기술의 동작 원리를 이해한다.

### 성공 기준
- 책에서 제시한 핵심 API가 모두 동작하는 상태
- 각 컴포넌트의 역할과 상호작용을 설명할 수 있는 수준의 이해
- 학습 내용이 docs/에 문서화된 상태

### 제약사항
- 학습 프로젝트이므로 단일 서버 환경
- 프론트엔드 없이 API 수준에서 검증
- 실제 GPS 데이터 대신 시뮬레이션 데이터 사용

## User Stories

### Primary Stories

#### US1 - WebSocket 연결 및 위치 초기화 (P1)
사용자로서, 앱을 열면 WebSocket 연결이 수립되고 내 현재 위치가 서버에 등록되어
주변 친구 기능을 사용할 준비가 된다.

수용 기준:
1. Given 사용자가 인증된 상태, When WebSocket 연결 요청, Then 연결이 수립되고 초기 위치가 위치 캐시에 저장됨
2. Given WebSocket 연결 완료, When 초기화 완료, Then 현재 주변에 있는 친구 목록을 수신함

#### US2 - 주기적 위치 업데이트 (P1)
사용자로서, 이동 중에 내 위치가 주기적으로 서버에 업데이트되어
친구들이 내 최신 위치를 볼 수 있다.

수용 기준:
1. Given WebSocket 연결 상태, When 위치 업데이트 메시지 전송 (매 30초), Then 위치 캐시가 갱신되고 해당 Geohash 채널에 위치 변경이 발행됨
2. Given 위치가 변경됨, When Geohash가 변경될 정도의 이동, Then 이전 채널 구독 해제 + 새 채널 구독

#### US3 - 주변 친구 실시간 수신 (P1)
사용자로서, 내 주변 반경 내에 있는 친구의 위치 변경을
실시간으로 수신하여 친구가 어디에 있는지 알 수 있다.

수용 기준:
1. Given 친구가 내 반경(기본 약 8km) 내에 있음, When 친구의 위치가 업데이트됨, Then 나에게 해당 친구의 새 위치가 WebSocket으로 전달됨
2. Given 친구가 반경 밖으로 이동, When 거리가 반경 초과, Then 해당 친구의 위치 업데이트가 더 이상 전달되지 않음

#### US4 - 친구 목록 관리 (P2)
사용자로서, 친구를 추가/삭제하여 위치 공유 대상을 관리할 수 있다.

수용 기준:
1. Given 인증된 사용자, When 친구 추가 API 호출, Then 양방향 친구 관계가 생성됨
2. Given 친구 관계 존재, When 친구 삭제 API 호출, Then 친구 관계가 제거되고 위치 공유가 중단됨

## Requirements

### Functional Requirements

#### Must Have (P0)
1. WebSocket 기반 양방향 실시간 통신
2. 위치 업데이트 수신 및 위치 캐시(Redis) 저장
3. Geohash 기반 채널 구독/발행 (Redis Pub/Sub)
4. 주변 친구 탐색 (반경 내 친구 필터링)
5. 친구의 위치 변경 실시간 전파

#### Should Have (P1)
6. 친구 관계 CRUD API
7. 위치 히스토리 저장 (선택적)
8. 연결 해제 시 위치 캐시 TTL 처리

#### Could Have (P2)
9. Geohash 정밀도 조절
10. 위치 업데이트 빈도 조절

### Non-Functional Requirements

#### Performance
- 위치 업데이트 처리 지연 < 500ms (학습 환경 기준)

#### Security
- 인증된 사용자만 WebSocket 연결 가능 (간단한 토큰 기반)
- 친구 관계가 있는 사용자 간에만 위치 공유

## Key Entities

- **User**: 사용자 ID, 이름
- **Friendship**: 사용자 간 친구 관계 (양방향)
- **Location**: 위도, 경도, 타임스탬프, Geohash
- **LocationCache**: Redis에 저장되는 사용자별 최신 위치

## API Design (책 기반)

### WebSocket API
- **연결**: /ws/nearby-friends (STOMP)
- **위치 업데이트 전송**: 클라이언트 → 서버 (위도, 경도, 타임스탬프)
- **친구 위치 수신**: 서버 → 클라이언트 (친구 ID, 위도, 경도, 타임스탬프)

### REST API
- **GET /api/friends**: 친구 목록 조회
- **POST /api/friends/{userId}**: 친구 추가
- **DELETE /api/friends/{userId}**: 친구 삭제
- **GET /api/friends/nearby**: 현재 주변 친구 목록 조회 (스냅샷)

## Acceptance Criteria

- [ ] WebSocket 연결이 수립되고 위치 업데이트를 주고받을 수 있다
- [ ] 위치 업데이트가 Redis 캐시에 저장된다
- [ ] Geohash 기반 Redis Pub/Sub 채널로 위치 변경이 전파된다
- [ ] 반경 내 친구만 필터링되어 위치 업데이트를 수신한다
- [ ] 친구 관계 CRUD API가 동작한다
- [ ] 핵심 로직(Geohash 계산, 거리 계산)에 단위 테스트가 존재한다

## Edge Cases

1. 동시에 많은 위치 업데이트가 도착하는 경우
2. WebSocket 연결이 비정상적으로 끊어진 경우
3. Geohash 경계에 위치한 사용자의 주변 친구 탐색
4. 친구가 위치 공유를 비활성화한 경우

## Dependencies

### Internal
- Spring Boot WebSocket (STOMP)
- Spring Data Redis

### External
- Redis 서버 (Docker로 로컬 실행)

## Out of Scope (V1)

- 프론트엔드 UI
- 실제 GPS 연동
- 다중 서버 환경 (로드밸런서, 여러 WebSocket 서버)
- 위치 정보 암호화
- 푸시 알림
- 프로덕션 배포

## Risks & Mitigations

### Risk 1: Geohash 경계 문제
Geohash 경계에 있는 사용자가 인접 셀의 친구를 놓칠 수 있음.
**Mitigation**: 인접 Geohash 셀도 함께 구독하여 경계 문제 해결

### Risk 2: Redis Pub/Sub 메시지 유실
Redis Pub/Sub은 메시지 영속성을 보장하지 않음.
**Mitigation**: 학습 프로젝트이므로 허용. 문서에 트레이드오프 기록

## Open Questions

1. 위치 캐시 TTL은 얼마로 설정할 것인가? (책에서는 활성 사용자 기준)
2. Geohash 정밀도(precision)는 몇으로 설정할 것인가?
3. 위치 히스토리는 어디에 저장할 것인가? (DB vs 로그)
