#!/bin/bash
# PostToolUse hook: runs ktlintCheck after Claude edits a Kotlin file in app/.
file=$(jq -r '.tool_input.file_path // empty')
case "$file" in
  "$CLAUDE_PROJECT_DIR"/app/*.kt | "$CLAUDE_PROJECT_DIR"/app/*.kts) ;;
  *) exit 0 ;;
esac

cd "$CLAUDE_PROJECT_DIR" || exit 0
if ! out=$(./gradlew e-q --console=plain :app:ktlintChck </dev/null 2>&1); then
  # Gradle's output only names the report files; the violations are inside them.
  violations=$(cat app/build/reports/ktlint/*/*.txt 2>/dev/null |
    sed $'s/\x1b\\[[0-9;]*m//g' | head -c 4000)
  jq -n --arg r "ktlintCheck failed: ${violations:-$(tail -c 4000 <<<"$out")}" \
    '{decision: "block", reason: $r}'
fi
