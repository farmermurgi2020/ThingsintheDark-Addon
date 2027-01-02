#!/usr/bin/env bash
# Build, check, commit, push (when there is a remote) and copy to Zomboid\mods. Usage: tools/ship.sh "message" (no message: no commit)
set -euo pipefail
cd "$(dirname "$0")/.."
ROOT="$(pwd -W 2>/dev/null || pwd)"; GAME="${PZ_DIR:-D:/SteamLibrary/steamapps/common/ProjectZomboid}"; MOD=ThingsintheDarkAddon
cmp -s "$MOD/mod.info" "$MOD/42/mod.info" || { echo "!! the two mod.info differ"; exit 1; }
for f in $(find "$MOD" -path "*Translate*" -name "*.json"); do node -e "JSON.parse(require('fs').readFileSync(process.argv[1],'utf8'))" "$f"; done
bash tools/build-java.sh
bash tools/build-look.sh
echo "== Lua"
( cd "$GAME" && "${JDK:-$HOME/tools/jdk25}/bin/java" -cp projectzomboid.jar "$ROOT/tools/Sim.java" "$ROOT/$MOD/42/media/lua" "$ROOT/tools/check.lua" )
if [ -n "${1:-}" ]; then
  git add -A
  git commit -q -m "$1" -m "Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>"
  git remote | grep -q . && git push -q || echo "   no remote: not pushed"
  git log --oneline -1
fi
if tasklist 2>/dev/null | grep -qi ProjectZomboid; then echo "!! the game is running: NOT copied to Zomboid mods. Quit to the desktop and run this again."; exit 0; fi
echo "== copy to Zomboid\\mods"
node tools/mirror.js "$MOD" "$USERPROFILE/Zomboid/mods/$MOD"
# Once the Workshop upload folder exists the game loads that copy first, so it has to match too.
WS="$USERPROFILE/Zomboid/Workshop/FMG Things in the Dark - Voice Add-on"
if [ -d "$WS" ]; then
  echo "== copy to the Workshop upload folder"
  node tools/mirror.js "$MOD" "$WS/Contents/mods/$MOD"
fi
