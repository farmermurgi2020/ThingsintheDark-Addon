# ThingsintheDark-Addon

Optional add-on for **FMG Things in the Dark** (Project Zomboid Build 42). Prototype.

Near you (10 tiles), the Mimic's copy, and later your taken body, repeats what you say in voice chat: in your own voice, like over a walkie-talkie, once you have finished talking.

- Needs FMG Things in the Dark and [ZombieBuddy](https://steamcommunity.com/sharedfiles/filedetails/?id=3619862853); each player approves the Java file once.
- Multiplayer only, hosted games included. Only what you send to the game's voice chat is repeated.
- For now only you hear it.

## Your voice and your privacy
- Only what you already send to the game's voice chat is recorded, and only while your Mimic's copy or your taken body is near you.
- Recordings are held in memory on your own PC. This add-on never writes them to disk and never sends them to anybody.
- At most the last five things the copy repeated are kept (a minute in all), for the taken body to say. One recording is 45 seconds at most.
- They are overwritten and deleted at once when the taken body is killed or you leave the server; 10 seconds after your Mimic is gone without having killed you; after half an hour if your body never gets up.
- The code: [Echo.java](java/src/titd/addon/Echo.java). Its checks: [EchoTest.java](java/test/EchoTest.java).
