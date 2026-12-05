package org.l0vpre.shelter;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.IntArray;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.LinkedHashMap;
import java.util.Map;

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

    public TextureRegion frameAt(String tag, long elapsedMillis) {
        return frames[metadata.frameIndexAt(tag, elapsedMillis)];
    }

    public boolean hasTag(String tag) {
        return metadata.hasTag(tag);
    }

    public long duration(String tag) {
        return metadata.duration(tag);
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

        Map<String, int[]> animations = new LinkedHashMap<>();
        JsonValue tags = meta.get("frameTags");
        if (tags != null) {
            for (JsonValue tag : tags) {
                String name = tag.getString("name");
                int from = tag.getInt("from");
                int to = tag.getInt("to");
                String direction = tag.getString("direction");
                if (from < 0 || to < from || to >= frames.length) {
                    throw new IllegalArgumentException("Invalid tag range: " + name);
                }
                if (animations.containsKey(name)) {
                    throw new IllegalArgumentException("Duplicate tag: " + name);
                }
                animations.put(name, frameOrder(from, to, direction));
            }
        }
        boolean explicitIdle = animations.containsKey("idle");
        animations.putIfAbsent("idle", frameOrder(0, frames.length - 1, "forward"));
        return new Metadata(width, height, frames, animations, explicitIdle);
    }

    private static int[] frameOrder(int from, int to, String direction) {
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
        return order.toArray();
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
        final Map<String, int[]> animations;
        final boolean explicitIdle;

        Metadata(int width, int height, Frame[] frames, Map<String, int[]> animations, boolean explicitIdle) {
            this.width = width;
            this.height = height;
            this.frames = frames;
            this.animations = animations;
            this.explicitIdle = explicitIdle;
            this.order = animations.get("idle");
            this.cycleDuration = duration("idle");
        }

        boolean hasTag(String tag) {
            return animations.containsKey(tag) && (!tag.equals("idle") || explicitIdle);
        }

        long duration(String tag) {
            int[] sequence = animations.getOrDefault(tag, order == null ? animations.get("idle") : order);
            long duration = 0;
            for (int index : sequence) {
                duration += frames[index].duration;
            }
            return duration;
        }

        int frameIndexAt(long elapsedMillis) {
            return frameIndexAt("idle", elapsedMillis);
        }

        int frameIndexAt(String tag, long elapsedMillis) {
            int[] sequence = animations.getOrDefault(tag, order);
            long remaining = Math.max(0, elapsedMillis) % duration(tag);
            for (int index : sequence) {
                if (remaining < frames[index].duration) {
                    return index;
                }
                remaining -= frames[index].duration;
            }
            return sequence[0];
        }
    }
}
