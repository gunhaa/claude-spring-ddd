# 002. 실사용에서 검증된 규칙 반영 — task

> [plan.md](./plan.md)를 실행 단위 작업으로 쪼개 진행 상태를 관리한다.
> 표기: `[ ]` 할 일 · `[~]` 진행 중 · `[x]` 완료 · `[-]` 취소(이유 기재)

## Phase 1. 예외 구조

완료 기준: `BusinessException`이 없고, 컨텍스트 예외(테스트 전용 하위 클래스)와 `CommonException`이 `GlobalExceptionHandler`에서 `ErrorType`대로 응답하며, 5xx는 cause와 함께 로그에 남는다

- [x] `DomainException`(abstract, `(code)`·`(code, cause)`): 메시지는 `ErrorCode.message()`, cause 보존. `DomainExceptionTest`(테스트 전용 하위 클래스)
  > 메모: 2026-12-06 `DomainExceptionTest` 3개(컴파일 실패로 Red 확인) → 통과. 테스트의 `TEST_FAILURE`는 `ErrorType` 확장 전이라 `INTERNAL`로 둠. 리드가 직접 이식
- [x] `CommonException` + `CommonErrorCode`에 `UNAUTHENTICATED`·`FORBIDDEN`: `CommonExceptionTest`, `CommonException`은 `DomainException`이 아니다
  > 메모: 2026-12-06 `CommonExceptionTest` 5개 통과. 원본에 없던 "미인증·권한 없음 코드의 `ErrorType`" 테스트를 추가해 Red 확인(템플릿엔 이 코드를 쓰는 보안 테스트가 없음)
- [x] `ErrorType`에 `UNAVAILABLE`(503)·`EXTERNAL_FAILURE`(502), `GlobalExceptionHandler`가 두 예외를 처리. `BusinessException`·`BusinessExceptionTest` 삭제, `GlobalExceptionHandlerTest` 갱신
  > 메모: 2026-12-06 `GlobalExceptionHandlerTest` 21개(컴파일 실패로 Red 확인) → 통과, 전체 59/59. 원본에 없던 5xx cause ERROR 로그·4xx cause 미기록 테스트 추가, 5xx 로그에서 cause를 빼는 변이로 실패함을 확인. Security 자동 구성 제외는 템플릿에 Security가 없어 뺌
- [x] 문서: CONVENTIONS 7절(컨텍스트 예외 규칙)·13절 예시, AGENTS 6절, ARCHITECTURE 3.1·6.1·8절
  > 메모: 2026-12-06 CONVENTIONS 4절(실제 절 번호. 컨텍스트 예외 규칙과 `ProductException` 모양 예시 추가)·13절 예시, AGENTS 6절, ARCHITECTURE 3.1·6.1·8절, `ErrorCode.message()` Javadoc 갱신. `./gradlew check`·markdownlint 통과

> Phase 1 Refactor 리뷰(2026-12-06, tdd-refactor): 테스트 경로·메서드의 `business` 이름을 `domain`으로, `DomainException` Javadoc 용어를 "컨텍스트 예외"로 맞춤. 남은 지적 없음, 59/59 통과

## Phase 2. RestClient

완료 기준: 앱의 `HttpClientSettings`에 `HTTP_CLIENT_*` 타임아웃이 들어가고, `infrastructure`가 `web.client`를 import해도 Checkstyle을 통과하며, CONVENTIONS만 보고 외부 API 클라이언트를 만들 수 있다

- [x] 의존성(`spring-boot-starter-restclient`, `-test`)과 `spring.http.clients` ← `HTTP_CLIENT_*`(`.env.example`, `test.env`): `AppApplicationTests`에 타임아웃 바인딩 테스트
  > 메모: 2026-12-06 `AppApplicationTests.httpClientSettings_useConfiguredTimeouts` 추가. 의존성 전 컴파일 실패, 의존성만 넣었을 때 `expected: 3S but was: null`로 Red 2단계 확인 → 설정 후 전체 60/60
- [x] import-control: `infrastructure`에서 `org.springframework.web.client` 허용(disallow보다 먼저), CONVENTIONS 1절 표 갱신
  > 메모: 2026-12-06 임시 fixture(`sample.infrastructure`)로 `RestClient` import가 막히는 Red 확인 → 허용 후 통과, `web.bind` import는 여전히 막힘을 확인하고 fixture 삭제(템플릿 001의 도구 설정 검증 방식). ArchUnit에는 짝을 맞출 규칙 없음
- [x] 문서: CONVENTIONS에 외부 API 호출 규칙(`RestClient.Builder` 주입·`baseUrl`, 예외 변환과 cause 보존, 트랜잭션 밖 호출, `@RestClientTest` + `MockRestServiceServer`), ARCHITECTURE 설정 절
  > 메모: 2026-12-06 CONVENTIONS 14절 신설(절 번호를 밀지 않으려고 끝에 둠)·7절 한 줄, ARCHITECTURE 3.3·7·8절, AGENTS·README 요약. 예시 코드(`StockApiReader`·테스트)는 임시 `product` fixture로 컴파일·`@RestClientTest` 2/2·Checkstyle·ArchUnit 17개 통과를 확인한 뒤 그대로 옮기고 fixture 삭제

> Phase 2 Refactor 리뷰(2026-12-06, tdd-refactor): 9절 Bean 표에서 외부 API 클라이언트를 `@Component`로, 14절 트랜잭션 설명을 "클래스 수준 readOnly 금지·저장은 다른 서비스의 `@Transactional` 메서드"로 바로잡음. 리드가 빈 본문 null 검사·본문 변환 실패 설명·13절→14절 참조를 더하고, 14절 코드 블록을 그대로 추출한 fixture로 재검증(2/2, ArchUnit 17). `AppApplicationTests`의 `@Autowired` 변경은 빈이 없을 때 다른 테스트까지 깨지므로 `getBean`으로 유지

## Phase 3. 계층 규칙 (ArchUnit)

완료 기준: 두 규칙이 `ArchitectureTest`에 있고, 위반 예시를 넣으면 실패함을 확인했다

- [x] `SPRING_DATA_REPOSITORIES_EXPOSE_ONLY_DOMAIN_METHODS` + CONVENTIONS의 Repository 규칙(`Repository<T, ID>` + domain 인터페이스, 메서드 이름은 Spring Data 규칙)
  > 메모: 2026-12-06 임시 `sample` fixture로 확인: 규칙 없을 때 `JpaRepository` 상속도 17/17 통과(빈틈) → 규칙 추가 후 이 규칙만 실패 → `Repository<T, ID>` + domain 인터페이스로 바꾸면 18/18 통과. fixture 삭제. CONVENTIONS 2절에 규칙과 `ProductRepository` 예시, ARCHITECTURE 3.2 ArchUnit 검사 목록 갱신
- [x] `WEB_COMMONS_ONLY_IN_PRESENTATION`
  > 메모: 2026-12-06 임시 fixture(application이 import 없이 FQN으로 `FieldViolation` 참조)는 규칙 전 ArchUnit 18/18·Checkstyle 위반 0으로 둘 다 놓침 → 규칙 추가 후 이 규칙만 실패 → presentation에서 쓰면 19/19 통과. fixture 삭제. 템플릿엔 `common.security`가 없어 `common.web`만 대상. import-control 주석, ARCHITECTURE 3.2 갱신

> Phase 3 Refactor 리뷰(2026-12-06, tdd-refactor): ARCHITECTURE 3.2의 `common.web` 사용 금지 범위에 infrastructure 추가(빠진 갱신), `WEB_COMMONS_ONLY_IN_PRESENTATION`을 계층 절로 옮김. Spring Data 4.2.0 계층(`JpaRepository` → `ListCrudRepository`·`ListPagingAndSortingRepository`)이 모두 규칙에 걸림을 javap로 확인. 남은 지적: `JpaSpecificationExecutor`(일괄 `update`·`delete` 포함)·`QueryByExampleExecutor`는 `Repository`를 상속하지 않아 규칙을 통과함 → 막지 않기로 함(plan.md 결정 기록)

## Phase 4. DB 규칙

완료 기준: 테스트 전용 테이블이 복수형·`COMMENT` 규칙을 지키고, `SchemaConventionTest`가 테이블·컬럼 `COMMENT` 누락을 잡는다

- [x] `R__test_only_tables.sql`을 복수형 이름과 `COMMENT`로 바꾸고 테스트 Entity의 `@Table` 맞춤
  > 메모: 2026-12-06 아래 테스트를 먼저 옮겨 Red를 본 뒤 고침(순서 바꿈). `JpaAuditingTest`는 `@Table` 두 줄만 바뀜
- [x] `SchemaConventionTest`: Flyway 이력 테이블을 뺀 모든 테이블·컬럼에 `COMMENT`
  > 메모: 2026-12-06 3개 모두 Red(테이블·컬럼 COMMENT 없음, 단수형 이름) → `R__` 교체 후 통과, 전체 65/65. "검사 대상 테이블이 있다" 검사는 템플릿의 테스트 테이블 이름을 기대하도록 바꿔, 빈 스키마 통과와 이름 규칙을 함께 막음
- [x] 문서: CONVENTIONS 12절(첫 배포 전 `V1` 하나·동결, 이름 규칙, `COMMENT`), `tdd-green` 마이그레이션 지침, AGENTS 저장소 지도, ARCHITECTURE 설정·테스트 절
  > 메모: 2026-12-06 예시 이름은 `products`·`order_items`·`uk_products_code`로 일반화, 템플릿엔 V1이 없어 "첫 Entity를 만들 때 만든다"를 더함. `tdd-green`에 복수형·`COMMENT`도 적음. ARCHITECTURE 7·8절(스키마 규칙 행 추가)

> Phase 4 Refactor 리뷰(2026-12-06, tdd-refactor): 컬럼 COMMENT 검사도 `BASE TABLE`만 보게 함(MySQL은 뷰 컬럼에 COMMENT를 못 단다), AGENTS 5절·PR 템플릿의 "마이그레이션 추가"를 V1 수정/동결 후 추가로 맞춤(빠진 갱신). SQL 동작과 R__ 체크섬(컨테이너 재사용 없음) 문제없음 확인, 65/65

## Phase 5. ADR

완료 기준: `docs/adr/README.md`만 읽어도 언제·어떻게 쓰는지 알 수 있고, 계획 흐름의 각 단계가 그 문서를 가리킨다

- [x] `docs/adr/README.md`(목록 비움), `.claude/skills/plan-task/templates/adr.md`
  > 메모: 2026-12-06 출처 프로젝트의 README에서 목록을 "아직 없음"으로 비우고 계획 이름 예시를 `NNN-slug`로, 템플릿의 `다시 볼 때` 예시를 일반화. README.md 문서 표에 `docs/adr/` 추가
- [x] `plan-task` SKILL.md·`templates/plan.md`, `tdd-agent-teams`, `pr-draft`(ADR 줄만), AGENTS(작업 흐름·상황 표·2절·지도·6절)
  > 메모: 2026-12-06 `plan-task`·plan 템플릿·`tdd-agent-teams`는 ADR 차이뿐이라 파일째 옮김. `pr-draft`는 ADR 두 줄만(머지 규칙·archive 링크 줄은 범위 밖이라 제외). AGENTS의 ADR 줄 6개가 출처와 같음을 diff로 확인. 비공개 이름 0건, markdownlint 통과

## Phase 6. 최종 검증

완료 기준: `./gradlew check`·`npx markdownlint-cli2` 통과, `ArchitectureTest` 실행 확인

- [x] 최종 검증과 결과 기록
  > 메모: 2026-12-06 `./gradlew check` 통과(마지막 실행 뒤 문서만 바뀌어 `test`는 UP-TO-DATE), 결과 XML 65/65, `ArchitectureTest` 19개 실패 0, markdownlint 0 issues

> 최종 검증: 2026-12-06 ./gradlew check·markdownlint 통과, 테스트 65/65
