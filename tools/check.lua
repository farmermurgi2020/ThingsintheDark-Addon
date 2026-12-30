-- The Lua side against a pretend game: tools/check.sh
local n, bad = 0, 0
local function check(ok, what) n = n + 1 if not ok then bad = bad + 1 print("FAILED: " .. what) end end
local now, tick, menu, client, calls, silences, dead = 0, nil, nil, true, {}, 0, false
isServer = function() return false end isClient = function() return client end isDebugEnabled = function() return true end
getTimestampMs = function() return now end
Events = { OnTick = { Add = function(f) tick = f end }, OnFillWorldObjectContextMenu = { Add = function(f) menu = f end } }
local me = { isDead = function() return dead end } getSpecificPlayer = function() return me end
local list = {}
FMGThingsInTheDark = { playerKey = function() return "bob" end, cfg = function(k) return k == "MimicDelay" and 0.8 or nil end, MimicProbe = { readings = function() return list end } }
runFile("client/ThingsintheDarkAddonVoice.lua")
local A = ThingsintheDarkAddon
local function go(ms) for _ = 1, ms / 20 do now = now + 20 tick() end end
go(300) check(true, "Java part missing: no crash")
ThingsInTheDarkAddonEcho = function(x, y, z, d, r) calls[#calls + 1] = { x, y, z, d, r } return true end ThingsInTheDarkAddonSilence = function() silences = silences + 1 end
go(1000) check(#calls == 0, "no Mimic: nothing")
list = { { "ann", { form = "copy", x = 1, y = 1, z = 0, rush = "-" } } } go(1000) check(#calls == 0, "somebody else's copy: nothing")
list[2] = { "bob", { form = "copy", x = 5, y = 6, z = 1, rush = "-" } } go(1000)
local c = calls[#calls] or {} check(#calls >= 8 and #calls <= 11 and c[1] == 5 and c[2] == 6 and c[3] == 1 and c[4] == 800 and c[5] == 10, "my copy: its place, 800 ms, 10 tiles; calls " .. #calls)
list[2][2].form = "true" go(200) check(silences == 1, "its true form: silent") local was = #calls go(500) check(#calls == was and silences == 1, "and stays so")
list[2][2].form = "copy" list[2][2].rush = "dying" go(300) check(#calls == was, "dying: silent") list[2][2].rush = "behind-the-door" go(300) check(#calls == was, "behind the door: silent")
list[2][2].rush = "-" go(300) check(#calls > was, "back as a copy") dead = true go(200) check(silences == 2, "I am dead: silent") dead = false
list = {} go(300) A.testAt(3.5, 4.5, 0) go(300) check(calls[#calls][1] == 3.5, "the test tile") A.testAt(nil) was = #calls go(300) check(#calls == was, "test over")
client = false list = { { "bob", { form = "copy", x = 5, y = 6, z = 1, rush = "-" } } } go(500) check(#calls == was, "single player: nothing")
print(n .. " checks, " .. bad .. " failed") if bad > 0 then error("failed") end
