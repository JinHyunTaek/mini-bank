#!/bin/bash
file=$(jq -r '.tool_input.file_path // empty')   # stdin JSON에서 바로 꺼냄
[[ "$file" == *.java ]] || exit 0                 # 자바 파일만
google-java-format --aosp --replace "$file"      # 그 파일 하나만 포맷