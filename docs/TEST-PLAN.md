# Test plan

## Batch 1: The echo (v0.1.0)

Where: hosted

Quit to the desktop first. ThingsintheDark-Addon on for the server and in the main menu's mod list, ZombieBuddy and FMG Things in the Dark too. Answer ZombieBuddy's question with Yes. Debug mode, voice chat on. Headset.

| ID | Steps | Expected |
|---|---|---|
| VE1 | Right-click a tile about 4 tiles away > "Voice echo test: from this tile". Hold the voice key and say a sentence | Your own voice comes back from that tile about half a second later, whole and clear |
| VE2 | Walk round the tile and away from it while you talk, then "Voice echo test: stop" and talk | It comes from the right side, gets quieter, and is gone past 10 tiles. After stop: nothing |
| VE3 | Mimic test menu: a copy near you. Talk without and with the voice key | Without: nothing. With: the copy says it after you, from where it stands |
| VE4 | Talk while the copy changes into its true form | The echo stops at once |
