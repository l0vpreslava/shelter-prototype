-- Manual generator. Pass an empty output directory; existing artwork is never replaced.
local out = assert(app.params.output, "Set --script-param output=<directory>")
local names = {
    "normal-damage", "area-damage", "xp-gain", "reload",
    "area-reload", "pierce-damage", "pierce-reload"
}
for _, name in ipairs(names) do
    local file = io.open(out .. "/trait-" .. name .. ".aseprite", "rb")
    if file then
        file:close()
        error("Refusing to overwrite trait-" .. name)
    end
end

local function color(r, g, b)
    return app.pixelColor.rgba(r, g, b, 255)
end
local ink = color(26, 31, 35)
local shadow = color(69, 78, 80)
local metal = color(147, 158, 150)
local bright = color(226, 218, 183)
local warm = color(200, 150, 77)
local fire = color(188, 88, 52)
local olive = color(107, 120, 83)

local function rect(image, x, y, width, height, shade)
    for yy = y, y + height - 1 do
        for xx = x, x + width - 1 do
            if xx >= 0 and yy >= 0 and xx < 24 and yy < 24 then
                image:drawPixel(xx, yy, shade)
            end
        end
    end
end

local function line(image, x1, y1, x2, y2, shade)
    local dx = math.abs(x2 - x1)
    local dy = -math.abs(y2 - y1)
    local sx = x1 < x2 and 1 or -1
    local sy = y1 < y2 and 1 or -1
    local error = dx + dy
    while true do
        image:drawPixel(x1, y1, shade)
        if x1 == x2 and y1 == y2 then
            break
        end
        local twice = 2 * error
        if twice >= dy then
            error = error + dy
            x1 = x1 + sx
        end
        if twice <= dx then
            error = error + dx
            y1 = y1 + sy
        end
    end
end

local function bullet(outline, body, light, x, y)
    rect(outline, x + 1, y, 4, 2, ink)
    rect(outline, x, y + 2, 6, 12, ink)
    rect(body, x + 1, y + 2, 4, 10, warm)
    rect(light, x + 1, y + 2, 1, 8, bright)
    rect(light, x + 1, y + 11, 4, 1, shadow)
end

local function bolt(outline, body, light)
    line(outline, 4, 20, 19, 5, ink)
    line(outline, 5, 21, 20, 6, ink)
    line(body, 5, 20, 19, 6, metal)
    rect(outline, 17, 3, 5, 4, ink)
    rect(light, 19, 4, 2, 1, bright)
    line(body, 3, 17, 5, 20, shadow)
    line(body, 8, 20, 5, 20, shadow)
    line(light, 7, 18, 15, 10, bright)
end

local function reload(outline, body, light)
    line(outline, 12, 3, 17, 3, ink)
    line(outline, 17, 3, 20, 6, ink)
    line(outline, 20, 6, 20, 10, ink)
    line(outline, 20, 10, 18, 12, ink)
    line(body, 12, 4, 17, 4, metal)
    line(body, 17, 4, 19, 6, metal)
    line(body, 19, 6, 19, 10, metal)
    rect(light, 17, 8, 4, 1, bright)
    rect(light, 17, 9, 3, 1, bright)
    rect(light, 18, 10, 1, 2, bright)
end

for _, name in ipairs(names) do
    local sprite = Sprite(24, 24, ColorMode.RGB)
    local outline = sprite.layers[1]
    outline.name = "Outline"
    local body = sprite:newLayer()
    body.name = "Body"
    local highlight = sprite:newLayer()
    highlight.name = "Highlight"
    local a = Image(24, 24, ColorMode.RGB)
    local b = Image(24, 24, ColorMode.RGB)
    local c = Image(24, 24, ColorMode.RGB)
    if name == "normal-damage" then
        bullet(a, b, c, 3, 6)
        bullet(a, b, c, 10, 6)
        line(a, 16, 8, 19, 4, ink)
        line(a, 19, 4, 22, 8, ink)
        rect(b, 18, 5, 3, 12, metal)
        rect(c, 19, 5, 1, 10, bright)
    elseif name == "area-damage" then
        line(a, 12, 2, 12, 21, ink)
        line(a, 2, 11, 21, 11, ink)
        line(a, 5, 4, 19, 18, ink)
        line(a, 19, 4, 5, 18, ink)
        rect(a, 6, 6, 12, 12, ink)
        rect(b, 7, 7, 10, 10, fire)
        rect(b, 5, 10, 14, 4, fire)
        rect(c, 9, 8, 6, 8, warm)
        rect(c, 10, 10, 4, 4, bright)
        rect(b, 2, 5, 2, 2, warm)
        rect(b, 19, 17, 2, 2, fire)
    elseif name == "xp-gain" then
        rect(a, 6, 2, 12, 8, ink)
        rect(b, 7, 3, 4, 7, shadow)
        rect(b, 13, 3, 4, 7, shadow)
        rect(c, 11, 3, 2, 7, metal)
        rect(a, 5, 10, 14, 10, ink)
        rect(b, 6, 11, 12, 8, warm)
        rect(c, 8, 12, 8, 1, bright)
        line(c, 8, 14, 10, 17, bright)
        line(c, 10, 14, 8, 17, bright)
        rect(c, 12, 14, 3, 1, bright)
        rect(c, 12, 15, 1, 3, bright)
        rect(c, 13, 16, 2, 1, bright)
    elseif name == "reload" then
        rect(a, 3, 7, 9, 14, ink)
        rect(b, 4, 8, 7, 12, shadow)
        rect(c, 5, 9, 1, 9, metal)
        rect(c, 7, 10, 2, 1, warm)
        rect(c, 7, 13, 2, 1, warm)
        rect(c, 7, 16, 2, 1, warm)
        reload(a, b, c)
    elseif name == "area-reload" then
        rect(a, 3, 9, 10, 11, ink)
        rect(b, 4, 10, 8, 9, olive)
        rect(c, 5, 11, 1, 6, bright)
        line(c, 4, 14, 11, 14, shadow)
        line(c, 8, 10, 8, 18, shadow)
        rect(a, 5, 6, 6, 3, ink)
        rect(c, 6, 7, 4, 1, metal)
        reload(a, b, c)
    elseif name == "pierce-damage" then
        bolt(a, b, c)
        rect(a, 3, 3, 8, 8, ink)
        rect(b, 4, 4, 6, 6, metal)
        rect(c, 5, 5, 4, 4, bright)
        rect(a, 6, 6, 2, 2, ink)
        rect(a, 13, 13, 8, 8, ink)
        rect(b, 14, 14, 6, 6, metal)
        rect(c, 15, 15, 4, 4, bright)
        rect(a, 16, 16, 2, 2, ink)
        bolt(a, b, c)
    else
        bolt(a, b, c)
        reload(a, b, c)
    end
    sprite:newCel(outline, 1, a, Point(0, 0))
    sprite:newCel(body, 1, b, Point(0, 0))
    sprite:newCel(highlight, 1, c, Point(0, 0))
    local tag = sprite:newTag(1, 1)
    tag.name = "idle"
    sprite:saveAs(out .. "/trait-" .. name .. ".aseprite")
    sprite:close()
end
