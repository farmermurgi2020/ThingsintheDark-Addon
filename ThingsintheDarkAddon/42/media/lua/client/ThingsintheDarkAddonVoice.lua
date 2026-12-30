-- ThingsintheDark-Addon, player side. Your Mimic's copy repeats what you say in voice chat once you are silent, like over a walkie-talkie; if the Mimic
-- takes your body, everybody near that body hears your last recordings from it. The recording and the sound are the Java side's work
-- (java/src/titd/addon); this says who speaks, from where, and when recordings are sent or deleted.
-- PRIVACY (owner, 2026-12-30): nothing leaves your game until the server says that the Mimic has taken your body, and everything of it is deleted
-- everywhere as soon as that body is killed. Multiplayer only.
if isServer() then return end

local A = {
    MODULE = "ThingsintheDarkAddon",
    REACH = 10, EVERY = 100,        -- tiles; ms between two looks
    GRACE = 10000,                  -- ms without your Mimic until your recordings go (its zombie may only be out of sight for a moment)
    AGAIN = 3000,                   -- ms until a piece the server didn't confirm is sent again
}
ThingsintheDarkAddon = A
local lastMs, told, on, till, had = 0, false, false, 0, false
local out = nil                     -- being sent: { id, n, i, at }
local voices = {}                   -- taken bodies whose recordings are here: id -> the body's key in the main mod

local function log(text) print("[ThingsintheDarkAddon] " .. text) end
local function probe() local T = FMGThingsInTheDark return T, T and T.MimicProbe end
local function send(command, args) sendClientCommand(getSpecificPlayer(0), A.MODULE, command, args) end

-- My own Mimic, in either form.
function A.mine(me)
    local T, P = probe()
    if P == nil or P.readings == nil then return nil end
    local key = T.playerKey(me)
    for _, one in ipairs(P.readings()) do if one[1] == key then return one[2] end end
    return nil
end

function A.delay()
    local T = probe()
    return (T and T.cfg and tonumber(T.cfg("MimicDelay")) or 0.5) * 1000
end

local function forget(why)
    had, till, out = false, 0, nil
    ThingsInTheDarkAddonForget(why)
end

local function post(now)
    out.at = now
    send("piece", { id = out.id, i = out.i, data = ThingsInTheDarkAddonPiece(out.i) })
end

local command = {}
-- The Mimic has my body: the server asks for what it will say.
function command.send(args)
    local n = ThingsInTheDarkAddonPack and ThingsInTheDarkAddonPack() or 0
    if n == 0 then send("none", { id = args.id }) return end
    local seconds = {}
    for c = 1, ThingsInTheDarkAddonClips() do seconds[c] = ThingsInTheDarkAddonSeconds(c) end
    log(string.format("the Mimic has your body: sending %d recordings to the server, %d pieces", #seconds, n))
    send("start", { id = args.id, n = n, seconds = seconds })
    out = { id = args.id, n = n, i = 1 }
    post(getTimestampMs())
end
function command.got(args)
    if out == nil or args.id ~= out.id or args.i ~= out.i then return end
    out.i = out.i + 1
    if out.i > out.n then forget("the server has them now, for your taken body") else post(getTimestampMs()) end
end
-- Somebody's taken body near me.
function command.load(args)
    if ThingsInTheDarkAddonLoad == nil then return end
    if args.i == 1 then ThingsInTheDarkAddonDrop(args.id) end
    voices[args.id] = args.key
    if not ThingsInTheDarkAddonLoad(args.id, args.data) then log("error: a piece of a recording can't be read") end
end
function command.say(args)
    if voices[args.id] == nil then return end
    voices[args.id] = args.key
    A.place()
    local ok = ThingsInTheDarkAddonSay(args.id, args.clip)
    log(string.format("a taken body near you %s recording %d", ok and "plays" or "can't play", args.clip))
end
function command.drop(args)
    if voices[args.id] == nil then return end
    voices[args.id] = nil
    log(string.format("deleted %d recordings of a taken body: %s", ThingsInTheDarkAddonDrop(args.id), tostring(args.why)))
end
Events.OnServerCommand.Add(function(module, what, args)
    if module == A.MODULE and command[what] then command[what](args or {}) end
end)

-- Tells the Java side where the bodies with a voice stand.
function A.place()
    local _, P = probe()
    if P == nil or P.takenBodies == nil then return end
    for _, b in ipairs(P.takenBodies()) do
        if b.x then
            for id, key in pairs(voices) do
                if key == b.key then ThingsInTheDarkAddonBody(id, b.x, b.y, b.z, A.REACH) end
            end
        end
    end
end

function A.look()
    if not isClient() then return end
    local now = getTimestampMs()
    if now - lastMs < A.EVERY then return end
    lastMs = now
    if ThingsInTheDarkAddonEcho == nil then
        if not told then told = true log("error: the Java part isn't loaded (ZombieBuddy missing, or its question answered with No): no echo") end
        return
    end
    A.place()
    local me = getSpecificPlayer(0)
    local mimic = me and A.mine(me) or nil
    if out and me and now - out.at >= A.AGAIN then
        if (out.tries or 0) >= 10 then forget("the server doesn't answer") else out.tries = (out.tries or 0) + 1 post(now) end
    end

    -- are my recordings still needed?
    if mimic then had, till = true, now + A.GRACE end
    if had then
        if out or now <= till then ThingsInTheDarkAddonKeep() else forget("your Mimic is gone") end
    end

    -- my copy speaks, never its true form
    local from = me and not me:isDead() and mimic and mimic.form == "copy" and mimic.rush ~= "dying" and mimic.rush ~= "behind-the-door" and mimic or nil
    if from then
        local ok = ThingsInTheDarkAddonEcho(from.x, from.y, from.z, A.delay(), A.REACH)
        if not on then
            log(string.format("echo %s: the copy at %.1f,%.1f,%d, %d ms after you, up to %d tiles", ok and "on" or "refused", from.x, from.y, math.floor(from.z), A.delay(), A.REACH))
        end
    elseif on then
        ThingsInTheDarkAddonSilence()
        log("echo off")
    end
    on = from ~= nil
end
Events.OnTick.Add(A.look)
