package pnnh.mcfusionagent.icon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class IconLruCacheTest {
    @TempDir
    Path temp;

    @Test
    void evictsByFileCount() throws Exception {
        IconLruCache cache = new IconLruCache(temp, 2, 10_000_000L);
        cache.put("minecraft:a", "one".getBytes(StandardCharsets.UTF_8));
        cache.put("minecraft:b", "two".getBytes(StandardCharsets.UTF_8));
        cache.put("minecraft:c", "three".getBytes(StandardCharsets.UTF_8));
        assertEquals(2, cache.fileCount());
        assertNull(cache.getIfPresent("minecraft:a"));
        assertNotNull(cache.getIfPresent("minecraft:b"));
        assertNotNull(cache.getIfPresent("minecraft:c"));
    }

    @Test
    void getTouchesLruOrder() throws Exception {
        IconLruCache cache = new IconLruCache(temp, 2, 10_000_000L);
        cache.put("minecraft:a", "one".getBytes(StandardCharsets.UTF_8));
        cache.put("minecraft:b", "two".getBytes(StandardCharsets.UTF_8));
        assertNotNull(cache.getIfPresent("minecraft:a")); // touch a → b is eldest
        cache.put("minecraft:c", "three".getBytes(StandardCharsets.UTF_8));
        assertNull(cache.getIfPresent("minecraft:b"));
        assertNotNull(cache.getIfPresent("minecraft:a"));
        assertNotNull(cache.getIfPresent("minecraft:c"));
    }
}
