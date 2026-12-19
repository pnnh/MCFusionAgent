package pnnh.mcfusionagent.query;

import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import net.minecraft.core.HolderLookup;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import pnnh.mcfusionagent.rpc.ErrorCodes;
import pnnh.mcfusionagent.rpc.RpcException;

/**
 * Dispatches game-state access onto the client main thread or the dedicated server thread.
 */
public final class GameThreads {
    public static final long DEFAULT_TIMEOUT_MS = 10_000L;
    private static final String CLIENT_THREAD = "pnnh.mcfusionagent.client.ClientGameThread";

    private GameThreads() {}

    public static boolean isClientDist() {
        try {
            return FMLEnvironment.dist == Dist.CLIENT;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isAvailable() {
        if (!GameRuntime.available()) {
            return false;
        }
        try {
            if (isClientDist()) {
                return GameRuntime.clientAvailable()
                        && (Boolean) Class.forName(CLIENT_THREAD).getMethod("isAvailable").invoke(null);
            }
            return GameRuntime.serverAvailable() && ServerLifecycleHooks.getCurrentServer() != null;
        } catch (Throwable t) {
            return false;
        }
    }

    public static <T> T call(Supplier<T> work) {
        return call(work, DEFAULT_TIMEOUT_MS);
    }

    @SuppressWarnings("unchecked")
    public static <T> T call(Supplier<T> work, long timeoutMs) {
        if (!GameRuntime.available()) {
            throw new RpcException(ErrorCodes.GAME_NOT_READY, "game runtime not available");
        }
        if (isClientDist()) {
            try {
                return (T) Class.forName(CLIENT_THREAD)
                        .getMethod("call", Supplier.class, long.class)
                        .invoke(null, work, timeoutMs);
            } catch (InvocationTargetException e) {
                throw unwrap(e.getCause() == null ? e : e.getCause());
            } catch (RpcException e) {
                throw e;
            } catch (Throwable t) {
                throw unwrap(t);
            }
        }
        return callServer(work, timeoutMs);
    }

    public static RecipeManager recipeManagerOrNull() {
        if (!GameRuntime.available()) {
            return null;
        }
        if (isClientDist()) {
            try {
                return (RecipeManager) Class.forName(CLIENT_THREAD).getMethod("recipeManagerOrNull").invoke(null);
            } catch (Throwable t) {
                return null;
            }
        }
        try {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server == null) {
                return null;
            }
            return server.getRecipeManager();
        } catch (Throwable t) {
            return null;
        }
    }

    public static HolderLookup.Provider registriesOrNull() {
        if (!GameRuntime.available()) {
            return null;
        }
        if (isClientDist()) {
            try {
                return (HolderLookup.Provider) Class.forName(CLIENT_THREAD).getMethod("registriesOrNull").invoke(null);
            } catch (Throwable t) {
                return null;
            }
        }
        try {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server == null) {
                return null;
            }
            return server.registryAccess();
        } catch (Throwable t) {
            return null;
        }
    }

    private static <T> T callServer(Supplier<T> work, long timeoutMs) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            throw new RpcException(ErrorCodes.GAME_NOT_READY, "dedicated server not available");
        }
        if (server.isSameThread()) {
            return work.get();
        }
        CompletableFuture<T> future = new CompletableFuture<>();
        server.execute(() -> {
            try {
                future.complete(work.get());
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        });
        try {
            return future.get(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            throw new RpcException(ErrorCodes.INTERNAL, "server query timed out");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RpcException(ErrorCodes.INTERNAL, "server query interrupted");
        } catch (ExecutionException e) {
            throw unwrap(e.getCause() == null ? e : e.getCause());
        }
    }

    private static RpcException unwrap(Throwable cause) {
        if (cause instanceof RpcException rpc) {
            return rpc;
        }
        if (cause instanceof InvocationTargetException ite && ite.getCause() != null) {
            return unwrap(ite.getCause());
        }
        return new RpcException(
                ErrorCodes.INTERNAL,
                cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage());
    }
}
