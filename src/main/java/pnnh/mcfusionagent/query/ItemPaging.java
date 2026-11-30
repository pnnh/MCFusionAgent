package pnnh.mcfusionagent.query;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Minecraft-free paging / id-filter helpers (safe for plain unit tests).
 */
public final class ItemPaging {
    public static final int DEFAULT_PAGE_SIZE = 64;
    public static final int MAX_PAGE_SIZE = 256;

    private ItemPaging() {}

    public static int clampPageSize(int pageSize) {
        if (pageSize <= 0) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }

    public static List<String> filterIds(List<String> ids, String query, String namespace) {
        List<String> out = new ArrayList<>();
        for (String id : ids) {
            if (id == null || id.isBlank() || id.indexOf(':') <= 0) {
                continue;
            }
            int colon = id.indexOf(':');
            String ns = id.substring(0, colon);
            String path = id.substring(colon + 1);
            if (namespace != null && !namespace.isBlank() && !namespace.equals(ns)) {
                continue;
            }
            if (query != null && !query.isBlank()) {
                String q = query.toLowerCase(Locale.ROOT);
                if (!id.toLowerCase(Locale.ROOT).contains(q) && !path.toLowerCase(Locale.ROOT).contains(q)) {
                    continue;
                }
            }
            out.add(id);
        }
        return out;
    }
}
