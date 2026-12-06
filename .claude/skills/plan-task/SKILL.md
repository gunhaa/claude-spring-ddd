---
name: plan-task
description: '이 프로젝트의 계획을 plan.md + task.md 한 쌍으로 만들고, 갱신하고, 끝나면 plan/archive로 옮긴다. 기준을 넘는 주요 결정은 docs/adr에 ADR로 남긴다. 새 기능·작업 단위를 계획할 때, 작업 진행 상태를 체크할 때, 주요 설계 결정을 기록할 때, 계획을 마무리·보관할 때 사용. 예를 들어 "OO 기능 계획 세워줘", "task 업데이트해줘", "이 결정 ADR로 남겨줘", "이 계획 아카이브해줘", "/plan-task new 상품 조회 API", "/plan-task new 주문 취소 500 수정 #12", "/plan-task adr 세션 기반 인증".'
---

# plan-task

계획은 **작업 단위마다 폴더 하나**에 `plan.md`(무엇·왜)와 `task.md`(실행 체크리스트) 한 쌍으로 관리한다.

```text
plan/
├── 001-<slug>/         # 진행 중인 계획
│   ├── plan.md
│   └── task.md
├── 002-<slug>/
└── archive/            # 끝난 계획 보관
    └── 00N-<slug>/
```

## 규칙

- 폴더 이름: `NNN-<kebab-case-slug>` (예: `001-product-api`). 번호는 `plan/`과 `plan/archive/`를 **모두** 확인해 가장 큰 번호 + 1, 세 자리로 맞춘다.
- 템플릿: 이 스킬 폴더의 `templates/plan.md`, `templates/task.md`를 복사해서 채운다. `{{...}}` 자리표시자는 하나도 남기지 않는다. 내용을 모르는 칸은 지우지 말고 "미정"으로 둔다.
- 날짜는 절대 날짜(`YYYY-MM-DD`)로 적는다.
- 상태 표기: `[ ]` 할 일 · `[~]` 진행 중 · `[x]` 완료 · `[-]` 취소(이유를 한 줄로 덧붙임).
- 내용은 한국어로 쓰고, 코드 식별자와 기술 용어는 원문 그대로 둔다.
- **ADR**: 결정은 기본적으로 `plan.md` 결정 기록에 남긴다. [`docs/adr/README.md`](../../../docs/adr/README.md)의 기준을 **모두** 넘는 결정만 사용자에게 ADR로 제안하고, 동의하면 `adr` 동작으로 만든다. 기준을 넘지 않는 결정에 "ADR 없이 남긴다" 같은 줄은 적지 않는다.

## 동작

### new: 새 계획 만들기

1. 다음 번호와 slug를 정한다. slug가 애매하면 사용자에게 제안하고 진행한다.
2. `plan/NNN-<slug>/`에 두 템플릿을 복사해 채운다.
   - `plan.md`: 목표, 범위(포함·제외), 설계, 결정 기록, 열린 질문
   - `task.md`: `plan.md`의 설계를 **TDD 한 사이클(Red→Green→Refactor)로 끝낼 수 있는 크기**의 작업으로 쪼갠다. 단계(Phase)로 묶고, 각 단계에 완료 기준을 적는다.
   - 코드 구현은 `tdd-agent-teams` 스킬로 진행한다. 이 스킬은 작업을 만들고 기록만 한다.
   - 설계에 ADR 기준을 넘는 결정이 있으면 사용자에게 제안하고, 동의하면 `adr` 동작으로 `제안` 상태의 ADR을 함께 만든다.
3. 상태는 `진행 중`, 시작일은 오늘로 적는다. 인자에 이슈 번호(`#N`)가 있으면 `관련 이슈`에 적고, 이슈 본문(`gh issue view N`)을 목표·범위·완료 기준의 출발점으로 쓴다.
4. **Draft PR**: `pr-draft` 스킬의 open을 실행한다(브랜치 `NNN-slug` 생성 → 계획 커밋 → push → `gh pr create --draft`). remote가 없으면 브랜치·커밋까지만 한다.

### update: 진행 상태 갱신

- 작업이 끝나면 `task.md`의 체크박스를 바꾸고, 필요하면 `> 메모:` 줄로 결과(예: 테스트 통과, 커밋)를 남긴다.
- 설계 결정이 생기면 `plan.md`의 결정 기록 표에 날짜·결정·이유를 추가한다. ADR 기준을 넘으면 사용자에게 ADR을 제안한다.
- 작업 중 새로 할 일이 생기면 알맞은 단계에 `[ ]`로 추가한다. 몰래 범위를 넓히지 말고 사용자에게 알린다.

### archive: 완료된 계획 보관

1. `task.md`에 `[ ]` 또는 `[~]`가 남아 있으면 **옮기기 전에** 사용자에게 보여주고, 다른 계획으로 넘길지 `[-]` 취소로 닫을지 묻는다.
2. **최종 검증**: `./gradlew check`와 `npx markdownlint-cli2`를 직접 실행한다(테스트·ArchUnit·Spotless·Checkstyle·markdownlint, 기준은 `AGENTS.md` 1절 ⑤). 판정 단계이므로 `spotlessApply`·`--fix`는 붙이지 않는다.
   - 하나라도 실패하면 **archive를 멈추고** 실패 내용을 사용자에게 보여준다. 고칠 일은 `task.md`에 `[ ]`로 추가한다. 서식만 틀렸으면 `spotlessApply`(Java)·`npx markdownlint-cli2 --fix`(`.md`)로 고치고 바뀐 파일을 알린 뒤 다시 검사한다.
   - `build/test-results/test/TEST-*ArchitectureTest.xml`에서 ArchUnit 규칙이 실제로 실행됐는지(`tests` > 0, `failures`·`errors` = 0) 확인한다.
   - 통과하면 `task.md` 맨 아래에 `> 최종 검증: <날짜> ./gradlew check·markdownlint 통과, 테스트 <n>/<n>`을 남긴다.
3. `plan.md`의 상태를 `완료`로 바꾸고 완료일을 적는다. 회고 칸(잘된 점, 아쉬운 점, 다음 계획으로 넘길 것)을 채운다.
4. **ADR**: 결정 기록에서 `→ ADR-NNNN`으로 가리킨 ADR이 여전히 기준을 넘는지 다시 본다. 남길 것은 상태를 `승인`으로, `docs/adr/README.md` 목록도 `승인`으로 바꾼다. 계획 중에 의미가 없어진 `제안` ADR은 사용자에게 알리고 파일과 목록 행을 지운다.
5. 루트의 `ARCHITECTURE.md`가 이 계획으로 바뀐 구조를 모두 반영하는지 코드와 대조해 확인한다. 빠진 게 있으면 현재 상태로 고친다.
6. 폴더를 통째로 `plan/archive/`로 옮긴다: `mv plan/NNN-<slug> plan/archive/`. 번호는 바꾸지 않는다.
7. **PR Ready**: `pr-draft` 스킬의 ready를 실행한다(archive 커밋 → push → PR 본문에 실제 변경·최종 검증 반영 → `gh pr ready`). 머지는 사용자가 한다.

### adr: ADR 만들기

`/plan-task adr <제목>`. `new`·`update` 중 기준을 넘는 결정이 생겼을 때도 이 절차를 따른다.

1. 결정이 [`docs/adr/README.md`](../../../docs/adr/README.md)의 기준 두 가지를 **모두** 넘는지 판단하고, 판단 이유와 함께 사용자에게 보여 동의를 받는다. 하나라도 넘지 않으면 `plan.md` 결정 기록에 두자고 제안하고 멈춘다.
2. 번호는 `docs/adr/`에서 가장 큰 번호 + 1, 네 자리. 파일은 `docs/adr/NNNN-<kebab-case-slug>.md`.
3. 이 스킬 폴더의 `templates/adr.md`를 복사해 채운다. 상태는 `제안`, 계획 칸은 진행 중인 계획의 `NNN-slug`, PR 칸은 그 계획의 PR 번호(없으면 `미정`). 한 화면(30줄 안팎)을 넘기면 구현 세부를 덜어낸다.
4. `docs/adr/README.md` 목록에 한 행(`ADR-NNNN`, 결정 한 줄, `제안`)을 추가한다.
5. 진행 중인 계획의 `plan.md` 결정 기록에 한 행을 추가한다. 이유 칸에는 `→ ADR-NNNN`만 적는다. 링크는 걸지 않는다(archive 때 계획 폴더가 옮겨진다).
6. 결정을 바꾸는 ADR이면 기존 ADR의 상태 칸만 `대체됨 → ADR-NNNN`으로 바꾸고 본문은 그대로 둔다. 목록의 상태도 바꾼다.

### status: 현황 보기

`plan/*/task.md`를 읽고 계획마다 완료 수/전체 수, 진행 중인 항목을 짧게 요약한다. `archive/`는 사용자가 요청할 때만 포함한다.
