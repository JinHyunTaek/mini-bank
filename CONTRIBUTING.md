# 작업 방식

## 흐름
1. 이슈를 만든다 (템플릿 사용)
2. `main`에서 브랜치를 딴다: `feature/<이슈번호>-<짧은-설명>` (예: `feature/3-transfer`)
   - 버그는 `fix/`, 설정·환경은 `chore/`
3. 작은 커밋 여러 개로 작업한다
4. PR을 올린다 (템플릿 사용). CI가 통과하고 리뷰 승인을 받아야 병합할 수 있다
5. 병합은 Squash merge

## 커밋 메시지
`종류(범위): 무엇을` 형식 ([Conventional Commits](https://www.conventionalcommits.org/ko/v1.0.0/))

| 종류 | 언제 |
|---|---|
| feat | 기능 추가 |
| fix | 버그 수정 |
| refactor | 동작은 그대로, 구조만 바꿈 |
| test | 테스트만 추가·수정 |
| docs | 문서 |
| chore | 빌드·설정·환경 |

예: `feat(transfer): 잔액 부족 시 이체 거절`

커밋 하나에는 한 가지 변경만 담는다.

## 충돌 줄이기
- 작업 시작 전, PR 올리기 전에 `git fetch origin && git rebase origin/main`
- 충돌을 풀었으면 `./gradlew test`를 다시 돌린 뒤 `git push --force-with-lease`
- 브랜치를 오래 들고 있지 않는다

## 로컬 실행
Docker를 켠 상태에서 `src/test/java/.../TestMiniBankApplication`을 실행하면 Testcontainers가 Oracle을 띄우고 앱이 그 DB에 붙는다.
