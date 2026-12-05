package org.l0vpre.shelter;

import com.badlogic.gdx.utils.JsonReader;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

public class SpriteSheetTest {
    private static final String SHEET = """
            {
              "frames": [
                {"frame":{"x":0,"y":0,"w":16,"h":16},"duration":180},
                {"frame":{"x":16,"y":0,"w":16,"h":16},"duration":420},
                {"frame":{"x":32,"y":0,"w":16,"h":16},"duration":100}
              ],
              "meta": {
                "size":{"w":48,"h":16},
                "frameTags":[{"name":"idle","from":0,"to":2,"direction":"%s"}]
              }
            }
            """;

    @Test
    public void usesActualFrameDurations() {
        SpriteSheet.Metadata clip = parse("forward");

        assertEquals(0, clip.frameIndexAt(179));
        assertEquals(1, clip.frameIndexAt(180));
        assertEquals(1, clip.frameIndexAt(599));
        assertEquals(2, clip.frameIndexAt(600));
        assertEquals(0, clip.frameIndexAt(700));
    }

    @Test
    public void usesTagDirectionWithoutRepeatingEndpoints() {
        assertArrayEquals(new int[]{2, 1, 0}, parse("reverse").order);
        assertArrayEquals(new int[]{0, 1, 2, 1}, parse("pingpong").order);
        assertArrayEquals(new int[]{2, 1, 0, 1}, parse("pingpong_reverse").order);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsFrameOutsideTexture() {
        String invalid = SHEET.formatted("forward").replace("\"w\":48", "\"w\":20");

        SpriteSheet.parse(new JsonReader().parse(invalid));
    }

    @Test
    public void namedTagsUseTheirOwnDirectionAndFallbackToIdle() {
        String json = SHEET.formatted("forward").replace(
                "{\"name\":\"idle\",\"from\":0,\"to\":2,\"direction\":\"forward\"}",
                "{\"name\":\"idle\",\"from\":0,\"to\":0,\"direction\":\"forward\"},"
                        + "{\"name\":\"shoot\",\"from\":1,\"to\":2,\"direction\":\"reverse\"}");
        SpriteSheet.Metadata metadata = SpriteSheet.parse(new JsonReader().parse(json));
        assertEquals(true, metadata.hasTag("shoot"));
        assertEquals(false, metadata.hasTag("missing"));
        assertEquals(2, metadata.frameIndexAt("shoot", 0));
        assertEquals(1, metadata.frameIndexAt("shoot", 100));
        assertEquals(2, metadata.frameIndexAt("shoot", 520));
        assertEquals(520, metadata.duration("shoot"));
        assertEquals(0, metadata.frameIndexAt("missing", 999));
    }

    private SpriteSheet.Metadata parse(String direction) {
        return SpriteSheet.parse(new JsonReader().parse(SHEET.formatted(direction)));
    }
}
