# Test plan

## Batch 1: The echo (v0.1.0)

- Result: 2026-12-30, v0.1.0, owner's hosted game. VE1, VE2, VE3 pass. VE4 fails: the whole recording played on after the change. The log shows why: the debug option "from this tile" was still on and spoke instead of the copy. The option is gone in v0.2.0.

## Batch 2: Like a walkie-talkie, and the taken body's voice (v0.3.1)

Where: hosted. Needs FMG Things in the Dark v0.5.68. v0.2.0 was never tested.

Quit to the desktop first. FMG Things in the Dark, ThingsintheDark-Addon and ZombieBuddy on **in the main menu's mod list too**, then host. Answer ZombieBuddy's question with Yes (new Java). Debug mode, voice chat on.

| ID | Steps | Expected |
|---|---|---|
| VE10 | Join your server. Later die and make a new character | A few seconds after joining: a window "Your voice on this server" with OK, and the same text in the General chat. Once: not again after dying |
| VE5 | A copy within 10 tiles. Say a sentence of about 5 seconds, let the voice key go | Nothing while you talk. After you stop, the copy says all of it, like over a walkie-talkie |
| VE6 | Hold the voice key: say something, then stay silent with the key still down | It speaks after about a second of silence, or after the Mimic delay if that is longer |
| VE7 | Say something long, and let it change into its true form while it repeats it | It stops within a second |
| VE8 | God mode on. Copy near you: say two different sentences and let it repeat them. Test menu: "Taken body 14 tiles ahead, no weapon", remove the Mimic, walk to the body. Stay within 10 tiles for a minute, silent | It gets up and says your two sentences now and then, 8 to 20 seconds apart |
| VE9 | Kill the taken body | It is silent at once and stays so. Claude reads in both logs that the recordings were deleted |

## Batch 3: With a second player (v0.3.0)

Where: dedicated, with somebody else. Only after batch 2.

| ID | Steps | Expected |
|---|---|---|
| VD1 | Talk near your copy, then let the Mimic really kill you. The other player goes to your body | It gets up; they hear your earlier sentences from it |
| VD2 | Both stand near it | Both hear the same sentence at the same moment |
| VD3 | One of you kills it | Silent for both. Claude reads the deleting in the logs of both games and the server |
