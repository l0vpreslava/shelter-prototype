-- Manual generation only: refuses to replace existing artwork.
local out = app.params.output
assert(out and out ~="", "Pass --script-param output=<directory>")
local function color(r, g, b)
    return app.pixelColor.rgba(r, g, b, 255)
end
local P = {
    pale = color(208, 227, 233), blue = color(77, 156, 183),
    cold = color(63, 107, 125), metal = color(113, 133, 139),
    bright = color(244, 230, 194), yellow = color(232, 195, 115),
    orange = color(194, 120, 61), red = color(153, 64, 51),
    deep = color(91, 48, 41), dark = color(40, 45, 48),
    smoke = color(80, 84, 86), ash = color(116, 121, 117),
    olive = color(71, 83, 61), green = color(117, 129, 83)
}
local specs = {
    {"fx-bullet", 8, 16, 3, "fly", 0.07},
    {"fx-enemy-bullet", 8, 16, 3, "fly", 0.08},
    {"fx-bow-bolt", 8, 24, 2, "fly", 0.10},
    {"fx-grenade", 12, 12, 4, "fly", 0.11},
    {"fx-launcher-shell", 12, 16, 4, "fly", 0.09},
    {"fx-muzzle-flash", 16, 16, 4, "play", 0.06},
    {"fx-hit", 16, 16, 5, "play", 0.07},
    {"fx-explosion", 48, 48, 8, "play", 0.09},
    {"fx-flame", 24, 32, 6, "loop", 0.10},
    {"fx-laser", 16, 32, 4, "loop", 0.09}
}
local function px(image, x, y, color)
    x = math.floor(x)
    y = math.floor(y)
    if x >= 0 and y >= 0 and x < image.width and y < image.height then
        image:drawPixel(x, y, color)
    end
end
local function rect(image, x, y, w, h, color)
    for yy = y, y + h - 1 do
        for xx = x, x + w - 1 do
            px(image, xx, yy, color)
        end
    end
end
local function poly(image, points, color)
    for y = 0, image.height - 1 do
        for x = 0, image.width - 1 do
            local inside = false
            local j = #points
            for i = 1, #points do
                local a, b = points[i], points[j]
                if (a[2] > y) ~= (b[2] > y) and x < (b[1] - a[1]) * (y - a[2]) / (b[2] - a[2]) + a[1] then
                    inside = not inside
                end
                j = i
            end
            if inside then
                px(image, x, y, color)
            end
        end
    end
end
local function draw(name, frame, body, light, detail)
    local f = frame - 1
    if name == "fx-bullet" or name == "fx-enemy-bullet" then
        local c = name == "fx-bullet" and P.orange or P.red
        local core = name == "fx-bullet" and P.yellow or P.orange
        poly(body, {{4, 1}, {6, 4}, {5, 10}, {4, 14 - f}, {3, 10}, {2, 4}}, c)
        rect(light, 3, 3, 2, 6, core)
        px(light, 3, 2, P.bright)
        px(detail, 3, 11 + f, c)
    elseif name == "fx-bow-bolt" then
        poly(body, {{4, 1}, {6, 5}, {5, 7}, {5, 18}, {6, 21}, {4, 20}, {2, 22}, {3, 18}, {3, 7}, {2, 5}}, P.metal)
        rect(light, 4, 4, 1, 14, P.bright)
        rect(detail, 2 + f, 18, 4, 2, P.cold)
    elseif name == "fx-grenade" then
-- Rotate the complete grenade around the same 12×12 canvas centre.
        local base = Image(12, 12, ColorMode.RGB)
        local shine = Image(12, 12, ColorMode.RGB)
        local parts = Image(12, 12, ColorMode.RGB)
        poly(base, {{3, 3}, {8, 3}, {10, 5}, {9, 9}, {7, 10}, {3, 9}, {2, 7}, {2, 5}}, P.dark)
        rect(base, 3, 4, 6, 5, P.olive)
        rect(shine, 4, 4, 2, 4, P.green)
        rect(parts, 4, 1, 4, 2, P.metal)
        rect(parts, 4, 6, 5, 1, P.dark)
        rect(parts, 6, 3, 1, 6, P.dark)
        for y = 0, 11 do
            for x = 0, 11 do
                local tx, ty = x, y
                for turn = 1, f do
                    tx, ty = 11 - ty, tx
                end
                px(body, tx, ty, base:getPixel(x, y))
                px(light, tx, ty, shine:getPixel(x, y))
                px(detail, tx, ty, parts:getPixel(x, y))
            end
        end
    elseif name == "fx-launcher-shell" then
        poly(body, {{6, 1}, {9, 5}, {9, 10}, {8, 11}, {4, 11}, {3, 10}, {3, 5}}, P.dark)
        rect(body, 4, 5, 4, 5, P.olive)
        rect(light, 5, 3, 2, 6, P.green)
        rect(detail, 4, 9, 4, 2, P.metal)
        poly(light, {{4, 11}, {8, 11}, {7, 14 + (f % 2)}, {6, 12}, {5, 15 - f % 2}}, P.orange)
    elseif name == "fx-muzzle-flash" then
        if f < 3 then
            poly(body, {{7, 15}, {5, 12}, {2, 11}, {5, 9}, {4, 5}, {7, 7},
                {8, 1 + f}, {10, 7}, {13, 5}, {11, 10}, {14, 11}, {10, 12}, {9, 15}}, P.orange)
            poly(light, {{7, 15}, {6, 12}, {6, 10}, {8, 5 + f}, {10, 10}, {11, 12}, {9, 15}}, P.yellow)
            rect(detail, 7, 12, 2, 3, P.bright)
            px(detail, 2 + f, 4, P.yellow)
            px(detail, 13 - f, 3 + f, P.orange)
        end
    elseif name == "fx-hit" then
        local d = 2 + f
        if f < 4 then
            rect(light, 7, 7, 2, 2, P.yellow)
            for i = 0, 3 do
                local dx = ({1, -1, 1, -1})[i + 1]
                local dy = ({1, 1, -1, -1})[i + 1]
                px(body, 8 + dx * d, 8 + dy * math.floor(d / 2), P.orange)
                px(detail, 8 + dx * (d + 1), 8 + dy * math.floor(d / 2), P.yellow)
            end
        else
            px(body, 3, 11, P.orange)
            px(body, 12, 4, P.ash)
        end
    elseif name == "fx-explosion" then
        if f == 0 then
            poly(body, {{24, 17}, {26, 21}, {30, 23}, {27, 25}, {26, 30},
                {23, 27}, {19, 29}, {20, 25}, {17, 23}, {21, 21}}, P.orange)
            poly(light, {{24, 19}, {26, 23}, {28, 24}, {25, 26}, {24, 28},
                {22, 25}, {19, 24}, {22, 22}}, P.yellow)
            rect(detail, 23, 22, 3, 3, P.bright)
        elseif f <= 5 then
            local scale = ({5, 9, 14, 17, 18, 16})[f + 1]
            local c = 24
-- Uneven fire masses remain attached while spreading outward.
            poly(body, {{c - 3, c - scale}, {c + 2, c - scale + 2}, {c + 5, c - scale + 1},
                {c + 8, c - 9}, {c + scale - 4, c - 11}, {c + scale - 6, c - 4}, {c + scale, c},
                {c + scale - 4, c + 5}, {c + scale - 6, c + 10}, {c + 7, c + 10},
                {c + 3, c + scale - 2}, {c - 4, c + scale - 4}, {c - 9, c + 11},
                {c - 14, c + 12}, {c - 12, c + 5}, {c - scale, c + 2},
                {c - scale + 3, c - 4}, {c - scale + 4, c - 10}, {c - 8, c - 8}}, P.deep)
            local q = math.max(3, scale - 3)
            poly(light, {{c - 2, c - q}, {c + 3, c - q + 3}, {c + 7, c - 6}, {c + q - 2, c - 8},
                {c + q - 4, c - 2}, {c + q, c + 1}, {c + q - 5, c + 5}, {c + 6, c + 6},
                {c + 2, c + q - 3}, {c - 5, c + q - 5}, {c - 8, c + 7}, {c - q + 2, c + 4},
                {c - q + 4, c - 2}, {c - 7, c - 6}}, f >= 4 and P.red or P.orange)
            if f < 5 then
                local k = math.max(2, scale - 8)
                poly(detail, {{c - 2, c - k}, {c + 2, c - k + 2}, {c + 5, c - 3}, {c + k, c - 2},
                    {c + k - 3, c + 3}, {c + 3, c + 4}, {c + 1, c + k - 2}, {c - 4, c + k - 4},
                    {c - k, c + 2}, {c - k + 2, c - 2}, {c - 4, c - 4}}, f < 2 and P.bright or P.yellow)
                poly(detail, {{c - 10, c - 5}, {c - 7, c - 9}, {c - 5, c - 6}, {c - 6, c - 3}}, P.yellow)
                poly(detail, {{c + 7, c + 2}, {c + 11, c - 2}, {c + 13, c + 1}, {c + 10, c + 5}}, P.yellow)
            end
            if f >= 3 then
                poly(body, {{8, 19}, {10, 14}, {14, 12}, {18, 14}, {18, 18}, {15, 21}, {10, 22}}, P.smoke)
                poly(body, {{30, 12}, {33, 10}, {38, 12}, {40, 16}, {37, 19}, {32, 18}}, P.smoke)
            end
            px(detail, c - scale - 2, c - 8, P.orange)
            px(detail, c + scale + 1, c - 6, P.yellow)
            px(detail, c + scale - 2, c + 12, P.orange)
        elseif f == 6 then
-- Dissipating smoke overlaps the last fire silhouette.
            poly(body, {{9, 21}, {10, 16}, {14, 13}, {19, 14}, {21, 11}, {27, 11},
                {30, 14}, {35, 12}, {39, 15}, {39, 20}, {36, 23}, {38, 27},
                {35, 31}, {29, 30}, {26, 34}, {21, 32}, {17, 33}, {14, 29}, {10, 29}}, P.dark)
            poly(light, {{12, 20}, {13, 16}, {18, 16}, {20, 18}, {18, 22}, {14, 23}}, P.smoke)
            poly(light, {{23, 16}, {27, 14}, {31, 16}, {32, 20}, {28, 22}, {24, 21}}, P.smoke)
            poly(light, {{30, 23}, {35, 22}, {37, 25}, {34, 29}, {30, 28}}, P.smoke)
            px(detail, 18, 30, P.orange)
            px(detail, 30, 32, P.red)
        else
            px(detail, 17, 23, P.deep)
            px(detail, 30, 18, P.smoke)
            px(detail, 26, 31, P.red)
        end
    elseif name == "fx-flame" then
        local left = ({7, 6, 5, 6, 8, 8})[f + 1]
        local middle = ({4, 5, 7, 9, 7, 5})[f + 1]
        local right = ({10, 8, 6, 8, 11, 12})[f + 1]
        poly(body, {{8, 30}, {5, 26}, {6, 21}, {3, 18}, {left, 13}, {left, 7},
            {11, 12}, {14, middle}, {16, 12}, {19, right}, {18, 18}, {21, 22}, {19, 27}, {16, 30}}, P.red)
        poly(light, {{9, 29}, {7, 25}, {9, 19}, {11, 14 + f % 2}, {13, 18},
            {16, 13 + (f + 1) % 3}, {16, 20}, {18, 24}, {16, 29}}, P.orange)
        poly(detail, {{10, 28}, {10, 24}, {12, 20 + f % 3}, {14, 23}, {15, 28}}, P.yellow)
        if f >= 2 and f <= 4 then
            px(light, 15 + f % 2, middle - 3, P.orange)
            px(detail, 16, middle - 4, P.yellow)
        end
    elseif name == "fx-laser" then
        rect(body, 5, 1, 6, 30, P.cold)
        rect(light, 7, 1, 2, 30, P.bright)
        for y = 2, 29, 6 do
            px(detail, 4 + (f % 2), y + f, P.blue)
            px(detail, 11 - (f % 2), y + 3, P.blue)
        end
    end
end
for _, spec in ipairs(specs) do
    local path = out .."/" .. spec[1] ..".aseprite"
    local existing = io.open(path, "rb")
    if existing then
        existing:close()
        error("Refusing to overwrite " .. path)
    end
end

for _, s in ipairs(specs) do
    local path = out.."/"..s[1]..".aseprite"
    local sprite = Sprite(s[2], s[3], ColorMode.RGB)
    local body = sprite.layers[1]
    local light = sprite:newLayer()
    local detail = sprite:newLayer()
    if s[1] == "fx-explosion" then
        body.name ="Smoke and outline"
        light.name ="Fire"
        detail.name ="Core and embers"
    elseif s[1] == "fx-flame" or s[1] == "fx-muzzle-flash" then
        body.name ="Outer fire"
        light.name ="Fire"
        detail.name ="Core and sparks"
    else
        body.name ="Body"
        light.name ="Highlight"
        detail.name ="Trail and details"
    end
    for i = 1, s[4] do
        if i > 1 then
            sprite:newEmptyFrame(i)
        end
        local a = Image(s[2], s[3], ColorMode.RGB)
        local b = Image(s[2], s[3], ColorMode.RGB)
        local c = Image(s[2], s[3], ColorMode.RGB)
        draw(s[1], i, a, b, c)
        sprite:newCel(body, i, a, Point(0, 0))
        sprite:newCel(light, i, b, Point(0, 0))
        sprite:newCel(detail, i, c, Point(0, 0))
        sprite.frames[i].duration = s[6]
    end
    local tag = sprite:newTag(1, s[4])
    tag.name = s[5]
    tag.aniDir = AniDir.FORWARD
    sprite:saveAs(path)
    sprite:close()
end
