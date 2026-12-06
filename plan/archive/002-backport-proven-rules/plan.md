# 002. 실사용에서 검증된 규칙 반영 — plan

> **무엇을, 왜** 만드는지 다룬다. 작업 항목과 진행 상태는 [task.md](./task.md)에서 관리한다.

| 항목 | 값 |
|---|---|
| 상태 | 완료 <!-- 진행 중 / 보류 / 완료 --> |
| 시작일 | 2026-12-06 |
| 완료일 | 2026-12-06 |
| 관련 계획 | 없음 |
| 관련 이슈 | 없음 |
| PR | #1 |

## 1. 목표

이 템플릿으로 시작한 프로젝트에서 실제로 쓰며 다듬은 공통 규칙을 템플릿에 반영한다. 새 프로젝트가 처음부터 컨텍스트별 예외, 타임아웃이 걸린 외부 API 호출, 좁힌 Repository, 주석이 달린 스키마, ADR 흐름을 갖고 시작한다.

## 2. 범위

### 포함

- **예외 구조**: `BusinessException` → `DomainException`(abstract) + `CommonException`, `ErrorType`에 `UNAVAILABLE`·`EXTERNAL_FAILURE`
- **RestClient**: 의존성, `spring.http.clients` 타임아웃 설정, `infrastructure`의 `web.client` 허용, 사용 규칙
- **계층 규칙**: Spring Data Repository는 `Repository<T, ID>`만 상속, `common.web`은 presentation에서만 사용 (ArchUnit)
- **DB 규칙**: 첫 배포 전 `V1` 하나, 테이블 복수형, 모든 테이블·컬럼 `COMMENT` + `SchemaConventionTest`
- **ADR**: `docs/adr/`(목록 비움), 템플릿, `plan-task`·`tdd-agent-teams`·`pr-draft`·AGENTS 연결

### 제외

- Spring Security 기본 구성(세션, CSRF, 401·403 Problem Details): 인증 방식은 프로젝트마다 다른 결정이라 기본 템플릿에 넣지 않는다
- Spring Security HTTP 클라이언트 주입(`OAuth2HttpClientConfig`, ID 토큰 디코더): OAuth 전용
- 머지 규칙(일반 머지)·CI 경로 필터·`.gitignore`: 이번 범위에서 빼기로 함(사용자 결정)
- 그 프로젝트에서 쓴 ADR: 프로젝트 고유 결정이라 옮기지 않는다. 템플릿의 ADR 목록은 비워 둔다

## 3. 설계

출처는 이 템플릿으로 시작한 프로젝트에서 테스트와 함께 검증된 코드와 규칙이다. 그 테스트를 먼저 옮겨 실패시키고(Red) 코드를 옮겨 통과시킨다(Green). 템플릿에는 Bounded Context가 없으므로 컨텍스트 예외·Repository·RestClient의 예시는 테스트 전용 클래스와 CONVENTIONS 예시 코드로 보인다.

### 3.1 예외 구조

| 타입 | 역할 |
|---|---|
| `DomainException` (abstract) | 컨텍스트 예외의 부모. 생성자 `(ErrorCode)`·`(ErrorCode, Throwable cause)`만. 응답 `detail`은 항상 `ErrorCode.message()` |
| `XxxException` (컨텍스트, final) | `domain`에 `XxxErrorCode`와 함께 둔다. 자기 `XxxErrorCode`만 받아 다른 컨텍스트 코드를 넣으면 컴파일 오류 |
| `CommonException` | 컨텍스트에 속하지 않는 실패(`CommonErrorCode`: 미인증·권한 없음 등). `DomainException`과 별개 |
| `ErrorType` | `UNAVAILABLE`(503), `EXTERNAL_FAILURE`(502) 추가 |
| `GlobalExceptionHandler` | 두 예외를 각각 잡아 같은 private 메서드로 응답. 5xx면 cause와 함께 ERROR 로그, 4xx면 WARN |

`BusinessException`과 `(code, detail)` 생성자는 지운다. 동적 문구로 내부 값이 응답에 새는 길을 막는다.

### 3.2 RestClient

- `spring-boot-starter-restclient`(+ `-test`). 외부 호출 타임아웃은 `spring.http.clients.connect-timeout`·`read-timeout` ← `HTTP_CLIENT_CONNECT_TIMEOUT`·`HTTP_CLIENT_READ_TIMEOUT`(ms, 기본 3000·10000).
- 구현은 `infrastructure`에서 Boot가 주는 `RestClient.Builder`를 주입받아 `baseUrl(...)`로 만든다(타임아웃이 적용된 빌더). `RestClientResponseException`·`RestClientException`은 컨텍스트 예외(`EXTERNAL_FAILURE` 등, cause 보존)로 바꾼다. 외부 호출은 트랜잭션 밖에서 한다.
- `infrastructure`는 웹 계층 중 `org.springframework.web.client`만 import할 수 있다(import-control, CONVENTIONS 표).
- 테스트는 `@RestClientTest` + `MockRestServiceServer`. 타임아웃 값 바인딩은 `AppApplicationTests`가 `HttpClientSettings`로 확인한다.

### 3.3 계층 규칙 (ArchUnit)

- `SPRING_DATA_REPOSITORIES_EXPOSE_ONLY_DOMAIN_METHODS`: Spring Data Repository 인터페이스는 `CrudRepository`·`PagingAndSortingRepository`(따라서 `JpaRepository`)를 상속하지 않는다. `JpaXxxRepository extends Repository<T, ID>, XxxRepository`.
- `WEB_COMMONS_ONLY_IN_PRESENTATION`: `domain`·`application`·`infrastructure`는 `common.web`에 의존하지 않는다. import-control에 이미 있는 규칙의 ArchUnit 짝이다.

### 3.4 DB 규칙

- 첫 배포 전에는 `V1__init_schema.sql` 하나를 고쳐 가며 쓰고, 첫 배포 때 동결한다. 그 뒤로는 `V{n}__{설명}.sql` 추가.
- 테이블 이름은 복수형, 제약·인덱스 이름은 `uk_`·`fk_`·`idx_` + 테이블 + 용도.
- 모든 테이블·컬럼에 MySQL `COMMENT`. `SchemaConventionTest`가 Flyway 이력 테이블을 뺀 전체를 검사한다. 템플릿에는 운영 마이그레이션이 없으므로 테스트 전용 테이블(`R__test_only_tables.sql`)도 같은 규칙을 지켜 이 테스트의 대상이 된다.

### 3.5 ADR

기본값은 쓰지 않음, 두 기준(되돌리기 비쌈, "왜?"가 남음)을 모두 만족하고 사용자가 동의한 결정만. `docs/adr/README.md`가 기준의 유일한 출처이고 목록은 비워 둔다.

## 4. 결정 기록

| 날짜 | 결정 | 이유 |
|---|---|---|
| 2026-12-06 | 범위는 예외·RestClient·Repository·`common.web` 규칙·DB 규칙·ADR (사용자 결정) | 머지 규칙·CI 필터는 이번에 빼고, Security는 프로젝트마다 다른 결정이라 기본 템플릿에서 제외 |
| 2026-12-06 | `BusinessException`은 deprecated로 남기지 않고 지운다 | 템플릿이라 기존 사용자 코드가 없다. 두 방식이 공존하면 새 프로젝트가 어느 쪽을 따를지 헷갈린다 |
| 2026-12-06 | Repository 규칙은 `JpaRepository`·`CrudRepository`·`PagingAndSortingRepository` 상속만 막고, `JpaSpecificationExecutor`·`QueryByExampleExecutor` 같은 실행기 mixin은 막지 않는다 (사용자 결정) | application은 domain 인터페이스 타입으로만 Repository를 받고 infrastructure 의존은 계층 규칙이 막으므로 추가 메서드가 밖으로 노출되지 않는다. `JpaRepository`는 습관적 기본값이라 자동으로 막을 가치가 있지만 실행기는 명시적으로 고르는 선택이라 리뷰로 충분하고, 막으면 domain 메서드를 Specification으로 구현하는 정당한 사용도 막힌다 |
| 2026-12-06 | 검증된 코드의 이식이라 task마다 팀을 띄우지 않고 리드가 Red→Green을 하고, Refactor 리뷰는 Phase마다 한 번 받는다 (사용자 결정) | 결과가 분명한 작은 task가 많아 팀 스폰 비용이 크다. Phase 리뷰가 매번 빠진 문서 갱신을 찾아 보완 장치로 충분했다 |
| 2026-12-06 | ArchUnit·Checkstyle 규칙과 문서의 예시 코드는 임시 fixture로 "규칙 전 통과 → 위반 실패 → 준수 통과"를 확인하고 fixture를 지운다 | 템플릿에는 Bounded Context가 없어 규칙의 검사 대상이 0개다. 도구 설정을 영구 fixture로 검증하지 않기로 한 001 결정을 따른다 |
| 2026-12-06 | 원본에서 간접적으로만 검증되던 동작(공통 오류 코드의 `ErrorType`, 5xx cause 로그, 빈 응답 처리)은 템플릿에 테스트·예시를 더한다 | 원본은 보안 설정·실제 외부 연동이 대신 검증했지만 템플릿에는 그 코드가 없다 |
| 2026-12-06 | 한 계획·한 PR로 진행하고 Phase로 나눈다 | 모두 실사용에서 검증된 변경의 이식이고 CONVENTIONS·AGENTS·ARCHITECTURE를 함께 고친다. Phase마다 커밋해 이력은 나뉜다 |

## 5. 열린 질문

- 없음

## 6. 회고 (완료 시 작성)

- 잘된 점: 원본 테스트를 먼저 옮겨 Red를 본 뒤 코드를 옮겨, 이식에서도 TDD 흐름이 유지됐다. Red가 컴파일 실패뿐일 때는 의존성만 넣거나 변이를 넣어 단언이 실제로 동작하는지 한 번 더 확인했다. 문서의 예시 코드를 문서에서 그대로 추출해 컴파일·테스트해, 복사해 쓸 코드가 실제로 돈다는 것을 보장했다
- 아쉬운 점: Phase마다 리뷰가 같은 사실을 요약한 다른 문서(AGENTS 5절, PR 템플릿, ARCHITECTURE 목록, Bean 표)의 빠진 갱신을 찾았다. 규칙을 바꿀 때 그 규칙을 언급하는 곳을 먼저 grep하는 습관이 필요하다. 첫 계획 커밋에 비공개 프로젝트 이름이 들어가 push 전에 다시 만들었다
- 다음 계획으로 넘길 것: 이번에 제외한 머지 규칙(일반 머지·머지 커밋 메시지 설정)·CI 경로 필터·`.gitignore`. Spring Security 기본 구성은 선택 모듈이나 문서 형태로 검토
