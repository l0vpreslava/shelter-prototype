package org.l0vpre.shelter;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.IntArray;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

public class SpriteSheet {
    private final Texture texture;
    private final TextureRegion[] frames;
    private final Metadata metadata;

    public SpriteSheet(FileHandle png, FileHandle json) {
        metadata = parse(new JsonReader().parse(json));
        texture = new Texture(png);

        try {
            if (texture.getWidth() != metadata.width || texture.getHeight() != metadata.height) {
                throw new IllegalArgumentException("PNG and JSON sizes do not match");
            }

            texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            frames = new TextureRegion[metadata.frames.length];

            for (int i = 0; i < frames.length; i++) {
                Frame frame = metadata.frames[i];
                frames[i] = new TextureRegion(texture, frame.x, frame.y, frame.width, frame.height);
            }
        } catch (RuntimeException exception) {
            texture.dispose();
            throw exception;
        }
    }

    public TextureRegion frameAt(long elapsedMillis) {
        return frames[metadata.frameIndexAt(elapsedMillis)];
    }

    public void dispose() {
        texture.dispose();
    }

    static Metadata parse(JsonValue json) {
        JsonValue meta = json.get("meta");
        JsonValue size = meta.get("size");
        int width = size.getInt("w");
        int height = size.getInt("h");
        JsonValue frameList = json.get("frames");

        if (width <= 0 || height <= 0 || !frameList.isArray() || frameList.size == 0) {
            throw new IllegalArgumentException("Invalid sprite sheet metadata");
        }

        Frame[] frames = new Frame[frameList.size];

        for (int i = 0; i < frames.length; i++) {
            JsonValue entry = frameList.get(i);
            JsonValue rectangle = entry.get("frame");
            Frame frame = new Frame(rectangle.getInt("x"), rectangle.getInt("y"),
                    rectangle.getInt("w"), rectangle.getInt("h"), entry.getInt("duration"));

            if (entry.getBoolean("rotated", false) || entry.getBoolean("trimmed", false)
                    || frame.x < 0 || frame.y < 0 || frame.width <= 0 || frame.height <= 0
                    || frame.x > width - frame.width || frame.y > height - frame.height
                    || frame.duration <= 0) {
                throw new IllegalArgumentException("Invalid frame: " + i);
            }

            frames[i] = frame;
        }

        // Если idle отсутствует, воспроизводим полную последовательность кадров.
        int from = 0;
        int to = frames.length - 1;
        String direction = "forward";
        JsonValue tags = meta.get("frameTags");

        if (tags != null) {
            for (JsonValue tag : tags) {
                if ("idle".equals(tag.getString("name"))) {
                    from = tag.getInt("from");
                    to = tag.getInt("to");
                    direction = tag.getString("direction");
                    break;
                }
            }
        }

        if (from < 0 || to < from || to >= frames.length) {
            throw new IllegalArgumentException("Invalid idle tag range");
        }

        boolean reverse = direction.equals("reverse") || direction.equals("pingpong_reverse");
        boolean pingpong = direction.equals("pingpong") || direction.equals("pingpong_reverse");

        if (!reverse && !pingpong && !direction.equals("forward")) {
            throw new IllegalArgumentException("Unknown animation direction: " + direction);
        }

        IntArray order = new IntArray();
        int start = reverse ? to : from;
        int end = reverse ? from : to;
        int step = reverse ? -1 : 1;

        for (int i = start; ; i += step) {
            order.add(i);
            if (i == end) {
                break;
            }
        }

        if (pingpong && start != end) {
            for (int i = end - step; i != start; i -= step) {
                order.add(i);
            }
        }

        return new Metadata(width, height, frames, order.toArray());
    }

    private static class Frame {
        final int x;
        final int y;
        final int width;
        final int height;
        final int duration;

        Frame(int x, int y, int width, int height, int duration) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.duration = duration;
        }
    }

    static class Metadata {
        final int width;
        final int height;
        final Frame[] frames;
        final int[] order;
        final long cycleDuration;

        Metadata(int width, int height, Frame[] frames, int[] order) {
            this.width = width;
            this.height = height;
            this.frames = frames;
            this.order = order;

            long duration = 0;
            for (int index : order) {
                duration += frames[index].duration;
            }
            cycleDuration = duration;
        }

        int frameIndexAt(long elapsedMillis) {
            long remaining = Math.max(0, elapsedMillis) % cycleDuration;

            for (int index : order) {
                if (remaining < frames[index].duration) {
                    return index;
                }
                remaining -= frames[index].duration;
            }

            return order[0];
        }
    }
}
