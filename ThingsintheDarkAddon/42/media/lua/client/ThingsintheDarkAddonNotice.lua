-- ThingsintheDark-Addon: tells every player once, each time they join, that their voice may be replayed (owner, 2026-12-30): a line in the General chat that
-- only they see, and a window on the screen. Not for a player whose game doesn't load the Java part: nothing of theirs is recorded.
-- It doesn't name the Mimic: it isn't announced yet.
if isServer() then return end

local N = { AFTER = 4000, CHAT = 60000 }        -- ms after you are in the world; ms it waits for the chat window
ThingsintheDarkAddonNotice = N
local since, chatDone, shown = nil, false, false

local function chat(text)
    local c = ISChat and ISChat.instance
    local tab = c and c.tabs and c.tabs[1]
    if tab == nil then return false end
    local line = " <RGB:1,0.6,0.35> " .. text .. " <RGB:1,1,1> "
    -- what the chat asks of a message
    local message = { getTextWithPrefix = function() return line end, getText = function() return text end, setText = function(_, t) line, text = t, t end,
        getAuthor = function() return nil end, isServerAlert = function() return false end, isServerAuthor = function() return false end, getChatID = function() return tab.tabID end }
    ISChat.addLineInChat(message, tab.tabID)
    return true
end

local function window(title, text)
    local w, h = 460, 160
    local box = ISModalRichText:new((getCore():getScreenWidth() - w) / 2, getCore():getScreenHeight() * 0.12, w, h, " <CENTRE> <SIZE:medium> " .. title .. " <LINE> <LINE> <SIZE:small> <LEFT> " .. text, false)
    box:initialise()
    box:addToUIManager()
end

local function try(what, ...)
    local ok, result = pcall(what, ...)
    if not ok then print("[ThingsintheDarkAddon] error: notice: " .. tostring(result)) end
    return not ok or result ~= false
end

function N.look()
    if shown and chatDone then Events.OnTick.Remove(N.look) return end
    if not isClient() or ThingsInTheDarkAddonEcho == nil or getSpecificPlayer(0) == nil then return end
    local now = getTimestampMs()
    since = since or now
    if now - since < N.AFTER then return end
    local title, text = getText("IGUI_TitDAddon_NoticeTitle"), getText("IGUI_TitDAddon_Notice")
    if not shown then
        shown = true
        try(window, title, text)
        print("[ThingsintheDarkAddon] notice about recorded voice shown")
    end
    if not chatDone then chatDone = try(chat, title .. ": " .. text) or now - since > N.CHAT end
end
Events.OnTick.Add(N.look)
