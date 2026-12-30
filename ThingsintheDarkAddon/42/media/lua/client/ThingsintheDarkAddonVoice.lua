-- ThingsintheDark-Addon: near you, your Mimic's copy repeats what you say in voice chat, after the delay its shots have (sandbox option Mimic delay).
-- The sound itself is the Java side's work (java/src/titd/addon/Voice.java); this tells it where the copy stands. Multiplayer only.
if isServer() then return end

local A = { REACH = 10, EVERY = 100 }        -- tiles; ms between two looks
ThingsintheDarkAddon = A
local lastMs, told, on, test = 0, false, false, nil

local function log(text) print("[ThingsintheDarkAddon] " .. text) end

-- Where the echo comes from: my own Mimic, while it is a copy and lives. nil = nowhere.
function A.source(me)
    if test then return test end
    local T = FMGThingsInTheDark
    local P = T and T.MimicProbe
    if P == nil or P.readings == nil then return nil end
    local key = T.playerKey(me)
    for _, one in ipairs(P.readings()) do
        local r = one[2]
        if one[1] == key and r.form == "copy" and r.rush ~= "dying" and r.rush ~= "behind-the-door" then return r end
    end
    return nil
end

function A.delay()
    local T = FMGThingsInTheDark
    return (T and T.cfg and tonumber(T.cfg("MimicDelay")) or 0.5) * 1000
end

function A.look()
    if not isClient() then return end
    local now = getTimestampMs()
    if now - lastMs < A.EVERY then return end
    lastMs = now
    local me = getSpecificPlayer(0)
    if me == nil then return end
    if ThingsInTheDarkAddonEcho == nil then
        if not told then told = true log("error: the Java part isn't loaded (ZombieBuddy missing, or its question answered with No): no echo") end
        return
    end
    local from = not me:isDead() and A.source(me) or nil
    if from then
        local ok = ThingsInTheDarkAddonEcho(from.x, from.y, from.z, A.delay(), A.REACH)
        if not on then on = true log(string.format("echo %s: from %.1f,%.1f,%d, %d ms after you, up to %d tiles", ok and "on" or "refused", from.x, from.y, math.floor(from.z), A.delay(), A.REACH)) end
    elseif on then
        on = false
        ThingsInTheDarkAddonSilence()
        log("echo off: no copy of you any more")
    end
end
Events.OnTick.Add(A.look)

-- Debug mode: the echo from a tile, without a Mimic.
function A.testAt(x, y, z)
    test = x and { x = x, y = y, z = z } or nil
    on = false
    if test == nil and ThingsInTheDarkAddonSilence then ThingsInTheDarkAddonSilence() end
    log(test and "test: echo from " .. x .. "," .. y .. "," .. z or "test over")
end
Events.OnFillWorldObjectContextMenu.Add(function(playerNum, context, worldObjects, check)
    if check or not isDebugEnabled() or not isClient() then return end
    local sq = worldObjects and worldObjects[1] and worldObjects[1]:getSquare()
    if test then context:addDebugOption("Voice echo test: stop", nil, function() A.testAt(nil) end)
    elseif sq then context:addDebugOption("Voice echo test: from this tile", nil, function() A.testAt(sq:getX() + 0.5, sq:getY() + 0.5, sq:getZ()) end) end
end)
