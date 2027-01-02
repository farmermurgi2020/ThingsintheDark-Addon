-- ThingsintheDark-Addon: the Mimic's look in Project Viewpoint's first and third person view (owner, 2027-01-02): its own eyes and teeth shine, the black flames on its
-- skin and its pool move. Viewpoint draws bodies with its own shader, so this needs our add-on for Viewpoint (java/look), which every player switches on
-- there. This file tells it, picture by picture, where the camera and the Mimics are, and has the main mod put the skin on that it reads. Without Viewpoint, or
-- with the add-on off, nothing happens here and the Mimic looks as the main mod makes it.
if isServer() then return end

local SKIN = "media/textures/fmg_titd_mimicprobe/FMGTitDMimicProbeLive.png"
local UP = 2.4494896          -- one floor, in tiles
local L = { MOST = 3, shown = {} }
ThingsintheDarkAddonLook = L
local told, skin, failed = nil, nil, nil

-- Where Viewpoint files the add-on's calls. Not under a name of its own: Viewpoint refuses that whenever it can't read the Lua of every other mod in time (2027-01-02, Project A-Life).
function L.api()
    local all = Viewpoint and Viewpoint.Addons
    local mine = all and all["titd-mimic-look"]
    return mine and mine.TitDMimicLook or nil
end
function L.on()
    local api = L.api()
    return api ~= nil and api.on() == true
end

function L.draw()
    local T = FMGThingsInTheDark
    local P = T and T.MimicProbe
    if P == nil or P.shownBodies == nil then return end
    local on = L.on()
    if on ~= told then
        told = on
        if on and skin == nil then
            skin = Texture and Texture.getSharedTexture and Texture.getSharedTexture(SKIN, 64) or false          -- 64: in full, not packed: its colours are numbers
        end
        if on then print("[ThingsintheDarkAddon] the Mimic's look in Viewpoint: on, skin " .. (skin and skin:getWidth() or "missing")) end
    end
    if not on then return end
    local cam = T.View3D.on() and T.View3D.now()
    if not cam then return end
    local now = T.now()
    local list = P.shownBodies(now)
    if list[1] == nil and not L.shown[1] then return end
    local api = L.api()
    api.camera(cam.fx, cam.fy, cam.fz, cam.rx, cam.ry, cam.ux, cam.uy, cam.uz, cam.h / 2 / cam.far, now / 1000 % 3600)
    for i = 1, L.MOST do
        local b = list[i]
        if b then
            local rise = T.View3D.rise(b.x, b.y)
            api.body(i, b.x - cam.x, b.y - cam.y, (b.h + rise - cam.z) * UP, b.pool + (b.fire == false and 2 or 0), b.hx - cam.x, b.hy - cam.y, (b.hh + rise - cam.z) * UP)
        elseif L.shown[i] then api.body(i, 0, 0, 0, -1, 0, 0, 0) end
        L.shown[i] = b ~= nil
    end
end

Events.OnPreUIDraw.Add(function()
    local ok, err = pcall(L.draw)
    if not ok and err ~= failed then failed = err print("[ThingsintheDarkAddon] error: look: " .. tostring(err)) end
end)
Events.OnGameStart.Add(function()
    local P = FMGThingsInTheDark and FMGThingsInTheDark.MimicProbe
    if P then P.liveLook = L.on end
    if Viewpoint then print("[ThingsintheDarkAddon] the Mimic's look in Viewpoint: " .. (L.api() and "switched on" or "not switched on in Viewpoint's add-on list, or refused by it")) end
end)
