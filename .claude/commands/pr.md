---
description: 현재 브랜치를 /review로 점검하고 PR 초안을 만든 뒤, 사용자 검수를 받고 develop 대상으로 PR 생성
argument-hint: "[--draft] [PR에 꼭 넣을 내용이나 관련 이슈 번호]"
---

현재 브랜치로 PR을 올립니다. **사용자 승인 없이 push하거나 PR을 생성하지 마세요.**

추가 요청: $ARGUMENTS

## 1. 사전 확인

- 현재 브랜치가 `develop`이나 `main`이면 멈추고, 작업 브랜치를 만들지 사용자에게 묻습니다. 브랜치 이름은 기존 규칙대로 `{type}/{kebab-case}` 형식입니다(예: `feat/attendance-radius`, `fix/redis-auto-restart`).
- 커밋하지 않은 변경이 있으면 목록을 보여주고, 커밋할지 제외할지 묻습니다. 커밋 메시지는 기존 규칙대로 `type: 한국어 요약` 형식입니다(예: `fix: 헬스체크 재시도 횟수 변경`).
- `git fetch origin develop` 후 `git log --oneline origin/develop..HEAD`로 이 PR에 들어갈 커밋을 확인합니다. 커밋이 없으면 멈춥니다.

## 2. 사전 리뷰

`.claude/commands/review.md`를 읽고 리뷰 범위를 `origin/develop...HEAD`로 지정해 그 절차대로 관점별 서브에이전트 리뷰를 실행합니다. PR에서 제외한 미커밋 변경은 지적하지 않습니다.

- Critical 항목이 있으면 PR 초안으로 넘어가기 전에 결과를 보여주고, 먼저 고칠지 그대로 올릴지 묻습니다. 고치기로 하면 수정분을 커밋했는지 확인하고, 최종 커밋으로 리뷰를 다시 실행합니다.
- Major 항목은 초안과 함께 보여주고, PR 본문의 "주의 사항"에 남길지 사용자가 정하게 합니다.

## 3. PR 초안 작성

**제목**: `[TYPE] 한국어 요약` 형식으로 씁니다. TYPE은 `FEAT`, `FIX`, `REFACTOR`, `CHORE`, `DOCS`, `TEST` 중 커밋 내용에 맞는 것을 고릅니다.

**본문**: `.github/pull_request_template.md`의 구조를 그대로 채웁니다.
- 실제로 확인하지 않은 체크리스트 항목은 체크하지 않습니다(예: 로컬 테스트를 돌리지 않았으면 비워 둠).
- 관련 이슈를 모르면 지어내지 말고 사용자에게 묻거나 "없음"으로 둡니다.

**시각화**: 읽는 사람이 이해하기 쉬워지는 경우에만 Mermaid 다이어그램을 "아키텍처 변경 요약" 앞에 넣습니다.
- 호출 순서가 중요한 흐름(인증, 결제, Outbox 발행, 외부 API 연동)은 `sequenceDiagram`
- 새 모듈, Port, Adapter가 추가되거나 의존 관계가 바뀌면 `flowchart`
- 주문, 출석, 일정처럼 상태 전이가 바뀌면 `stateDiagram-v2`
- 설정값 변경이나 몇 줄짜리 버그 수정처럼 단순한 PR에는 넣지 않습니다.

## 4. 검수 요청

아래를 한 번에 보여주고 승인을 기다립니다.

```
브랜치: <현재 브랜치> → develop
커밋: <개수>개
사전 리뷰: Critical n · Major n · Minor n (요약)

제목: [TYPE] ...

본문:
<완성된 본문>
```

사용자가 수정을 요청하면 반영해서 다시 보여줍니다. 명확하게 승인할 때까지 다음 단계로 넘어가지 않습니다.

## 5. PR 생성

승인을 받으면:

1. 본문을 임시 파일에 저장합니다.
2. `git push -u origin <현재 브랜치>`
3. `gh pr create --base develop --title "<제목>" --body-file <임시 파일>` (인자에 `--draft`가 있으면 `--draft` 추가)
4. 생성된 PR 링크를 알려주고, CodeRabbit 리뷰가 끝나면 `/coderabbit`로 이어서 처리할 수 있다고 안내합니다.
