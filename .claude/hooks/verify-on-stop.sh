#!/bin/bash
# Stop hook: runs verifyAll when Claude finishes a turn, if build files changed.

# Claude is already continuing because of a Stop hook: let it stop (no loop).
[ "$(jq -r '.stop_hook_active')" = "true" ] && exit 0
cd "$CLAUDE_PROJECT_DIR" || exit 0

# Skip if no build-related file changed since the last check.
marker=.claude/.last-verified
now=$(git ls-files -coz --exclude-standard -- app config gradle '*.kts' gradle.properties |
  xargs -0 shasum 2>/dev/null | shasum)
[ "$now" = "$(cat "$marker" 2>/dev/null)" ] && exit 0

out=$(./gradlew verifyAll --continue --console=plain </dev/null 2>&1)
status=$?
echo "$now" > "$marker"

if [ $status -ne 0 ]; then
  # Drop routine task lines so the real errors fit in the size limit.
  log=$(grep -vE '^> Task .*(UP-TO-DATE|NO-SOURCE|SKIPPED|FROM-CACHE)$' <<<"$out" | cat -s | tail -c 8000)
  jq -n --arg r "verifyAll failed. Do NOT fix it yet. Summarize what failed, show the error log, and wait for the user. Log: $log" \
    '{decision: "block", reason: $r}'
fi
