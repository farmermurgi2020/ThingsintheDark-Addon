#!/usr/bin/env bash
# The Mimic as Viewpoint shows it with our add-on, without the game. Usage: tools/preview.sh <turn,height,distance> <out.png>   Rows: moments 0.3 s apart, in day, dusk and night light; columns: poses. Needs the main mod's repo next door.
set -euo pipefail
OUT="$(cygpath -m "$(realpath "$(dirname "$2")")")/$(basename "$2")"
cd "$(dirname "$0")/.."
ROOT="$(pwd -W 2>/dev/null || pwd)"; JDK="${JDK:-$HOME/tools/jdk25}"; GAME="${PZ_DIR:-D:/SteamLibrary/steamapps/common/ProjectZomboid}"
VP="${VIEWPOINT:-$GAME/../../workshop/content/108600/3809306528/mods/Viewpoint/42/media/java/client/Viewpoint.jar}"
B="$(mktemp -d)"; trap 'rm -rf "$B"' EXIT; W="$(cygpath -m "$B")"; mkdir -p "$B/c"
node tools/make-glsl.js "$W/Glsl.java" "$W"
"$JDK/bin/javac" --release 25 -encoding UTF-8 -proc:none -nowarn -cp "$VP;$GAME/projectzomboid.jar" -d "$W/c" java/look/titd/look/Look.java java/look/titd/look/Fire.java "$W/Glsl.java" java/look-test/viewpoint/render/DrawCheck.java 2>/dev/null
PLAIN="$1" LIVE="$W/mimic.glsl" DUMP="$W/scene.bin" bash ../FMG-Things-in-the-Dark/tools/sim/shade.sh "$W/body.png" > "$B/log" 2>&1 || { cat "$B/log"; exit 1; }
cd "$GAME" && SCENE="$W/scene.bin" OUT="$OUT" "$JDK/bin/java" --enable-native-access=ALL-UNNAMED --sun-misc-unsafe-memory-access=allow -cp "$W/c;$VP;$GAME/projectzomboid.jar" viewpoint.render.DrawCheck "$W" "$ROOT/ThingsintheDarkAddon/42/media/viewpoint/addons/titd-mimic-look/addon.properties"
