-- ThingsintheDark-Addon, server side: hands the last recordings of a player the Mimic took to the players near that body, and says which one it plays when,
-- so that all of them hear the same. Lua only: the server needs no Java.
-- PRIVACY (owner, 2026-12-30): recordings are only in this file's memory: never in ModData, never on disk, never in a log. Deleted here and in every
-- player's game as soon as the body is killed; a restart of the server deletes them too.
if not isServer() then return end

local V = {
    MODULE = "ThingsintheDarkAddon",
    REACH = 10, NEAR = 30,                  -- tiles: heard from here; recordings are handed out from here
    WAIT_MIN = 8000, WAIT_MORE = 12000,     -- ms of silence between two
    PIECES = 200, LENGTH = 3100, CLIPS = 5, SECONDS = 46,           -- the most a player's game may send
    LATE = 60000,                           -- ms: a sending that stands still, or a body that vanished, is given up
    BODIES = 20,                            -- this many voices at once, the oldest goes first
}
ThingsintheDarkAddonServer = V
local voices = {}                           -- id -> { of, at, n, seconds, pieces, ready, lay, stood, key, has = { player -> pieces sent }, next }
local count, lastMs, hooked = 0, 0, false

local function log(text) print("[ThingsintheDarkAddon] " .. text) end
local function tell(player, command, args) sendServerCommand(player, V.MODULE, command, args) end
local function mod() local T = FMGThingsInTheDark return T, T and T.MimicProbe end

function V.held() local n = 0 for _ in pairs(voices) do n = n + 1 end return n end

local function drop(id, why)
    if voices[id] == nil then return end
    log(string.format("deleted the recordings of %s: %s", voices[id].of, why))
    voices[id] = nil
    sendServerCommand(V.MODULE, "drop", { id = id, why = why })          -- to everybody
end

local function playerOf(key)
    local T = mod()
    for _, p in ipairs(T.players()) do if T.playerKey(p) == key then return p end end
    return nil
end

-- The Mimic takes a body (P.addHusk of the main mod, just before the player dies): ask that player's game for its recordings.
local function hook()
    local _, P = mod()
    if hooked or P == nil or P.addHusk == nil or P.takenUp == nil then return end            -- takenUp: main mod v0.5.68
    hooked = true
    local before = P.addHusk
    P.addHusk = function(who, weapon, whose)
        before(who, weapon, whose)
        local player = whose and playerOf(whose)
        if player == nil then return end
        count = count + 1
        local now = getTimestampMs()
        local id = string.format("%s:%.0f:%d", whose, now, count)
        who:getModData().titdVoice = id                 -- only the name goes with the body, never a sound
        voices[id] = { of = whose, at = now, has = {} }
        local list = P.savedProbe().husks
        if list and #list > 0 then list[#list].voice = id end
        if V.held() > V.BODIES then
            local oldest = nil
            for k, v in pairs(voices) do if oldest == nil or v.at < voices[oldest].at then oldest = k end end
            drop(oldest, "too many bodies")
        end
        tell(player, "send", { id = id })
    end
end

local function number(x, low, high) return type(x) == "number" and x >= low and x <= high end

local command = {}
function command.none(v, player, args) drop(args.id, "nothing was recorded") end
function command.start(v, player, args)
    if v.n ~= nil or not number(args.n, 1, V.PIECES) or type(args.seconds) ~= "table" then return end
    local seconds = {}
    for i = 1, V.CLIPS do
        local s = args.seconds[i]
        if s == nil then break end
        if not number(s, 0, V.SECONDS) then return end
        seconds[i] = s
    end
    if #seconds == 0 then return end
    v.n, v.seconds, v.pieces, v.at = math.floor(args.n), seconds, {}, getTimestampMs()
end
function command.piece(v, player, args)
    if v.n == nil or type(args.data) ~= "string" or #args.data > V.LENGTH or #args.data < 4 then return end
    if args.i == #v.pieces + 1 and args.i <= v.n then
        v.pieces[args.i] = args.data
        v.at = getTimestampMs()
        if #v.pieces == v.n then v.ready = true log(string.format("%d recordings of %s are here, for the taken body", #v.seconds, v.of)) end
    end
    if number(args.i, 1, #v.pieces) then tell(player, "got", { id = args.id, i = args.i }) end
end
Events.OnClientCommand.Add(function(module, what, player, args)
    if module ~= V.MODULE or command[what] == nil or player == nil or type(args) ~= "table" then return end
    local v = args.id and voices[args.id]
    if v and v.of == (mod()).playerKey(player) then command[what](v, player, args) end          -- only for one's own body
end)

local function waits(P, id)
    for _, rec in ipairs(P.savedProbe().husks or {}) do if rec.voice == id then return true end end
    return false
end

function V.look()
    hook()
    if V.held() == 0 then return end
    local now = getTimestampMs()
    if now - lastMs < 100 then return end
    lastMs = now
    local T, P = mod()
    local up = {}
    for key, h in pairs(P.takenUp()) do
        local id = h.zed:getModData().titdVoice
        if id and voices[id] then up[id] = { key = key, zed = h.zed } end
    end
    local gone = {}
    for id, v in pairs(voices) do
        local b = up[id]
        if not v.ready then
            if now - v.at > V.LATE then gone[id] = "the sending stopped" end
        elseif b == nil then
            -- lying there still, or on its feet with nobody near: kept. Neither: somebody took the body away before it got up.
            if v.key ~= nil then v.key, v.has = nil, {} sendServerCommand(V.MODULE, "drop", { id = id, why = "it is far away" }) end
            if v.stood or waits(P, id) then v.seen = now elseif now - (v.seen or v.at) > V.LATE then gone[id] = "the body is gone" end
        else
            v.stood, v.key = true, b.key
            local x, y, z, heard = b.zed:getX(), b.zed:getY(), math.floor(b.zed:getZ()), false
            for _, p in ipairs(T.players()) do
                local d = T.dist(p:getX(), p:getY(), x, y)
                if d <= V.NEAR and (v.has[p] or 0) < v.n then                 -- one piece at a time, or it would hold up the game's own traffic
                    local i = (v.has[p] or 0) + 1
                    v.has[p] = i
                    tell(p, "load", { id = id, key = b.key, i = i, data = v.pieces[i] })
                elseif d <= V.REACH and v.has[p] == v.n and not p:isDead() and math.abs(math.floor(p:getZ()) - z) <= 1 then heard = true end
            end
            if heard then
                v.next = v.next or now + 1500
                if now >= v.next then
                    local clip = #v.seconds > 1 and ZombRand(#v.seconds) + 1 or 1
                    if clip == v.last then clip = clip % #v.seconds + 1 end
                    v.last, v.next = clip, now + v.seconds[clip] * 1000 + V.WAIT_MIN + ZombRand(V.WAIT_MORE)
                    for p, n in pairs(v.has) do if n == v.n then tell(p, "say", { id = id, key = b.key, clip = clip }) end end
                end
            end
        end
    end
    for id, why in pairs(gone) do drop(id, why) end
end
Events.OnTick.Add(V.look)

Events.OnZombieDead.Add(function(zed)
    local id = zed:getModData().titdVoice
    if id == nil then return end
    zed:getModData().titdVoice = nil
    drop(id, "the taken body is dead")
end)
