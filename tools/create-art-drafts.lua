-- Manual staging generator. Existing files are never overwritten.
local out = assert(app.params.output, "Set --script-param output=<directory>")
local entries = {
    {"weapon-bow", 48, 48, "bow"},
    {"weapon-grenade", 32, 32, "grenade"},
    {"weapon-shotgun", 48, 16, "shotgun"},
    {"weapon-assault-rifle", 48, 16, "rifle"},
    {"weapon-grenade-launcher", 48, 32, "launcher"},
    {"weapon-flamethrower", 48, 32, "flame"},
    {"weapon-sniper", 64, 16, "sniper"},
    {"weapon-laser", 48, 16, "laser"},
    {"artifact-coin", 16, 16, "coin"},
    {"artifact-medal", 16, 32, "medal"},
    {"artifact-spiked-barricade", 48, 16, "spike"},
    {"artifact-silencer", 16, 32, "silencer"},
    {"artifact-scope", 16, 32, "scope"},
    {"artifact-stimpack", 16, 32, "stim"},
    {"artifact-toolbox", 32, 32, "toolbox"}
}
for _, entry in ipairs(entries) do
    local old = io.open(out .. "/" .. entry[1] .. ".aseprite", "rb")
    if old then
        old:close()
        error("Refusing to overwrite " .. entry[1])
    end
end
local function color(r, g, b)
    return app.pixelColor.rgba(r, g, b, 255)
end
local dark = color(24, 28, 31)
local steel = color(70, 81, 87)
local light = color(144, 161, 161)
local wood = color(121, 76, 49)
local brass = color(190, 149, 74)
local red = color(164, 59, 49)
local blue = color(56, 149, 178)
local function rect(image, x, y, w, h, shade)
    for py = y, y + h - 1 do
        for px = x, x + w - 1 do
            if px >= 0 and py >= 0 and px < image.width and py < image.height then
                image:drawPixel(px, py, shade)
            end
        end
    end
end
local function gun(body, shade, detail, w, h, kind)
    local y = math.floor(h / 2) - 4
    rect(body, 3, y + 3, w - 6, 6, dark)
    rect(shade, 5, y + 4, w - 10, 4, steel)
    rect(body, 2, y + 4, 5, 3, dark)
    rect(body, w - 7, y + 4, 5, 3, dark)
    rect(detail, 8, y + 4, math.max(6, w - 20), 1, light)
    rect(body, 13, y + 8, 6, 4, dark)
    rect(shade, 14, y + 8, 3, 3, wood)
    rect(body, 26, y + 8, 5, 4, dark)
    if kind == "shotgun" then
        rect(detail, 20, y + 6, 12, 2, wood)
        rect(shade, 32, y + 1, 10, 2, steel)
    elseif kind == "sniper" then
        rect(body, 23, y + 1, 12, 3, dark)
        rect(detail, 25, y + 1, 7, 1, light)
        rect(body, w - 10, y + 1, 2, 4, dark)
    elseif kind == "laser" then
        rect(detail, 18, y + 5, 15, 2, blue)
        rect(detail, 34, y + 4, 4, 3, blue)
    elseif kind == "launcher" then
        rect(body, 13, y - 3, 23, 7, dark)
        rect(shade, 15, y - 2, 19, 5, steel)
        rect(detail, 16, y - 1, 15, 1, light)
        rect(body, 22, y + 9, 8, 7, dark)
        rect(shade, 23, y + 10, 6, 5, wood)
    elseif kind == "flame" then
        rect(body, 9, y - 5, 15, 10, dark)
        rect(shade, 11, y - 4, 11, 8, steel)
        rect(detail, 12, y - 2, 9, 1, brass)
        rect(detail, 32, y + 4, 8, 2, red)
        rect(body, 16, y + 9, 10, 8, dark)
    else
        rect(body, 25, y + 8, 5, 6, dark)
        rect(detail, 25, y + 8, 2, 4, steel)
    end
end
local purple = color(116, 72, 136)
local lilac = color(184, 137, 186)
local shadow = color(43, 48, 57)
local silver = color(185, 190, 186)
local function polygon(image, points, shade)
    for y = 0, image.height - 1 do
        for x = 0, image.width - 1 do
            local inside = false
            local previous = #points
            for i = 1, #points do
                local a, b = points[i], points[previous]
                if (a[2] > y) ~= (b[2] > y)
                        and x < (b[1] - a[1]) * (y - a[2]) / (b[2] - a[2]) + a[1] then
                    inside = not inside
                end
                previous = i
            end
            if inside then
                image:drawPixel(x, y, shade)
            end
        end
    end
end

local function detailedGun(a, b, c, w, h, kind)
    local top = h == 16 and 2 or 5
    -- One-pixel dark outline around the receiver, barrel and stock.
    polygon(a, {{2,top+5},{9,top+4},{13,top+1},{27,top+1},
        {30,top+3},{w-4,top+3},{w-2,top+4},{w-2,top+7},
        {30,top+7},{27,top+9},{23,top+9},{21,top+13},
        {16,top+13},{17,top+8},{12,top+8},{8,top+11},{2,top+10}}, dark)
    polygon(b, {{4,top+6},{10,top+5},{14,top+2},{26,top+2},
        {29,top+4},{w-4,top+4},{w-4,top+6},{29,top+6},
        {26,top+8},{20,top+8},{18,top+12},{17,top+12},
        {19,top+7},{11,top+7},{7,top+9},{4,top+9}}, steel)
    rect(b, 13, top+3, 14, 3, shadow)
    rect(c, 13, top+2, 14, 1, light)
    rect(c, 15, top+4, 8, 1, purple)
    rect(c, 27, top+4, math.max(1, w-34), 1, light)
    rect(c, 5, top+7, 4, 1, silver)
    rect(c, 18, top+7, 1, 3, silver)
    if kind == "shotgun" then
        rect(a, 27, top+1, 17, 3, dark)
        rect(b, 28, top+1, 15, 1, steel)
        rect(c, 29, top+1, 12, 1, light)
        rect(a, 26, top+5, 14, 2, dark)
        rect(b, 27, top+5, 11, 1, wood)
        rect(c, 29, top+5, 5, 1, brass)
    elseif kind == "rifle" then
        polygon(a, {{22,top+7},{29,top+7},{28,top+13},{23,top+13}}, dark)
        polygon(b, {{23,top+8},{28,top+8},{27,top+12},{24,top+12}}, shadow)
        rect(c, 25, top+8, 1, 4, light)
        rect(a, 16, top, 11, 2, dark)
        rect(c, 18, top, 7, 1, purple)
    elseif kind == "sniper" then
        rect(a, 19, top-1, 13, 3, dark)
        rect(b, 20, top-1, 11, 1, steel)
        rect(c, 22, top-1, 6, 1, silver)
        rect(a, 44, top+7, 2, 5, dark)
        rect(a, 48, top+7, 2, 5, dark)
        rect(c, 45, top+8, 1, 3, light)
    elseif kind == "laser" then
        rect(a, 24, top, 17, 8, dark)
        rect(b, 25, top+1, 15, 6, shadow)
        for x = 26, 34, 3 do
            rect(c, x, top+2, 1, 4, purple)
        end
        rect(c, 37, top+2, 4, 3, blue)
        rect(c, 38, top+2, 2, 1, silver)
    end
end

local function detailedLauncher(a, b, c)
    -- Shape: upper two cells to the right, lower two to the left.
    polygon(a, {{17,3},{42,3},{46,5},{46,12},{42,14},{30,14},
        {30,20},{25,20},{23,27},{17,28},{18,20},{5,20},{3,17},
        {6,13},{16,13}}, dark)
    polygon(b, {{18,4},{42,4},{45,6},{45,11},{41,13},{28,13},
        {28,18},{22,18},{21,25},{19,26},{20,18},{7,18},{5,16},
        {8,14},{18,14}}, steel)
    rect(c, 19, 5, 21, 1, light)
    rect(a, 23, 8, 16, 3, shadow)
    rect(c, 24, 8, 13, 1, purple)
    rect(c, 6, 15, 9, 1, silver)
    rect(a, 11, 18, 5, 5, dark)
    rect(c, 12, 19, 2, 2, wood)
    rect(a, 27, 14, 3, 5, dark)
end

local function detailedFlame(a, b, c)
    polygon(a, {{3,12},{12,11},{15,6},{30,6},{33,10},{42,10},
        {45,12},{45,16},{33,17},{31,20},{28,20},{27,26},
        {21,27},{22,20},{17,20},{16,26},{10,26},{9,20},
        {5,19},{3,17}}, dark)
    rect(b, 5, 13, 37, 4, steel)
    rect(c, 6, 13, 34, 1, light)
    rect(a, 14, 5, 15, 11, dark)
    rect(b, 15, 6, 13, 9, shadow)
    rect(c, 16, 7, 10, 1, purple)
    rect(c, 17, 9, 8, 1, brass)
    rect(a, 9, 18, 9, 9, dark)
    rect(b, 10, 19, 6, 6, wood)
    rect(c, 11, 19, 1, 5, light)
    rect(a, 30, 18, 5, 3, dark)
    rect(c, 32, 18, 8, 1, brass)
    rect(c, 41, 12, 3, 3, red)
end

for _, entry in ipairs(entries) do
    local name, w, h, kind = entry[1], entry[2], entry[3], entry[4]
    local sprite = Sprite(w, h, ColorMode.RGB)
    local outline = sprite.layers[1]
    outline.name = "Outline"
    local body = sprite:newLayer()
    body.name = "Body"
    local highlight = sprite:newLayer()
    highlight.name = "Highlight"
    local a = Image(w, h, ColorMode.RGB)
    local b = Image(w, h, ColorMode.RGB)
    local c = Image(w, h, ColorMode.RGB)
    if kind == "bow" then
        rect(a, 21, 4, 6, 40, dark)
        rect(b, 23, 5, 2, 37, steel)
        rect(a, 4, 7, 40, 4, dark)
        rect(b, 5, 8, 38, 2, wood)
        rect(c, 9, 4, 2, 5, light)
        rect(c, 37, 4, 2, 5, light)
        rect(c, 19, 19, 10, 2, light)
        rect(c, 24, 1, 1, 42, brass)
    elseif kind == "grenade" then
        rect(a, 9, 8, 14, 19, dark)
        rect(b, 10, 10, 12, 15, color(79, 95, 60))
        rect(c, 12, 11, 2, 11, color(135, 145, 90))
        rect(a, 12, 4, 8, 5, dark)
        rect(c, 13, 5, 6, 2, steel)
        rect(a, 10, 15, 12, 2, dark)
        rect(a, 16, 10, 2, 15, dark)
    elseif kind == "coin" then
        rect(a, 3, 2, 10, 12, dark)
        rect(a, 2, 4, 12, 8, dark)
        rect(b, 4, 3, 8, 10, brass)
        rect(b, 3, 5, 10, 6, brass)
        rect(c, 5, 4, 5, 1, light)
        rect(c, 7, 6, 2, 5, wood)
    elseif kind == "medal" then
        rect(a, 4, 2, 8, 19, dark)
        rect(b, 5, 3, 3, 15, red)
        rect(b, 9, 3, 2, 15, blue)
        rect(a, 3, 17, 10, 11, dark)
        rect(b, 4, 18, 8, 9, brass)
        rect(c, 6, 19, 4, 1, light)
    elseif kind == "spike" then
        rect(a, 3, 8, 42, 6, dark)
        rect(b, 4, 9, 40, 4, steel)
        for x = 7, 39, 8 do
            rect(a, x, 3, 4, 7, dark)
            rect(c, x + 1, 4, 1, 5, light)
        end
    elseif kind == "silencer" or kind == "scope" then
        rect(a, 4, 3, 8, 25, dark)
        rect(b, 5, 5, 6, 21, steel)
        rect(c, 6, 6, 1, 18, light)
        if kind == "scope" then
            rect(a, 3, 5, 10, 5, dark)
            rect(c, 5, 6, 6, 2, blue)
        end
    elseif kind == "stim" then
        rect(a, 4, 4, 8, 23, dark)
        rect(b, 5, 8, 6, 17, steel)
        rect(c, 6, 10, 4, 11, blue)
        rect(c, 7, 2, 2, 5, light)
        rect(a, 5, 21, 6, 2, dark)
    elseif kind == "toolbox" then
        rect(a, 3, 9, 26, 19, dark)
        rect(b, 4, 10, 24, 17, steel)
        rect(a, 9, 5, 14, 5, dark)
        rect(b, 11, 6, 10, 2, steel)
        rect(c, 5, 11, 21, 1, light)
        rect(a, 4, 16, 24, 2, dark)
        rect(c, 14, 15, 4, 5, brass)
    else
        gun(a, b, c, w, h, kind)
    end
    -- Redraw new drafts with distinctive silhouettes; originals are untouched.
    if kind == "shotgun" or kind == "rifle" or kind == "sniper" or kind == "laser" then
        a, b, c = Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB)
        detailedGun(a, b, c, w, h, kind)
    elseif kind == "launcher" then
        a, b, c = Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB)
        detailedLauncher(a, b, c)
        for y = 0, 15 do
            for x = 0, 15 do
                a:drawPixel(x, y, 0)
                b:drawPixel(x, y, 0)
                c:drawPixel(x, y, 0)
            end
        end
    elseif kind == "flame" then
        a, b, c = Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB)
        detailedFlame(a, b, c)
    elseif kind == "bow" then
        a, b, c = Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB)
        polygon(a, {{4,7},{7,5},{13,8},{18,11},{22,11},{22,4},{26,4},
            {26,11},{30,11},{35,8},{41,5},{44,7},{42,13},{37,17},
            {29,19},{28,31},{27,43},{21,43},{20,31},{19,19},{11,17},{6,13}}, dark)
        polygon(b, {{6,8},{8,7},{14,10},{20,13},{23,13},{23,6},{25,6},
            {25,13},{28,13},{34,10},{40,7},{42,8},{40,12},{36,15},
            {27,17},{26,39},{23,41},{22,17},{12,15},{8,12}}, steel)
        rect(c, 8, 8, 5, 1, silver)
        rect(c, 35, 8, 5, 1, silver)
        rect(c, 23, 8, 2, 24, purple)
        rect(c, 24, 3, 1, 35, light)
        rect(a, 20, 20, 8, 4, dark)
        rect(c, 21, 21, 6, 1, lilac)
    elseif kind == "grenade" then
        a, b, c = Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB)
        polygon(a, {{11,7},{21,7},{25,11},{25,23},{21,27},{11,27},
            {7,23},{7,11}}, dark)
        polygon(b, {{11,9},{21,9},{23,12},{23,22},{20,25},{12,25},
            {9,22},{9,12}}, color(73, 91, 67))
        rect(c, 11, 11, 2, 10, color(148, 157, 111))
        rect(c, 9, 15, 14, 2, dark)
        rect(c, 9, 20, 14, 2, dark)
        rect(c, 15, 9, 2, 16, dark)
        rect(c, 18, 11, 3, 1, light)
        rect(a, 12, 4, 8, 5, dark)
        rect(b, 13, 5, 6, 2, steel)
        rect(c, 18, 3, 5, 1, silver)
        rect(c, 22, 4, 1, 3, silver)
        rect(b, 21, 7, 3, 5, steel)
    elseif kind == "coin" then
        a, b, c = Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB)
        polygon(a, {{5,1},{11,1},{14,4},{15,7},{14,11},{11,14},
            {5,14},{2,11},{1,7},{2,4}}, dark)
        polygon(b, {{5,2},{11,2},{13,4},{14,7},{13,11},{11,13},
            {5,13},{3,11},{2,7},{3,4}}, brass)
        rect(c, 5, 3, 6, 1, silver)
        rect(c, 3, 5, 1, 4, light)
        rect(c, 6, 5, 5, 1, wood)
        rect(c, 5, 6, 2, 3, wood)
        rect(c, 7, 9, 4, 1, wood)
        rect(c, 8, 6, 2, 1, silver)
    elseif kind == "medal" then
        a, b, c = Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB)
        polygon(a, {{3,2},{13,2},{12,15},{10,18},{6,18},{4,15}}, dark)
        polygon(b, {{4,3},{12,3},{11,14},{9,16},{7,16},{5,14}}, red)
        rect(c, 7, 3, 2, 12, blue)
        polygon(a, {{8,15},{10,19},{14,19},{12,22},{13,26},{9,25},
            {8,29},{6,25},{3,26},{4,22},{2,19},{6,19}}, dark)
        polygon(b, {{8,17},{9,20},{12,20},{10,22},{11,24},{8,23},
            {7,26},{6,23},{4,24},{5,22},{4,20},{7,20}}, brass)
        rect(c, 7, 20, 2, 2, silver)
    elseif kind == "silencer" then
        a, b, c = Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB)
        polygon(a, {{5,2},{11,2},{13,5},{13,25},{11,28},{5,28},{3,25},{3,5}}, dark)
        rect(b, 4, 5, 8, 20, steel)
        rect(c, 5, 5, 1, 19, light)
        for y = 8, 20, 4 do
            rect(a, 4, y, 8, 1, dark)
            rect(c, 6, y+1, 5, 1, shadow)
        end
        rect(b, 5, 26, 6, 2, shadow)
    elseif kind == "scope" then
        a, b, c = Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB)
        polygon(a, {{4,2},{12,2},{14,5},{13,10},{11,12},{11,20},
            {13,22},{14,27},{12,29},{4,29},{2,27},{2,22},{4,20},{4,12},{2,10},{2,5}}, dark)
        rect(b, 4, 5, 8, 4, steel)
        rect(b, 5, 11, 6, 10, shadow)
        rect(b, 4, 23, 8, 4, steel)
        rect(c, 5, 5, 6, 3, blue)
        rect(c, 5, 24, 6, 2, purple)
        rect(c, 6, 5, 3, 1, silver)
        rect(a, 2, 14, 4, 4, dark)
        rect(c, 3, 15, 2, 1, light)
    elseif kind == "stim" then
        a, b, c = Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB)
        rect(a, 7, 1, 2, 5, dark)
        rect(c, 8, 1, 1, 5, silver)
        rect(a, 5, 5, 6, 3, dark)
        rect(b, 6, 6, 4, 2, light)
        rect(a, 4, 8, 8, 16, dark)
        rect(b, 5, 9, 6, 14, steel)
        rect(c, 6, 12, 4, 9, blue)
        rect(c, 6, 10, 1, 10, silver)
        rect(a, 3, 23, 10, 2, dark)
        rect(c, 4, 24, 8, 1, light)
        rect(a, 7, 25, 2, 3, dark)
        rect(b, 5, 28, 6, 2, steel)
    elseif kind == "toolbox" then
        a, b, c = Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB)
        polygon(a, {{4,9},{9,9},{9,5},{23,5},{23,9},{28,9},{30,11},
            {30,26},{28,28},{4,28},{2,26},{2,11}}, dark)
        rect(b, 4, 11, 24, 15, steel)
        rect(b, 10, 6, 12, 3, steel)
        rect(a, 12, 7, 8, 2, dark)
        rect(c, 5, 12, 22, 1, light)
        rect(a, 4, 17, 24, 2, dark)
        rect(a, 6, 11, 3, 8, dark)
        rect(a, 23, 11, 3, 8, dark)
        rect(c, 7, 12, 1, 5, silver)
        rect(c, 24, 12, 1, 5, silver)
        rect(c, 14, 16, 4, 5, brass)
        rect(a, 15, 18, 2, 1, dark)
    elseif kind == "spike" then
        a, b, c = Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB), Image(w, h, ColorMode.RGB)
        polygon(a, {{2,9},{6,8},{7,3},{9,1},{11,8},{15,8},{17,3},
            {19,1},{21,8},{26,8},{28,3},{30,1},{32,8},{37,8},
            {39,3},{41,1},{43,8},{46,9},{46,14},{2,14}}, dark)
        rect(b, 3, 9, 42, 4, steel)
        for x = 7, 39, 10 do
            rect(b, x+1, 4, 2, 5, steel)
            rect(c, x+1, 4, 1, 5, silver)
            rect(c, x, 10, 2, 1, brass)
        end
        rect(c, 4, 9, 40, 1, light)
        rect(a, 14, 10, 1, 3, dark)
        rect(a, 25, 10, 1, 3, dark)
        rect(a, 36, 10, 1, 3, dark)
    end
    sprite:newCel(outline, 1, a, Point(0, 0))
    sprite:newCel(body, 1, b, Point(0, 0))
    sprite:newCel(highlight, 1, c, Point(0, 0))
    local tag = sprite:newTag(1, 1)
    tag.name = "idle"
    sprite:saveAs(out .. "/" .. name .. ".aseprite")
    sprite:close()
end
