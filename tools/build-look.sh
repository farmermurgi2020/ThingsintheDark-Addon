#!/usr/bin/env bash
# Builds the add-on for Project Viewpoint (java/look) into its own small JAR and lets the installed Viewpoint check it. Needs Viewpoint subscribed. Run by ship.sh.
set -euo pipefail
cd "$(dirname "$0")/.."
JDK="${JDK:-$HOME/tools/jdk25}"; GAME="${PZ_DIR:-D:/SteamLibrary/steamapps/common/ProjectZomboid}"
VP="${VIEWPOINT:-$GAME/../../workshop/content/108600/3809306528/mods/Viewpoint/42/media/java/client/Viewpoint.jar}"
DIR=ThingsintheDarkAddon/42/media/viewpoint/addons/titd-mimic-look
B="$(mktemp -d)"; trap 'rm -rf "$B"' EXIT; W="$(cygpath -m "$B")"; mkdir -p "$B/src/titd/look" "$B/main" "$B/test"
node tools/make-glsl.js "$W/src/titd/look/Glsl.java" "$W"
"$JDK/bin/javac" --release 25 -encoding UTF-8 -proc:none -cp "$VP;$GAME/projectzomboid.jar" -d "$W/main" java/look/titd/look/Look.java java/look/titd/look/Fire.java "$W/src/titd/look/Glsl.java"
was=$(md5sum "$DIR/look.jar" 2>/dev/null | cut -d' ' -f1 || true)
"$JDK/bin/jar" --create --file "$DIR/look.jar" --date=2026-01-01T00:00:00Z -C "$W/main" .
echo "== Viewpoint add-on"
"$JDK/bin/javac" --release 25 -encoding UTF-8 -proc:none -nowarn -cp "$VP;$GAME/projectzomboid.jar" -d "$W/test" java/look-test/viewpoint/addons/LookCheck.java java/look-test/viewpoint/addons/lua/LuaCheck.java java/look-test/viewpoint/render/DrawCheck.java java/look-test/viewpoint/platform/LinkCheck.java
"$JDK/bin/java" -cp "$W/test;$VP;$GAME/projectzomboid.jar;$GAME/ZombieBuddy.jar" viewpoint.addons.LookCheck "$DIR" "$W"
ROOT="$(pwd -W 2>/dev/null || pwd)"
draw() { ( cd "$GAME" && "$JDK/bin/java" --enable-native-access=ALL-UNNAMED --sun-misc-unsafe-memory-access=allow -cp "$W/test;$ROOT/$DIR/look.jar;$VP;$GAME/projectzomboid.jar" "$@" ); }
draw viewpoint.render.DrawCheck "$W" "$ROOT/$DIR/addon.properties" > "$B/draw.txt" 2>&1 & P1=$!
draw viewpoint.platform.LinkCheck default vivid > "$B/link.txt" 2>&1 & P2=$!
OK=0; wait $P1 || OK=1; wait $P2 || OK=1; cat "$B/draw.txt" "$B/link.txt"; [ $OK = 0 ] || exit 1
[ "$was" = "$(md5sum "$DIR/look.jar" | cut -d' ' -f1)" ] && echo "   look.jar unchanged" || echo "   look.jar rebuilt: raise version= in its addon.properties if it was uploaded already"
