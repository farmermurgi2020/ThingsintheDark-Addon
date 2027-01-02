# ThingsintheDark-Addon

Extras for FMG Things in the Dark that need Java, so that the main mod stays Lua only (owner, 2026-12-30). Follow the `pz-b42-modding` skill.

- Mod ID `ThingsintheDarkAddon`, Java package `titd.addon`, tested against 42.23.0. The main mod's repo is next door: `../FMG-Things-in-the-Dark`.
- `tools/ship.sh "message"`: builds the JAR, checks, commits, pushes if there is a remote, copies to Zomboid\mods. Without a message: no commit.
- `Echo.java` = recording, silence, playing, deleting (no game needed, `java/test/EchoTest.java`). `Radio.java` = the walkie-talkie sound, computed, no sound file.
  `Post.java` = recordings as text for Lua commands, `Bodies.java` = voices of taken bodies near you, `Voice.java` = the game's voice code. Lua: client = who
  speaks from where, sending, deleting; server = asks for the recordings when a body is taken (wraps the main mod's `P.addHusk`), hands them out, says which
  plays when (`P.takenUp()`). Main mod v0.5.68 or later. The game's Lua has no `next`.
- `HookTest` proves that ZombieBuddy really puts the hooks in: it can skip one without an error (it takes `byte[]` for `byte`).
- `Main.VERSION` changes only with the Java: a new JAR has to be approved again by every player.
- After a game update run `tools/ship.sh`: it says when the places in the game's code have changed.
- **Privacy (owner, 2026-12-30, the most important rule)**: recordings only in memory, never on disk, in ModData or in a log. They leave the player's PC only when
  the Mimic takes their body, and are deleted everywhere as soon as that body is killed. Every new way to keep one needs a way to delete it, a check and a line in the README.
- **Viewpoint look (owner, 2027-01-02)**: `java/look` is a second, separate JAR, an add-on for Project Viewpoint (Workshop 3809306528) by its official add-on API 1.0:
  `mimic.glsl` runs at the end of its shader for bodies (point `gbuffer.end`, program `model`), `Look.java` hands it numbers, `ThingsintheDarkAddonLook.lua` fills them from the
  main mod (`P.shownBodies`, `P.liveLook`, v0.7.1 or later). What a point is, it knows from the colours of the skin `FMGTitDMimicProbeLive.png` (main mod, `tools/mimic_pool_skin.py`).
  Setting albedo.a to 0.25 makes a point shine. Package: `42/media/viewpoint/addons/titd-mimic-look`. `tools/build-look.sh` builds it and lets the installed Viewpoint check it
  (no marks = "normal" trust). Preview without the game: main mod, `PLAIN="180,1.3,2.6" LIVE=<mimic.glsl> tools/sim/shade.sh out.png`.
  Its `version=` goes up with every uploaded change: players switch each version on once. Never copy code or shaders of Viewpoint into the repo.
  Lua finds its calls at `Viewpoint.Addons["titd-mimic-look"].TitDMimicLook` (`L.api`). No `lua.globals`: Viewpoint refuses such a name whenever it cannot read the Lua of every other mod in time
  (owner's game, Project A-Life). In the log: "the Mimic's look in Viewpoint: switched on" at the start of a game, ": on, skin 2048" once it draws.
- Owner, 2026-12-30: the copy speaks once the player is silent (0.8 s below the level of speech, or key let go); the true form doesn't. The taken body only repeats
  earlier recordings, and all players near it hear the same.
- `Content/` = the owner's sounds: git-ignored, never in the repo.

Next, once the owner likes it: other players hear the living copy too, reach as a sandbox option.
