#!/usr/bin/env bash
# Install the claude-android skills into ~/.claude/skills/
# Run after cloning or after `git pull` to pick up changes.
set -e

REPO="$(cd "$(dirname "$0")" && pwd)"
CLAUDE_DIR="$HOME/.claude"

echo "Installing claude-android toolkit..."

mkdir -p "$CLAUDE_DIR/skills"
for d in "$REPO/skills/"*/; do
  skill="$(basename "$d")"
  rm -rf "$CLAUDE_DIR/skills/$skill"
  cp -r "$d" "$CLAUDE_DIR/skills/$skill"
  echo "  skill:   $skill"

  # The android-* slash commands used to be installed as ~/.claude/commands/<name>.md.
  # They are skills now; remove the old copy so there is only one definition.
  legacy="$CLAUDE_DIR/commands/$skill.md"
  if [ -f "$legacy" ]; then
    rm "$legacy"
    echo "           (removed legacy command $legacy)"
  fi
done

echo ""
echo "Done. New sessions pick the skills up automatically; in a running session use /reload-skills."
