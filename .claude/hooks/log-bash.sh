#!/bin/bash
cmd=$(jq -r '.tool_input.command // empty')
mkdir -p "$CLAUDE_PROJECT_DIR/.claude/logs"
echo "$(date '+%F %T') $cmd" >> "$CLAUDE_PROJECT_DIR/.claude/logs/bash.log"