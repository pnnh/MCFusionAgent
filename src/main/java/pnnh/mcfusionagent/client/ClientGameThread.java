package pnnh.mcfusionagent.client;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import pnnh.mcfusionagent.rpc.ErrorCodes;
import pnnh.mcfusionagent.rpc.RpcException;

/**
 * Client main-thread dispatch. Loaded reflectively so dedicated servers never touch Minecraft client classes.
 */
@OnlyIn(Dist.CLIENT)
public final class ClientGameThread {
    private ClientGameThread() {}

    public static boolean isAvailable() {
        try {
            return Minecraft.getInstance() != null;
        } catch (Throwable t) {
            return false;
        }
    }

    public static <T> T call(Supplier<T> work, long timeoutMs) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            throw new RpcException(ErrorCodes.GAME_NOT_READY, "Minecraft client not available");
        }
        if (mc.isSameThread()) {
            return work.get();
        }
        CompletableFuture<T> future = new CompletableFuture<>();
        mc.execute(() -> {
            try {
                future.complete(work.get());
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        });
        try {
            return future.get(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            throw new RpcException(ErrorCodes.INTERNAL, "client query timed out");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RpcException(ErrorCodes.INTERNAL, "client query interrupted");
        } catch (ExecutionException e) {
            throw unwrap(e);
        }
    }

    public static RecipeManager recipeManagerOrNull() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.level == null) {
                return null;
            }
            ClientPacketListener connection = mc.getConnection();
            if (connection == null) {
                return null;
            }
            return connection.getRecipeManager();
        } catch (Throwable t) {
            return null;
        }
    }

    public static HolderLookup.Provider registriesOrNull() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.level == null) {
                return null;
            }
            return mc.level.registryAccess();
        } catch (Throwable t) {
            return null;
        }
    }

    private static RpcException unwrap(ExecutionException e) {
        Throwable cause = e.getCause() == null ? e : e.getCause();
        if (cause instanceof RpcException rpc) {
            return rpc;
        }
        return new RpcException(
                ErrorCodes.INTERNAL,
                cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage());
    }
}
