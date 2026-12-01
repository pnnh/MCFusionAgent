package pnnh.mcfusionagent.icon;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Disk-backed LRU for icon PNGs (max file count + total bytes).
 */
public final class IconLruCache {
    private final Path root;
    private final int maxFiles;
    private final long maxBytes;
    private final Object lock = new Object();
    /** Access order: eldest = least recently used. */
    private final LinkedHashMap<String, Long> order = new LinkedHashMap<>(16, 0.75f, true);
    private long totalBytes;

    public IconLruCache(Path root, int maxFiles, long maxBytes) throws IOException {
        this.root = root;
        this.maxFiles = Math.max(1, maxFiles);
        this.maxBytes = Math.max(1024L, maxBytes);
        Files.createDirectories(root);
        rebuildIndex();
    }

    public Path root() {
        return root;
    }

    public byte[] getIfPresent(String itemId) throws IOException {
        String rel = IconPaths.relativeFile(itemId);
        synchronized (lock) {
            Path file = root.resolve(rel).normalize();
            if (!file.startsWith(root) || !Files.isRegularFile(file)) {
                return null;
            }
            byte[] data = Files.readAllBytes(file);
            order.get(rel); // touch
            order.put(rel, (long) data.length);
            return data;
        }
    }

    public void put(String itemId, byte[] png) throws IOException {
        if (png == null || png.length == 0) {
            return;
        }
        String rel = IconPaths.relativeFile(itemId);
        Path file = root.resolve(rel).normalize();
        if (!file.startsWith(root)) {
            throw new IOException("cache path escape: " + rel);
        }
        synchronized (lock) {
            Files.createDirectories(file.getParent());
            Long old = order.get(rel);
            if (old != null) {
                totalBytes -= old;
            }
            Files.write(file, png, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            order.put(rel, (long) png.length);
            totalBytes += png.length;
            evictWhileOverLimit();
        }
    }

    public int fileCount() {
        synchronized (lock) {
            return order.size();
        }
    }

    public long totalBytes() {
        synchronized (lock) {
            return totalBytes;
        }
    }

    private void evictWhileOverLimit() throws IOException {
        Iterator<Map.Entry<String, Long>> it = order.entrySet().iterator();
        while ((order.size() > maxFiles || totalBytes > maxBytes) && it.hasNext()) {
            Map.Entry<String, Long> eldest = it.next();
            Path file = root.resolve(eldest.getKey()).normalize();
            it.remove();
            totalBytes -= eldest.getValue();
            if (totalBytes < 0) {
                totalBytes = 0;
            }
            try {
                Files.deleteIfExists(file);
            } catch (IOException ignored) {
                // best-effort eviction
            }
        }
    }

    private void rebuildIndex() throws IOException {
        order.clear();
        totalBytes = 0;
        if (!Files.isDirectory(root)) {
            return;
        }
        try (var stream = Files.walk(root)) {
            stream.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().toLowerCase().endsWith(".png"))
                    .sorted(Comparator.comparingLong(p -> {
                        try {
                            return Files.getLastModifiedTime(p).toMillis();
                        } catch (IOException e) {
                            return 0L;
                        }
                    }))
                    .forEach(p -> {
                        Path rel = root.relativize(p.normalize());
                        String key = rel.toString().replace('\\', '/');
                        try {
                            long size = Files.size(p);
                            order.put(key, size);
                            totalBytes += size;
                        } catch (IOException ignored) {
                        }
                    });
        }
        synchronized (lock) {
            evictWhileOverLimit();
        }
    }
}
