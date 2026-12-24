#!/bin/bash
input=$(cat) # Claude Code가 stdin으로 JSON을 넘겨줌
file=$(echo "$input" | jq -r '.tool_input.file_path // empty')

[[ "$file" == */db/migration/V*.sql ]] || exit 0 # 마이그레이션이 아니면 통과 ([[ ... ]]: 조건 검사)

# "origin/main에 이 파일이 있나?" 있으면 참(0). then 실행, 없으면 거짓 (exit 0으로 빠짐)
rel="${file#$CLAUDE_PROJECT_DIR/}"
if git -C "$CLAUDE_PROJECT_DIR" cat-file -e "origin/main:$rel" 2>/dev/null; then
  echo "이미 main에 병합된 마이그레이션($rel)은 수정 금지. 새 버전 파일(V다음번호__설명.sql)을 만들 것." >&2
  exit 2 # 2 = 차단, stderr 내용이 Claude에게 전달됨
fi
exit 0