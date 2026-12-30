# ThingsintheDark-Addon

Extras for FMG Things in the Dark that need Java, so that the main mod stays Lua only (owner, 2026-12-30). Follow the `pz-b42-modding` skill.

- Mod ID `ThingsintheDarkAddon`, Java package `titd.addon`, tested against 42.23.0. The main mod's repo is next door: `../FMG-Things-in-the-Dark`.
- `tools/ship.sh "message"`: builds the JAR, checks, commits, pushes if there is a remote, copies to Zomboid\mods. Without a message: no commit.
- `Echo.java` = recording, silence, playing, deleting (no game needed, `java/test/EchoTest.java`). `Radio.java` = the walkie-talkie sound, computed, no sound file.
  `Voice.java` = the game's voice code. The Lua file says who speaks and from where (`P.readings()`, `P.takenBodies()`, `P.huskKilled` of the main mod) and
  when the recordings go.
- `HookTest` proves that ZombieBuddy really puts the hooks in: it can skip one without an error (it takes `byte[]` for `byte`).
- `Main.VERSION` changes only with the Java: a new JAR has to be approved again by every player.
- After a game update run `tools/ship.sh`: it says when the places in the game's code have changed.
- **Privacy (owner, 2026-12-30, the most important rule)**: recordings only in memory, never on disk, never sent; overwritten and deleted as soon as the taken body
  is killed. Every new way to keep one needs a way to delete it and a check in EchoTest.
- Owner, 2026-12-30: the copy and the taken body speak, the true form doesn't; only after the player is silent (0.8 s below the level of speech, or key let go).
- `Content/` = the owner's sounds: git-ignored, never in the repo.

Next, once the owner likes it: other players hear it too (then their games hold the voice: the privacy rule has to cover those), reach as a sandbox option.
