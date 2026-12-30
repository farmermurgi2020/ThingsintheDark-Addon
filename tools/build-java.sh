#!/usr/bin/env bash
# Compiles java/src into the mod's JAR. File dates are pinned: the same source gives the same JAR, so players approve it again only when the Java changed.
set -euo pipefail
cd "$(dirname "$0")/.."
JDK="${JDK:-$HOME/tools/jdk25}"; GAME="${PZ_DIR:-D:/SteamLibrary/steamapps/common/ProjectZomboid}"
OUT=ThingsintheDarkAddon/42/media/java/client/ThingsintheDarkAddon.jar
jv=$(grep -o 'VERSION = "[^"]*"' java/src/titd/addon/Main.java | cut -d'"' -f2); mv=$(grep -o '^modversion=[0-9.]*' ThingsintheDarkAddon/42/mod.info | cut -d= -f2)
[ "$(printf '%s\n%s\n' "$jv" "$mv" | sort -V | tail -1)" = "$mv" ] || { echo "!! Main.VERSION $jv is newer than modversion $mv"; exit 1; }
B="$(mktemp -d)"; trap 'rm -rf "$B"' EXIT; W="$(cygpath -m "$B")"; CP="$GAME/projectzomboid.jar;$GAME/ZombieBuddy.jar"
mkdir "$B/main" "$B/test"
"$JDK/bin/javac" --release 25 -encoding UTF-8 -nowarn -proc:none -cp "$CP" -d "$W/main" java/src/titd/addon/*.java
"$JDK/bin/javac" --release 25 -encoding UTF-8 -proc:none -cp "$W/main;$CP" -d "$W/test" java/test/*.java
echo "== Java"; "$JDK/bin/java" -cp "$W/test;$W/main;$CP" titd.addon.EchoTest
printf 'Premain-Class: HookTest\nCan-Retransform-Classes: true\nCan-Redefine-Classes: true\n' > "$B/m.txt"; "$JDK/bin/jar" --create --file "$W/agent.jar" --manifest "$W/m.txt" -C "$W/test" HookTest.class
"$JDK/bin/java" -javaagent:"$W/agent.jar" -cp "$W/agent.jar;$W/test;$W/main;$CP" HookTest > "$B/hooks.log" 2>&1 || { tail -30 "$B/hooks.log"; echo "!! ZombieBuddy can't attach the hooks"; exit 1; }
grep "^hooks:" "$B/hooks.log"
was=$(md5sum "$OUT" 2>/dev/null | cut -d' ' -f1 || true)
"$JDK/bin/jar" --create --file "$OUT" --date=2026-01-01T00:00:00Z -C "$W/main" .
[ "$was" = "$(md5sum "$OUT" | cut -d' ' -f1)" ] && echo "   JAR unchanged" || echo "   JAR rebuilt: to be approved once at the next start"
