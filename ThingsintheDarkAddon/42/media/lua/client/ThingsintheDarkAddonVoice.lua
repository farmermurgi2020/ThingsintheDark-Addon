-- ThingsintheDark-Addon: your Mimic's copy, and later your taken body, repeats what you say in voice chat once you are silent, like over a walkie-talkie.
-- The recording and the sound are the Java side's work (java/src/titd/addon/Echo.java); this tells it who speaks, from where, and when the recordings
-- have to go: at once when the taken body is killed (owner, 2026-12-30). Multiplayer only.
if isServer() then return end

local A = {
    REACH = 10, EVERY = 100,        -- tiles; ms between two looks
    GRACE = 10000,                  -- ms without a Mimic or a body until the recordings go (its zombie may only be out of sight for a moment)
    BODY = 30 * 60000,              -- ms they wait for your body to get up after the Mimic killed you, or to come back into view
}
ThingsintheDarkAddon = A
local lastMs, told, on, till, had, mimicAt = 0, false, nil, 0, false, nil

local function log(text) print("[ThingsintheDarkAddon] " .. text) end
local function probe() local T = FMGThingsInTheDark return T, T and T.MimicProbe end

-- My own Mimic, in either form, and my taken body. nil = none.
function A.mine(me)
    local T, P = probe()
    if P == nil or P.readings == nil then return nil, nil end
    local key, mimic, body = T.playerKey(me), nil, nil
    for _, one in ipairs(P.readings()) do if one[1] == key then mimic = one[2] end end
    for _, b in ipairs(P.takenBodies and P.takenBodies() or {}) do
        if b.of == key and (body == nil or b.x) then body = b end
    end
    return mimic, body
end

function A.delay()
    local T = probe()
    return (T and T.cfg and tonumber(T.cfg("MimicDelay")) or 0.5) * 1000
end

local function forget(why)
    had, till, mimicAt = false, 0, nil
    ThingsInTheDarkAddonForget(why)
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
    local me = getSpecificPlayer(0)
    local mimic, body = nil, nil
    if me then mimic, body = A.mine(me) end

    -- are the recordings still needed?
    local _, P = probe()
    local key = me and FMGThingsInTheDark and FMGThingsInTheDark.playerKey(me)
    if key and P and P.huskKilled and P.huskKilled[key] then
        P.huskKilled[key] = nil
        if mimic == nil and (body == nil or body.x == nil) then body = nil end
        forget("your taken body is dead")
    end
    if mimic then had, mimicAt, till = true, now, math.max(till, now + A.GRACE) end
    if body then had, till = true, now + A.BODY end
    if me and me:isDead() and mimicAt and now - mimicAt < A.GRACE then till = math.max(till, now + A.BODY) end       -- it may get up later
    if had then
        if now <= till then ThingsInTheDarkAddonKeep() else forget("no Mimic and no body of you any more") end
    end

    -- who speaks: the copy, else the taken body; never its true form
    local from, taken = nil, false
    if mimic and mimic.form == "copy" and mimic.rush ~= "dying" and mimic.rush ~= "behind-the-door" then from = mimic
    elseif mimic == nil and body and body.x then from, taken = body, true end
    if me == nil or me:isDead() then from = nil end
    local who = from and (taken and "your taken body" or "the copy") or nil
    if from then
        local ok = ThingsInTheDarkAddonEcho(from.x, from.y, from.z, A.delay(), A.REACH, taken)
        if on ~= who then
            log(string.format("echo %s: %s at %.1f,%.1f,%d, %d ms after you, up to %d tiles", ok and "on" or "refused", who, from.x, from.y, math.floor(from.z), A.delay(), A.REACH))
        end
    elseif on then
        ThingsInTheDarkAddonSilence()
        log("echo off")
    end
    on = who
end
Events.OnTick.Add(A.look)
