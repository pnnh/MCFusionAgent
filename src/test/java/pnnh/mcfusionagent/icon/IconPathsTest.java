package pnnh.mcfusionagent.icon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class IconPathsTest {
    @Test
    void publicPathAndRoundTrip() {
        assertEquals("/iconscache/minecraft/diamond.png", IconPaths.publicPath("minecraft:diamond"));
        assertEquals(
                "http://127.0.0.1:25610/iconscache/minecraft/diamond.png",
                IconPaths.absoluteUrl("http://127.0.0.1:25610", "minecraft:diamond"));
        assertEquals(
                "minecraft:diamond",
                IconPaths.itemIdFromRequestPath("/iconscache/minecraft/diamond.png").orElseThrow());
        assertEquals(
                "minecraft:diamond",
                IconPaths.itemIdFromRequestPath("/iconscache/minecraft/diamond.png?token=abc").orElseThrow());
    }

    @Test
    void rejectsTraversal() {
        assertTrue(IconPaths.itemIdFromRequestPath("/iconscache/../etc/passwd.png").isEmpty());
        assertTrue(IconPaths.itemIdFromRequestPath("/iconscache/minecraft/../../x.png").isEmpty());
        assertTrue(IconPaths.itemIdFromRequestPath("/other/minecraft/diamond.png").isEmpty());
    }
}
