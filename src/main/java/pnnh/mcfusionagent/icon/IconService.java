package pnnh.mcfusionagent.icon;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import pnnh.mcfusionagent.compat.jei.JeiAccess;
import pnnh.mcfusionagent.compat.jei.JeiFacade;
import pnnh.mcfusionagent.rpc.ErrorCodes;
import pnnh.mcfusionagent.rpc.RpcException;

/**
 * Lazy icon PNG generation + disk LRU. Client-only rendering.
 */
public final class IconService {
    private static final Logger LOGGER = LoggerFactory.getLogger(IconService.class);

    private static final Object LOCK = new Object();
    private static IconCacheSettings settings = IconCacheSettings.defaults();
    private static IconLruCache cache;
    private static Path cacheRootOverride;

    private IconService() {}

    public static void configure(IconCacheSettings newSettings, Path cacheRoot) {
        synchronized (LOCK) {
            settings = (newSettings == null ? IconCacheSettings.defaults() : newSettings).normalized();
            cacheRootOverride = cacheRoot;
            cache = null;
        }
    }

    public static void shutdown() {
        synchronized (LOCK) {
            cache = null;
        }
    }

    public static IconCacheSettings settings() {
        synchronized (LOCK) {
            return settings;
        }
    }

    public static boolean isAvailable() {
        return settings().enabled() && isClientDist();
    }

    /** Reflective so unit tests without FML do not hang / CNFE on class init. */
    private static boolean isClientDist() {
        try {
            Class<?> env = Class.forName("net.neoforged.fml.loading.FMLEnvironment");
            Object dist = env.getField("dist").get(null);
            return dist != null && "CLIENT".equals(dist.toString());
        } catch (Throwable t) {
            return false;
        }
    }

    public static Optional<String> iconUrl(String baseUrl, String itemId) {
        if (!settings().enabled() || baseUrl == null || baseUrl.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(IconPaths.absoluteUrl(baseUrl, itemId));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /**
     * Return cached or freshly rendered PNG bytes for the item id.
     */
    public static byte[] getPng(String itemId) {
        if (!settings().enabled()) {
            throw new RpcException(ErrorCodes.NOT_IMPLEMENTED, "item icons disabled in config");
        }
        if (!isClientDist()) {
            throw new RpcException(
                    ErrorCodes.JEI_UNAVAILABLE,
                    "item icons require the Minecraft client (OpenGL); use the client bridge port");
        }
        IconPaths.parseItemId(itemId)
                .orElseThrow(() -> new RpcException(ErrorCodes.ITEM_NOT_FOUND, "invalid item id: " + itemId));

        try {
            IconLruCache lru = cache();
            byte[] hit = lru.getIfPresent(itemId);
            if (hit != null) {
                return hit;
            }
        } catch (IOException e) {
            LOGGER.warn("icon cache read failed for {}: {}", itemId, e.toString());
        }

        ItemStack stack = resolveStack(itemId);
        int size = settings().sizePx();
        byte[] png = JeiAccess.onClient(() -> renderPngReflect(stack, size));
        try {
            cache().put(itemId, png);
        } catch (IOException e) {
            LOGGER.warn("icon cache write failed for {}: {}", itemId, e.toString());
        }
        return png;
    }

    private static byte[] renderPngReflect(ItemStack stack, int size) {
        try {
            Class<?> cl = Class.forName("pnnh.mcfusionagent.client.ItemIconRenderer");
            return (byte[]) cl.getMethod("renderPng", ItemStack.class, int.class).invoke(null, stack, size);
        } catch (RpcException e) {
            throw e;
        } catch (ReflectiveOperationException e) {
            Throwable c = e.getCause() == null ? e : e.getCause();
            if (c instanceof RpcException rpc) {
                throw rpc;
            }
            throw new RpcException(
                    ErrorCodes.INTERNAL,
                    c.getMessage() == null ? c.getClass().getSimpleName() : c.getMessage());
        }
    }

    private static ItemStack resolveStack(String itemId) {
        if (JeiFacade.isRuntimeReady()) {
            try {
                ItemStack fromJei = JeiAccess.call(runtime ->
                        pnnh.mcfusionagent.compat.jei.JeiItemQueries.findInJei(runtime, itemId));
                if (!fromJei.isEmpty()) {
                    return fromJei;
                }
            } catch (RpcException ignored) {
                // fall through to registry
            }
        }
        ResourceLocation loc = ResourceLocation.parse(itemId);
        Item item = BuiltInRegistries.ITEM.getOptional(loc)
                .orElseThrow(() -> new RpcException(ErrorCodes.ITEM_NOT_FOUND, "unknown item id: " + itemId));
        ItemStack stack = item.getDefaultInstance();
        if (stack.isEmpty()) {
            throw new RpcException(ErrorCodes.ITEM_NOT_FOUND, "empty default stack: " + itemId);
        }
        return stack;
    }

    private static IconLruCache cache() throws IOException {
        synchronized (LOCK) {
            if (cache == null) {
                Path root = cacheRootOverride;
                if (root == null) {
                    root = defaultCacheRoot();
                }
                cache = new IconLruCache(root, settings.maxFiles(), settings.maxBytes());
            }
            return cache;
        }
    }

    private static Path defaultCacheRoot() {
        if (isClientDist()) {
            try {
                Class<?> mcCl = Class.forName("net.minecraft.client.Minecraft");
                Object mc = mcCl.getMethod("getInstance").invoke(null);
                if (mc != null) {
                    Object gameDir = mcCl.getField("gameDirectory").get(mc);
                    if (gameDir instanceof java.io.File file) {
                        return file.toPath().resolve("mcfusionagent").resolve("icon-cache");
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return Path.of(System.getProperty("user.home"), ".mcfusionagent", "icon-cache");
    }
}
