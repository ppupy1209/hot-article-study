# post-ranking-api

게시글 생성, 조회, 좋아요, 인기 랭킹 조회를 제공하는 Java/Spring Boot 기반 백엔드 사전 과제 프로젝트입니다.

## 1. 프로젝트 소개

`post-ranking-api`는 게시글의 조회수와 좋아요 수를 기반으로 인기 게시글 랭킹을 제공하는 API 서버입니다.
처음 구현 단계에서는 외부 인프라 의존성을 줄이기 위해 Redis나 Docker Compose 없이 H2 Database와 JPA만 사용했습니다.

## 2. 기술 스택

- Java 21
- Spring Boot 3.5.7
- Gradle
- Spring Web
- Spring Data JPA
- Bean Validation
- H2 Database
- JUnit 5
- MockMvc

## 3. 실행 방법

```bash
./gradlew bootRun
```

애플리케이션 실행 후 기본 주소는 다음과 같습니다.

```text
http://localhost:8080
```

H2 Console은 아래 주소에서 확인할 수 있습니다.

```text
http://localhost:8080/h2-console
```

H2 접속 정보:

```text
JDBC URL: jdbc:h2:mem:post-ranking-api
User Name: sa
Password:
```

## 4. 테스트 실행 방법

```bash
./gradlew clean test
```

## 5. API 명세

### 게시글 생성

```http
POST /api/posts
Content-Type: application/json
```

Request:

```json
{
  "title": "첫 번째 게시글",
  "content": "게시글 내용입니다.",
  "author": "kim"
}
```

Response:

```json
{
  "postId": 1
}
```

### 게시글 단건 조회

```http
GET /api/posts/{postId}
```

게시글 조회 시 `viewCount`가 1 증가합니다.

### 게시글 좋아요

```http
POST /api/posts/{postId}/like
```

호출 시 `likeCount`가 1 증가합니다.

### 게시글 목록 조회

```http
GET /api/posts?page=0&size=10
```

최신순으로 정렬하고 Spring Data `Page` 형식으로 응답합니다.

### 인기 게시글 랭킹 조회

```http
GET /api/posts/ranking?limit=10&period=ALL
```

`limit` 기본값은 10이고, 최대 50까지만 허용합니다.
50을 초과하면 50으로 제한합니다.

`period`는 랭킹 집계 기간입니다.

| 값 | 설명 |
| --- | --- |
| ALL | 전체 게시글 기준 |
| DAILY | 최근 1일 내 생성된 게시글 기준 |
| WEEKLY | 최근 7일 내 생성된 게시글 기준 |

## 6. 테이블 설계

테이블명: `posts`

| 컬럼 | 타입 | 설명 |
| --- | --- | --- |
| id | BIGINT | 게시글 ID, PK |
| title | VARCHAR(100) | 제목 |
| content | VARCHAR(3000) | 내용 |
| author | VARCHAR(50) | 작성자 |
| view_count | BIGINT | 조회수 |
| like_count | BIGINT | 좋아요 수 |
| created_at | TIMESTAMP | 생성 시각 |
| updated_at | TIMESTAMP | 수정 시각 |

## 7. 주요 구현 내용

- Controller는 요청과 응답 처리만 담당합니다.
- Service는 트랜잭션과 비즈니스 흐름을 담당합니다.
- Repository는 JPA 조회와 조회수/좋아요 직접 증가 쿼리를 담당합니다.
- Entity를 API 응답으로 직접 노출하지 않고 DTO로 변환합니다.
- 입력값 검증 실패와 게시글 없음 예외는 `GlobalExceptionHandler`에서 통일된 형식으로 응답합니다.
- 랭킹은 전체, 일간, 주간 기준으로 조회할 수 있도록 `period` 파라미터를 지원합니다.

## 8. 예외 처리 방식

존재하지 않는 게시글을 조회하거나 좋아요를 누르면 404를 반환합니다.

```json
{
  "code": "POST_NOT_FOUND",
  "message": "게시글을 찾을 수 없습니다.",
  "errors": []
}
```

Validation 실패 시 400을 반환합니다.

```json
{
  "code": "INVALID_REQUEST",
  "message": "요청 값이 올바르지 않습니다.",
  "errors": [
    {
      "field": "title",
      "message": "제목은 필수입니다."
    }
  ]
}
```

## 9. 트랜잭션 처리 방식

- 게시글 생성, 단건 조회, 좋아요 증가는 쓰기 작업이 포함되므로 `@Transactional`을 사용했습니다.
- 목록 조회와 랭킹 조회는 데이터 변경이 없으므로 `@Transactional(readOnly = true)`를 사용했습니다.
- 단건 조회는 조회수 증가가 포함되기 때문에 readOnly 트랜잭션으로 처리하지 않았습니다.

## 10. 동시성 문제 해결 방식

조회수와 좋아요 수를 Java 객체에서 읽고 더한 뒤 저장하면 동시에 여러 요청이 들어올 때 Lost Update 문제가 발생할 수 있습니다.

이를 피하기 위해 Repository에서 DB 직접 증가 쿼리를 사용했습니다.

```sql
UPDATE posts SET like_count = like_count + 1 WHERE id = ?
UPDATE posts SET view_count = view_count + 1 WHERE id = ?
```

이 방식은 DB가 하나의 UPDATE 문을 원자적으로 처리하므로 단순하면서도 현재 과제 범위에 적합합니다.
증가 쿼리 실행 결과가 0이면 해당 게시글이 없다고 판단해 `PostNotFoundException`을 발생시킵니다.
증가 후에는 최신 값을 다시 조회해 응답합니다.

## 11. 인기 랭킹 계산 방식

랭킹 점수는 다음 공식으로 계산합니다.

```text
score = likeCount * 3 + viewCount
```

정렬 기준은 다음 순서입니다.

1. `score` 높은 순
2. `score`가 같으면 `createdAt` 최신순

좋아요는 사용자의 명시적인 반응이므로 조회수보다 가중치를 높게 두었습니다.
또한 `period=DAILY`, `period=WEEKLY`를 사용하면 `createdAt`을 기준으로 최근 1일 또는 7일 내 생성된 게시글만 랭킹에 포함합니다.
이 기능은 실제 서비스에서 “오늘의 인기글”, “이번 주 인기글”처럼 랭킹을 더 유용하게 보여주기 위한 확장입니다.

## 12. 구현하면서 고민한 점

- Redis를 사용하면 랭킹 조회 성능을 높일 수 있지만, 초기 과제 범위에서는 H2 + JPA만으로 요구사항을 명확히 구현하는 것이 더 적절하다고 판단했습니다.
- 조회수와 좋아요 증가에 락을 직접 걸 수도 있지만, 단순 카운트 증가는 DB 직접 증가 쿼리가 구현과 설명 모두 간단합니다.
- 단순 전체 랭킹만 제공하면 구현은 쉽지만 실제 서비스 활용도가 낮아, 외부 인프라 없이 설명 가능한 수준에서 기간별 랭킹을 추가했습니다.
- 테스트는 단위 테스트를 많이 나누기보다, API 요청부터 DB 반영까지 확인하는 통합 테스트 중심으로 작성했습니다.

## 13. 개선 가능성

- Redis Sorted Set을 사용해 인기 랭킹 조회 성능 개선
- 조회수 증가를 Redis나 메시지 큐에 모아 배치 반영
- 운영 DB 기준 `created_at`, `like_count`, `view_count` 인덱스 설계 추가
- API 문서화를 위한 Spring REST Docs 또는 Swagger 도입
- 트래픽이 많아질 경우 읽기 모델과 쓰기 모델 분리 검토
