# ThingsintheDark-Addon

Extras for FMG Things in the Dark that need Java, so that the main mod stays Lua only (owner, 2026-12-30). Follow the `pz-b42-modding` skill.

- Mod ID `ThingsintheDarkAddon`, Java package `titd.addon`, tested against 42.23.0. The main mod's repo is next door: `../FMG-Things-in-the-Dark`.
- `tools/ship.sh "message"`: builds the JAR, checks, commits, pushes if there is a remote, copies to Zomboid\mods. Without a message: no commit.
- `Echo.java` = delay, distance, order (no game needed, `java/test/EchoTest.java`). `Voice.java` = the game's voice code. The Lua file says where the copy stands
  (`P.readings()` of the main mod's `...MimicProbeClient.lua`; when that changes, change it here too).
- `HookTest` proves that ZombieBuddy really puts the hooks in: it can skip one without an error (it takes `byte[]` for `byte`).
- `Main.VERSION` changes only with the Java: a new JAR has to be approved again by every player.
- After a game update run `tools/ship.sh`: it says when the places in the game's code have changed.
- Never store or send recorded speech.

Next, once the owner likes the sound: other players hear it too (their games already receive the voice), a guard against loops with speakers and voice
activation, reach as a sandbox option.
