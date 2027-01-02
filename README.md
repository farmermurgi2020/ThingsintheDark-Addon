# ThingsintheDark-Addon

Optional add-on for **FMG Things in the Dark** (Project Zomboid Build 42). Prototype.

- Near you (10 tiles), the Mimic's copy repeats what you say in voice chat: in your own voice, like over a walkie-talkie, once you have finished talking. Only you hear that.
- If the Mimic kills you and your body gets up again, that body says your last recordings now and then. **Every player near it hears them**, all the same one at the same time, until somebody kills it.

- With [Project Viewpoint](https://steamcommunity.com/sharedfiles/filedetails/?id=3809306528) (single player too): the Mimic's own eyes and teeth shine in first and third person, and its black fire burns in layers over a dark, moving pool. Switch "The Mimic's look" on once in Viewpoint's add-on window. Without it, the Mimic looks as the main mod makes it.

- Needs FMG Things in the Dark and [ZombieBuddy](https://steamcommunity.com/sharedfiles/filedetails/?id=3619862853); each player approves the Java file once.
- The voices: multiplayer only, hosted games included. Only what you send to the game's voice chat is repeated.
- The server needs the add-on too, but no Java.

## Your voice and your privacy
- Only what you already send to the game's voice chat is recorded, and only while your Mimic's copy or your taken body is near you.
- Recordings are only ever held in memory. This add-on never writes them to disk, on any PC, and the server's logs hold only the name of a command, never a sound.
- They stay on your own PC as long as you live. **Only when the Mimic takes your body** are the last five (a minute in all, 45 seconds each at most) sent to the server, which hands them to players within 30 tiles of that body. After that your own PC deletes them.
- They are deleted on the server and in every player's game as soon as the taken body is killed. Also: when somebody removes the body before it gets up, when the server restarts, and in your game when you leave the server.
- If the Mimic goes without taking you, your recordings are deleted 10 seconds later and never leave your PC.
- Everybody whose voice can be recorded is told so each time they join, in the General chat and in a window on the screen.
- If you don't want this, don't use voice chat near your Mimic, or answer ZombieBuddy's question with No.
- The code: [Echo.java](java/src/titd/addon/Echo.java) (your game), [ThingsintheDarkAddonServer.lua](ThingsintheDarkAddon/42/media/lua/server/ThingsintheDarkAddonServer.lua) (the server), [Bodies.java](java/src/titd/addon/Bodies.java) (other players' games). The checks: [EchoTest.java](java/test/EchoTest.java), [check.lua](tools/check.lua).
