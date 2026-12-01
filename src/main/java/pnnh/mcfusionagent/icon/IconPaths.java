package pnnh.mcfusionagent.icon;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Maps item registry ids ↔ {@code /iconscache/{namespace}/{path}.png} URL paths.
 * Pure string helpers (no Minecraft types) so unit tests stay classpath-light.
 */
public final class IconPaths {
    public static final String ROOT = "/iconscache";

    /** Minecraft resource location-ish: namespace:path (path may contain /). */
    private static final Pattern ITEM_ID = Pattern.compile("^[a-z0-9_.-]+:[a-z0-9_./-]+$");

    private IconPaths() {}

    /** Absolute or relative public URL path for an item id. */
    public static String publicPath(String itemId) {
        String id = parseItemId(itemId)
                .orElseThrow(() -> new IllegalArgumentException("invalid item id: " + itemId));
        int colon = id.indexOf(':');
        return ROOT + "/" + id.substring(0, colon) + "/" + id.substring(colon + 1) + ".png";
    }

    public static String absoluteUrl(String baseUrl, String itemId) {
        String base = baseUrl == null ? "" : baseUrl.replaceAll("/$", "");
        return base + publicPath(itemId);
    }

    /**
     * Parse request path like {@code /iconscache/minecraft/diamond.png} → {@code minecraft:diamond}.
     */
    public static Optional<String> itemIdFromRequestPath(String requestPath) {
        if (requestPath == null || requestPath.isBlank()) {
            return Optional.empty();
        }
        String path = requestPath.trim();
        int q = path.indexOf('?');
        if (q >= 0) {
            path = path.substring(0, q);
        }
        if (!path.startsWith(ROOT + "/")) {
            return Optional.empty();
        }
        String rest = path.substring((ROOT + "/").length());
        if (rest.contains("..") || rest.contains("\\")) {
            return Optional.empty();
        }
        int slash = rest.indexOf('/');
        if (slash <= 0 || slash >= rest.length() - 1) {
            return Optional.empty();
        }
        String ns = rest.substring(0, slash);
        String file = rest.substring(slash + 1);
        if (!file.toLowerCase(Locale.ROOT).endsWith(".png")) {
            return Optional.empty();
        }
        String name = file.substring(0, file.length() - 4);
        if (ns.isBlank() || name.isBlank() || name.contains(":")) {
            return Optional.empty();
        }
        return parseItemId(ns + ":" + name);
    }

    public static Optional<String> parseItemId(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return Optional.empty();
        }
        String id = itemId.trim();
        if (id.contains("..") || !ITEM_ID.matcher(id).matches()) {
            return Optional.empty();
        }
        return Optional.of(id);
    }

    /** Relative file under the cache root: {@code namespace/path.png}. */
    public static String relativeFile(String itemId) {
        String id = parseItemId(itemId)
                .orElseThrow(() -> new IllegalArgumentException("invalid item id: " + itemId));
        int colon = id.indexOf(':');
        return id.substring(0, colon) + "/" + id.substring(colon + 1) + ".png";
    }
}
