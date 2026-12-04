-- Одно редактируемое пробное изображение, без игровых персонажей.
local sprite = Sprite(16, 16, ColorMode.RGB)
local layer = sprite.layers[1]
layer.name = "Placeholder"

local function makeImage(body)
    local image = Image(16, 16, ColorMode.RGB)
    local border = app.pixelColor.rgba(24, 66, 68, 255)

    for y = 1, 14 do
        for x = 1, 14 do
            if x == 1 or x == 14 or y == 1 or y == 14 then
                image:drawPixel(x, y, border)
            else
                image:drawPixel(x, y, body)
            end
        end
    end

    return image
end

sprite:newCel(layer, 1, makeImage(app.pixelColor.rgba(76, 196, 186, 255)), Point(0, 0))
local second = sprite:newEmptyFrame(2)
sprite:newCel(layer, second, makeImage(app.pixelColor.rgba(144, 226, 213, 255)), Point(0, 0))
sprite.frames[1].duration = 0.18
sprite.frames[2].duration = 0.42

local idle = sprite:newTag(1, 2)
idle.name = "idle"
idle.aniDir = AniDir.FORWARD

sprite:saveAs(app.params.output)
