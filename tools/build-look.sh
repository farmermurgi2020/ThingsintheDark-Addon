#!/usr/bin/env bash
# Builds the add-on for Project Viewpoint (java/look) into its own small JAR and lets the installed Viewpoint check it. Needs Viewpoint subscribed. Run by ship.sh.
set -euo pipefail
cd "$(dirname "$0")/.."
JDK="${JDK:-$HOME/tools/jdk25}"; GAME="${PZ_DIR:-D:/SteamLibrary/steamapps/common/ProjectZomboid}"
VP="${VIEWPOINT:-$GAME/../../workshop/content/108600/3809306528/mods/Viewpoint/42/media/java/client/Viewpoint.jar}"
DIR=ThingsintheDarkAddon/42/media/viewpoint/addons/titd-mimic-look
B="$(mktemp -d)"; trap 'rm -rf "$B"' EXIT; W="$(cygpath -m "$B")"; mkdir -p "$B/src/titd/look" "$B/main" "$B/test"
node -e 'const fs=require("fs");fs.writeFileSync(process.argv[2],"package titd.look;\n\nfinal class Glsl {\n    static final String MIMIC = \"\"\"\n"+fs.readFileSync(process.argv[1],"utf8").replace(/\r\n/g,"\n").replace(/\\/g,"\\\\")+"\"\"\";\n}\n")' java/look/titd/look/mimic.glsl "$W/src/titd/look/Glsl.java"
"$JDK/bin/javac" --release 25 -encoding UTF-8 -proc:none -cp "$VP" -d "$W/main" java/look/titd/look/Look.java "$W/src/titd/look/Glsl.java"
was=$(md5sum "$DIR/look.jar" 2>/dev/null | cut -d' ' -f1 || true)
"$JDK/bin/jar" --create --file "$DIR/look.jar" --date=2026-01-01T00:00:00Z -C "$W/main" .
echo "== Viewpoint add-on"
"$JDK/bin/javac" --release 25 -encoding UTF-8 -proc:none -nowarn -cp "$VP;$GAME/projectzomboid.jar" -d "$W/test" java/look-test/viewpoint/addons/LookCheck.java java/look-test/viewpoint/addons/lua/LuaCheck.java
"$JDK/bin/java" -cp "$W/test;$VP;$GAME/projectzomboid.jar;$GAME/ZombieBuddy.jar" viewpoint.addons.LookCheck "$DIR" java/look/titd/look/mimic.glsl
[ "$was" = "$(md5sum "$DIR/look.jar" | cut -d' ' -f1)" ] && echo "   look.jar unchanged" || echo "   look.jar rebuilt: raise version= in its addon.properties if it was uploaded already"
