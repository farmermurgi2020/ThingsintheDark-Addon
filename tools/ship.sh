#!/usr/bin/env bash
# Build, check, commit, push (when there is a remote) and copy to Zomboid\mods. Usage: tools/ship.sh "message" (no message: no commit)
set -euo pipefail
cd "$(dirname "$0")/.."
ROOT="$(pwd -W 2>/dev/null || pwd)"; GAME="${PZ_DIR:-D:/SteamLibrary/steamapps/common/ProjectZomboid}"; MOD=ThingsintheDarkAddon
cmp -s "$MOD/mod.info" "$MOD/42/mod.info" || { echo "!! the two mod.info differ"; exit 1; }
bash tools/build-java.sh
echo "== Lua"
( cd "$GAME" && "${JDK:-$HOME/tools/jdk25}/bin/java" -cp projectzomboid.jar "$ROOT/tools/Sim.java" "$ROOT/$MOD/42/media/lua" "$ROOT/tools/check.lua" )
if [ -n "${1:-}" ]; then
  git add -A
  git commit -q -m "$1" -m "Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>"
  git remote | grep -q . && git push -q || echo "   no remote: not pushed"
  git log --oneline -1
fi
echo "== copy to Zomboid\\mods"
node tools/mirror.js "$MOD" "$USERPROFILE/Zomboid/mods/$MOD"
