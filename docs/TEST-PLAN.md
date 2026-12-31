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

- Result: 2026-12-30, v0.3.1, owner's hosted game: all pass (owner: everything works as intended). From the logs: the notice once, not again after the owner died; 11 recordings of 0.7 to 23 s, 10 played by the copy, always after the owner was silent; the change to the true form cut the tenth, 12 s long, off after 8 s; the Mimic really took the owner's body, 2 recordings went to the server and off the owner's PC, the body played them 4 times; killed: deleted on the server and on the PC in the same moment.

## Batch 3: With a second player

VD1 to VD3: in docs/TEST-PLAN.md of FMG-Things-in-the-Dark ("Dedicated 3"), where the Workbench shows them. New tests of this add-on go there too.
