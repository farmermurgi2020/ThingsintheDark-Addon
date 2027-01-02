-- The Lua side against a pretend game (tools/ship.sh): first one player's game, then the server with three players' games.
local n, bad = 0, 0
local function check(ok, what) n = n + 1 if not ok then bad = bad + 1 print("FAILED: " .. what) end end
local now, tick, serverCmd, client, calls, silences, dead, keeps, forgot = 0, nil, nil, true, {}, 0, false, 0, {}
isServer = function() return false end isClient = function() return client end
getTimestampMs = function() return now end
Events = { OnTick = { Add = function(f) tick = f end }, OnServerCommand = { Add = function(f) serverCmd = f end } }          -- no menu any more: adding one fails here
local me = { isDead = function() return dead end } getSpecificPlayer = function() return me end
local list, husks, sent = {}, {}, {}
sendClientCommand = function(p, m, c, a) sent[#sent + 1] = { c, a } end
FMGThingsInTheDark = { playerKey = function(p) return p.name or "bob" end, cfg = function(k) return k == "MimicDelay" and 0.8 or nil end,
    MimicProbe = { readings = function() return list end, takenBodies = function() return husks end } }
runFile("client/ThingsintheDarkAddonVoice.lua")
local M = "ThingsintheDarkAddon"
local function go(ms) for _ = 1, ms / 20 do now = now + 20 tick() end end
serverCmd(M, "load", { id = "x", key = 1, i = 1, data = "00" }) serverCmd(M, "say", { id = "x", clip = 1 }) serverCmd(M, "send", { id = "q" }) go(300)
check(#sent == 1 and sent[1][1] == "none", "Java part missing: no crash, and the server hears there is nothing")
ThingsInTheDarkAddonEcho = function(x, y, z, d, r) calls[#calls + 1] = { x, y, z, d, r } return true end ThingsInTheDarkAddonSilence = function() silences = silences + 1 end
ThingsInTheDarkAddonKeep = function() keeps = keeps + 1 end ThingsInTheDarkAddonForget = function(why) forgot[#forgot + 1] = why end
local have, loaded, dropped, said, placed = 0, {}, {}, {}, {}
ThingsInTheDarkAddonPack = function() return have end ThingsInTheDarkAddonPiece = function(i) return "001piece" .. math.floor(i) end ThingsInTheDarkAddonClips = function() return 2 end ThingsInTheDarkAddonSeconds = function(c) return c * 2 end
ThingsInTheDarkAddonLoad = function(id, d) loaded[#loaded + 1] = id .. d return true end ThingsInTheDarkAddonDrop = function(id) dropped[#dropped + 1] = id return 2 end
ThingsInTheDarkAddonSay = function(id, c) said[#said + 1] = id .. c return true end ThingsInTheDarkAddonBody = function(id, x) placed[#placed + 1] = id .. x end
go(1000) check(#calls == 0 and keeps == 0, "no Mimic: nothing")
list = { { "ann", { form = "copy", x = 1, y = 1, z = 0, rush = "-" } } } go(1000) check(#calls == 0 and keeps == 0, "somebody else's copy: nothing")
local mine = { form = "copy", x = 5, y = 6, z = 1, rush = "-" } list[2] = { "bob", mine } go(1000)
local c = calls[#calls] or {} check(#calls >= 8 and #calls <= 11 and c[1] == 5 and c[2] == 6 and c[3] == 1 and c[4] == 800 and c[5] == 10, "my copy: its place, 800 ms, 10 tiles; calls " .. #calls)
mine.form = "true" go(200) check(silences == 1, "its true form: silent") local was = #calls go(20000) check(#calls == was and silences == 1 and #forgot == 0, "and stays so; the recordings are kept")
mine.form = "copy" mine.rush = "dying" go(300) check(#calls == was, "dying: silent") mine.rush = "behind-the-door" go(300) check(#calls == was, "behind the door: silent")
mine.rush = "-" go(300) check(#calls > was, "back as a copy") check(#sent == 1, "nothing was sent all this time")
list = {} go(5000) check(#forgot == 0, "gone for 5 s: still kept") go(6000) check(#forgot == 1, "gone for 10 s: deleted, once") was = keeps go(5000) check(#forgot == 1 and keeps == was, "and nothing after")
-- it takes my body
list = { { "bob", mine } } go(500) have, sent, dead = 3, {}, true list = {}
serverCmd(M, "send", { id = "b1" }) check(#sent == 2 and sent[1][1] == "start" and sent[1][2].n == 3 and sent[1][2].seconds[2] == 4 and sent[2][2].i == 1, "it asks: the first piece goes")
go(3500) check(#sent == 3 and sent[3][2].i == 1, "no answer for 3 s: again") serverCmd(M, "got", { id = "b1", i = 1 }) serverCmd(M, "got", { id = "b1", i = 1 }) check(#sent == 4 and sent[4][2].i == 2, "the next one, once")
go(2000) serverCmd(M, "got", { id = "b1", i = 2 }) check(#forgot == 1, "not yet deleted") serverCmd(M, "got", { id = "b1", i = 3 }) check(#sent == 5 and #forgot == 2, "all there: deleted here") go(20000) check(#sent == 5 and #forgot == 2, "and quiet")
serverCmd(M, "send", { id = "b2" }) go(60000) check(#forgot == 3 and #sent <= 17, "a server that never answers: given up, deleted") dead = false
-- somebody's taken body
serverCmd(M, "load", { id = "a1", key = 7, i = 1, data = "p1" }) serverCmd(M, "load", { id = "a1", key = 7, i = 2, data = "p2" }) check(#loaded == 2 and #dropped == 1, "its recordings arrive")
husks = { { key = 6, of = "cat", x = 1, y = 1, z = 0 }, { key = 7, of = "ann", x = 8, y = 9, z = 0 } } serverCmd(M, "say", { id = "a1", key = 7, clip = 2 }) check(said[1] == "a12" and placed[#placed] == "a18", "it speaks from where it stands")
serverCmd(M, "say", { id = "zz", key = 6, clip = 1 }) check(#said == 1, "a voice I don't have: nothing") serverCmd(M, "drop", { id = "a1", why = "dead" }) was = #placed go(500) check(#dropped == 2 and #placed == was, "killed: deleted here")
me = nil go(300) check(true, "no player for a moment: no crash") me = { isDead = function() return dead end }
client = false list = { { "bob", mine } } was = #calls go(500) check(#calls == was, "single player: nothing")

-- the Mimic's look in Viewpoint
do
    local was, draw, start, cams, bodies, view, list3 = Events, nil, nil, {}, {}, true, {}
    Events = { OnPreUIDraw = { Add = function(f) draw = f end }, OnGameStart = { Add = function(f) start = f end } }
    local T = FMGThingsInTheDark T.now = function() return now end
    T.View3D = { on = function() return view end, now = function() return { x = 10, y = 20, z = 0.5, fx = 1, fy = 0, fz = 0, rx = 0, ry = 1, ux = 0, uy = 0, uz = 1, h = 1000, far = 500 } end, rise = function() return 0 end }
    runFile("client/ThingsintheDarkAddonLook.lua") start() draw()
    check(T.MimicProbe.liveLook() == false, "no Viewpoint: the Mimic keeps its usual skin")
    T.MimicProbe.shownBodies = function() return list3 end draw() check(#cams == 0, "and nothing is asked of it")
    local on = false Viewpoint = { Addons = {} } draw() check(T.MimicProbe.liveLook() == false, "Viewpoint without our add-on: the same")
    Viewpoint.Addons["titd-mimic-look"] = { TitDMimicLook = { on = function() return on end, camera = function(...) cams[#cams + 1] = { ... } end, body = function(...) bodies[#bodies + 1] = { ... } end } }
    draw() check(T.MimicProbe.liveLook() == false and #cams == 0, "the add-on there, but switched off: the same")
    on = true draw() check(T.MimicProbe.liveLook() == true and #cams == 0, "on, no Mimic: the living skin is ready, nothing to say")
    list3 = { { x = 14, y = 21, h = 0, pool = 1, hx = 14.1, hy = 21, hh = 0.7 } } draw()
    local b = bodies[1] check(#cams == 1 and cams[1][9] == 1 and #bodies == 1 and b[1] == 1 and b[2] == 4 and b[3] == 1 and math.abs(b[4] + 1.2247) < 0.001 and b[5] == 1 and math.abs(b[8] - 0.49) < 0.001, "a Mimic: seen from the camera, in tiles")
    list3[1].fire = false bodies = {} draw() check(bodies[1][5] == 3, "the blaze switched off in the sandbox: told with the pool")
    list3 = {} bodies = {} draw() check(#bodies == 1 and bodies[1][5] == -1, "gone: taken back once") draw() check(#bodies == 1, "and quiet again")
    view = false list3 = { { x = 1, y = 1, h = 0, pool = 1, hx = 1, hy = 1, hh = 1 } } draw() check(#bodies == 1, "in the game's own view: nothing")
    Events, Viewpoint = was, nil
end

-- the notice on joining
do
    local look, boxes, lines, off, echo = nil, {}, {}, 0, ThingsInTheDarkAddonEcho
    Events = { OnTick = { Add = function(f) look = f end, Remove = function(f) if f == look then off = off + 1 look = function() end end end } }
    getText = function(k) return "text of " .. k end getCore = function() return { getScreenWidth = function() return 1920 end, getScreenHeight = function() return 1080 end } end
    ISModalRichText = { new = function(self, x, y, w, h, text) return { initialise = function() end, addToUIManager = function() boxes[#boxes + 1] = text end } end }
    client, ThingsInTheDarkAddonEcho = true, nil
    runFile("client/ThingsintheDarkAddonNotice.lua")
    local function wait(ms) for _ = 1, ms / 100 do now = now + 100 look() end end
    wait(20000) check(#boxes == 0, "no Java part, nothing recorded: no notice") ThingsInTheDarkAddonEcho = echo wait(3000) check(#boxes == 0, "not in the first seconds")
    wait(3000) check(#boxes == 1 and string.find(boxes[1], "NoticeTitle") and off == 0, "a window, while the chat isn't there yet")
    ISChat = { instance = { tabs = { { tabID = 0 } } }, addLineInChat = function(m, tab) if m:getAuthor() == nil then lines[#lines + 1] = m:getTextWithPrefix() .. tab end end } wait(5000)
    check(#lines == 1 and string.find(lines[1], "TitDAddon_Notice") and #boxes == 1, "a line in General") wait(600000) check(#lines == 1 and #boxes == 1 and off == 1, "once")
    client = false
end

-- === the server ===
isServer = function() return true end
local cmd, zombieDead, mail, rolls = nil, nil, {}, 0
Events = { OnTick = { Add = function(f) tick = f end }, OnClientCommand = { Add = function(f) cmd = f end }, OnZombieDead = { Add = function(f) zombieDead = f end } }
local function person(name, x) return { name = name, x = x, getX = function(s) return s.x end, getY = function() return 0 end, getZ = function() return 0 end, isDead = function(s) return s.dead == true end } end
local bob, ann, cat = person("bob", 0), person("ann", 200), person("cat", 200) local players = { bob, ann, cat }
sendServerCommand = function(a, b, c1, d) if type(a) == "string" then for _, p in ipairs(players) do mail[#mail + 1] = { p.name, b, c1 } end else mail[#mail + 1] = { a.name, c1, d } end end
local function got(who, what) local l = {} for _, m in ipairs(mail) do if m[1] == who and m[2] == what then l[#l + 1] = m[3] end end return l end
ZombRand = function(k) rolls = rolls + 1 return rolls % k end
local T, saved, standing = FMGThingsInTheDark, { husks = {} }, {}
T.players = function() return players end T.dist = function(a, b, c1, d) return math.sqrt((a - c1) ^ 2 + (b - d) ^ 2) end
T.MimicProbe = { savedProbe = function() return saved end, takenUp = function() return standing end, addHusk = function(who) saved.husks[#saved.husks + 1] = {} end }
runFile("server/ThingsintheDarkAddonServer.lua") local V = ThingsintheDarkAddonServer go(100)
local function corpse() local d = {} return { x = 100, data = d, getModData = function() return d end, getX = function(s) return s.x end, getY = function() return 0 end, getZ = function() return 0 end } end
local function take(p) local z = corpse() T.MimicProbe.addHusk(z, nil, p.name) return z, z.data.titdVoice end
local function upload(p, id, k) cmd(M, "start", p, { id = id, n = k, seconds = { 2, 3 } }) for i = 1, k do cmd(M, "piece", p, { id = id, i = i, data = "001x" .. i }) end end
local z, id = take(bob) check(id ~= nil and #got("bob", "send") == 1 and #got("ann", "send") == 0 and saved.husks[1].voice == id, "bob's body is taken: only bob is asked")
upload(ann, id, 4) go(500) check(#got("ann", "got") == 0, "ann can't send a voice for bob's body") upload(bob, id, 4) check(#got("bob", "got") == 4, "bob's recordings arrive, each piece confirmed")
cmd(M, "piece", bob, { id = id, i = 5, data = "001x" }) cmd(M, "piece", bob, { id = id, i = 1, data = string.rep("x", 5000) }) cmd(M, "piece", bob, { id = id, data = 7 }) cmd(M, "piece", bob, {}) check(#got("bob", "got") == 4, "nonsense is thrown away")
go(3600000) check(V.held() == 1 and #got("ann", "load") == 0, "the body lies there for an hour: kept, given to nobody")
saved.husks = {} standing[3] = { zed = z } ann.x = 125 go(2000) local l = got("ann", "load") check(#l == 4 and l[1].data == "001x1" and l[4].i == 4 and l[1].key == 3 and #got("cat", "load") == 0, "it gets up, ann is 25 tiles away: she gets them, cat doesn't") go(20000) check(#got("ann", "say") == 0, "too far to hear: it says nothing")
ann.x = 105 cat.x = 108 go(60000) local a, b = got("ann", "say"), got("cat", "say") check(#a >= 3 and #a <= 7 and #a == #b, "near: it speaks now and then, to both: " .. #a .. ", " .. #b) local same, both = true, {} for i = 1, #a do same = same and a[i].clip == b[i].clip both[a[i].clip] = true end check(same and both[1] and both[2], "both hear the same one, and all of them come up")
check(#got("bob", "load") == 0, "bob is far away: nothing") bob.x = 100 go(3000) check(#got("bob", "load") == 4, "bob comes back to his own body: he hears it too")
local again = person("ann", 104) players[2] = again go(3000) check(#got("ann", "load") == 8, "ann left and came back: she gets them again")
standing[3] = nil go(2000) check(#got("ann", "drop") == 1 and V.held() == 1, "nobody near, the game puts it away: deleted in the players' games, kept here") standing[4] = { zed = z } go(3000) check(#got("ann", "load") == 12, "it is back: handed out again")
mail = {} zombieDead(z) check(V.held() == 0 and #got("ann", "drop") == 1 and #got("cat", "drop") == 1 and #got("bob", "drop") == 1 and z.data.titdVoice == nil, "killed: deleted on the server and in everybody's game") mail = {} go(60000) check(#mail == 0, "and silent for good") zombieDead(corpse()) check(#mail == 0, "an ordinary zombie dies: nothing")
standing = {} z, id = take(bob) cmd(M, "none", bob, { id = id }) check(V.held() == 0, "nothing recorded: nothing kept")
z, id = take(bob) cmd(M, "start", bob, { id = id, n = 3, seconds = { 2 } }) go(62000) check(V.held() == 0, "bob leaves in the middle of sending: deleted")
saved.husks = {} z, id = take(bob) upload(bob, id, 2) go(30000) check(V.held() == 1, "it waits") saved.husks = {} go(62000) check(V.held() == 0, "somebody took the body away before it got up: deleted")
z, id = take(bob) cmd(M, "start", bob, { id = id, n = 5000, seconds = { 2 } }) cmd(M, "piece", bob, { id = id, i = 1, data = "001x" }) check(V.held() == 1 and #got("bob", "got") <= 5, "too much at once is refused")
for _ = 1, 25 do take(cat) end check(V.held() == 20, "twenty voices at most: " .. V.held())
print(n .. " checks, " .. bad .. " failed") if bad > 0 then error("failed") end
