# Data Model: 주변 친구 (Nearby Friends)

**Date**: 2026-03-04

## RDB 엔티티 (H2 / JPA)

### User

사용자 기본 정보.

| 필드 | 타입 | 제약조건 | 설명 |
|------|------|---------|------|
| id | Long | PK, AUTO_INCREMENT | 사용자 고유 ID |
| username | String(50) | UNIQUE, NOT NULL | 사용자명 |
| createdAt | LocalDateTime | NOT NULL | 생성 시각 |

### Friendship

양방향 친구 관계. 두 사용자 간의 관계를 나타낸다.

| 필드 | 타입 | 제약조건 | 설명 |
|------|------|---------|------|
| id | Long | PK, AUTO_INCREMENT | 관계 고유 ID |
| userId | Long | FK → User.id, NOT NULL | 사용자 A |
| friendId | Long | FK → User.id, NOT NULL | 사용자 B |
| createdAt | LocalDateTime | NOT NULL | 친구 추가 시각 |

**제약사항**:
- UNIQUE(userId, friendId): 동일 관계 중복 방지
- 양방향: A→B 추가 시 B→A도 함께 생성

### 관계 다이어그램

```
User (1) ──── (*) Friendship (*) ──── (1) User
        userId                    friendId
```

## Redis 데이터 구조

### LocationCache

사용자의 최신 위치 정보. Redis Hash로 저장.

**키 패턴**: `location:{userId}`
**TTL**: 600초 (10분), 업데이트 시 갱신

| 필드 | 타입 | 설명 |
|------|------|------|
| lat | double | 위도 |
| lng | double | 경도 |
| geohash | String(6) | Geohash (정밀도 6) |
| timestamp | long | 업데이트 시각 (epoch millis) |

### Pub/Sub 채널

**채널 패턴**: `geohash:{geohash_prefix}`
- Geohash 정밀도 6 기준 채널 생성
- 사용자별 9개 채널 구독 (본인 + 인접 8개)

**메시지 형식** (JSON):
```json
{
  "userId": 123,
  "lat": 37.5665,
  "lng": 126.9780,
  "timestamp": 1709510400000
}
```

## 상태 전이

### 사용자 연결 상태

```
[미연결] ──(WebSocket 연결)──▶ [연결됨/활성]
    ▲                              │
    │                    (위치 업데이트 30초 간격)
    │                              │
    └──(WebSocket 끊김)──── [비활성]
                              │
                    (TTL 10분 만료)
                              │
                         [위치 캐시 삭제]
```

### 위치 업데이트 흐름

```
[위치 수신] → [캐시 갱신] → [Geohash 계산] → [채널 PUBLISH]
                                │
                    (Geohash 변경 시)
                                │
                    [이전 채널 해제 + 새 채널 구독]
```
