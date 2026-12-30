-- The Lua side against a pretend game (tools/ship.sh)
local n, bad = 0, 0
local function check(ok, what) n = n + 1 if not ok then bad = bad + 1 print("FAILED: " .. what) end end
local now, tick, client, calls, silences, dead, keeps, forgot = 0, nil, true, {}, 0, false, 0, {}
isServer = function() return false end isClient = function() return client end
getTimestampMs = function() return now end
Events = { OnTick = { Add = function(f) tick = f end } }          -- no menu any more: adding one fails here
local me = { isDead = function() return dead end } getSpecificPlayer = function() return me end
local list, husks, killed = {}, {}, {}
FMGThingsInTheDark = { playerKey = function() return "bob" end, cfg = function(k) return k == "MimicDelay" and 0.8 or nil end,
    MimicProbe = { readings = function() return list end, takenBodies = function() return husks end, huskKilled = killed } }
runFile("client/ThingsintheDarkAddonVoice.lua")
local function go(ms) for _ = 1, ms / 20 do now = now + 20 tick() end end
go(300) check(true, "Java part missing: no crash")
ThingsInTheDarkAddonEcho = function(x, y, z, d, r, t) calls[#calls + 1] = { x, y, z, d, r, t } return true end ThingsInTheDarkAddonSilence = function() silences = silences + 1 end
ThingsInTheDarkAddonKeep = function() keeps = keeps + 1 end ThingsInTheDarkAddonForget = function(why) forgot[#forgot + 1] = why end
go(1000) check(#calls == 0 and keeps == 0, "no Mimic: nothing")
list = { { "ann", { form = "copy", x = 1, y = 1, z = 0, rush = "-" } } } husks = { { of = "ann", x = 1, y = 1, z = 0 } } go(1000) check(#calls == 0 and keeps == 0, "somebody else's copy and body: nothing")
local mine = { form = "copy", x = 5, y = 6, z = 1, rush = "-" } list[2] = { "bob", mine } go(1000)
local c = calls[#calls] or {} check(#calls >= 8 and #calls <= 11 and c[1] == 5 and c[2] == 6 and c[3] == 1 and c[4] == 800 and c[5] == 10 and c[6] == false, "my copy: its place, 800 ms, 10 tiles; calls " .. #calls)
mine.form = "true" go(200) check(silences == 1, "its true form: silent") local was = #calls go(20000) check(#calls == was and silences == 1 and #forgot == 0, "and stays so; the recordings are kept")
mine.form = "copy" mine.rush = "dying" go(300) check(#calls == was, "dying: silent") mine.rush = "behind-the-door" go(300) check(#calls == was, "behind the door: silent")
mine.rush = "-" go(300) check(#calls > was, "back as a copy")
list = {} go(5000) check(#forgot == 0, "gone for 5 s: still kept") go(6000) check(#forgot == 1, "gone for 10 s: deleted, once") was = keeps go(5000) check(#forgot == 1 and keeps == was, "and nothing after")
-- it kills me, the body gets up later
list = { { "bob", mine } } go(500) mine.form = "true" go(500) dead = true list = {} go(60000) check(#forgot == 1, "dead: the recordings wait for the body") was = #calls
dead = false go(60000) check(#forgot == 1 and #calls == was, "a new character: they still wait")
husks = { { of = "bob" } } go(500) check(#calls == was, "my body is up, out of sight: silent")
husks = { { of = "bob", x = 8, y = 9, z = 0 } } go(500) c = calls[#calls] check(#calls > was and c[1] == 8 and c[6] == true, "my body near me: it speaks, as the taken body")
husks = {} killed.bob = now go(200) check(#forgot == 2 and forgot[2] == "your taken body is dead" and killed.bob == nil, "killed: deleted at once") was = keeps go(20000) check(#forgot == 2 and keeps == was, "once")
husks = { { of = "bob", x = 8, y = 9, z = 0 } } go(500) husks = {} go(60000) check(#forgot == 2, "only out of the game's reach: kept") go(30 * 60000) check(#forgot == 3, "for half an hour at most")
list = { { "bob", mine } } mine.form = "copy" go(300) me = nil go(300) check(true, "no player for a moment: no crash") me = { isDead = function() return dead end }
client = false was = #calls go(500) check(#calls == was, "single player: nothing")
print(n .. " checks, " .. bad .. " failed") if bad > 0 then error("failed") end
