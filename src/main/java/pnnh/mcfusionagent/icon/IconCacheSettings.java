package pnnh.mcfusionagent.icon;

/**
 * Disk LRU limits for item icon PNG cache.
 */
public record IconCacheSettings(
        boolean enabled,
        int maxFiles,
        long maxBytes,
        int sizePx) {

    public static final int DEFAULT_MAX_FILES = 2000;
    public static final long DEFAULT_MAX_BYTES = 128L * 1024L * 1024L;
    public static final int DEFAULT_SIZE_PX = 64;

    public static IconCacheSettings defaults() {
        return new IconCacheSettings(true, DEFAULT_MAX_FILES, DEFAULT_MAX_BYTES, DEFAULT_SIZE_PX);
    }

    public IconCacheSettings normalized() {
        int files = Math.max(1, maxFiles);
        long bytes = Math.max(1024L, maxBytes);
        int px = Math.min(256, Math.max(16, sizePx));
        return new IconCacheSettings(enabled, files, bytes, px);
    }
}
