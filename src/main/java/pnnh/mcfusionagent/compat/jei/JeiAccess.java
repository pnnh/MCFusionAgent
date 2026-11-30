package pnnh.mcfusionagent.compat.jei;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;
import java.util.function.Supplier;

import mezz.jei.api.runtime.IJeiRuntime;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

import pnnh.mcfusionagent.compat.ModPresence;
import pnnh.mcfusionagent.rpc.ErrorCodes;
import pnnh.mcfusionagent.rpc.RpcException;

/**
 * Holds JEI runtime and runs work on the client main thread.
 */
public final class JeiAccess {
    private static volatile IJeiRuntime runtime;

    private JeiAccess() {}

    static void setRuntime(IJeiRuntime value) {
        runtime = value;
    }

    public static boolean isModPresent() {
        return ModPresence.jei();
    }

    public static boolean isRuntimeReady() {
        return FMLEnvironment.dist == Dist.CLIENT && runtime != null;
    }

    public static IJeiRuntime requireRuntime() {
        if (FMLEnvironment.dist != Dist.CLIENT) {
            throw new RpcException(ErrorCodes.JEI_UNAVAILABLE, "JEI is client-only; not available on dedicated server");
        }
        if (!isModPresent()) {
            throw new RpcException(ErrorCodes.JEI_UNAVAILABLE, "JEI mod not present");
        }
        IJeiRuntime r = runtime;
        if (r == null) {
            throw new RpcException(ErrorCodes.JEI_NOT_READY, "JEI runtime not ready yet");
        }
        return r;
    }

    public static <T> T call(Function<IJeiRuntime, T> work) {
        return onClient(() -> work.apply(requireRuntime()));
    }

    public static <T> T onClient(Supplier<T> work) {
        if (FMLEnvironment.dist != Dist.CLIENT) {
            throw new RpcException(ErrorCodes.JEI_UNAVAILABLE, "JEI queries require the client");
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            throw new RpcException(ErrorCodes.JEI_NOT_READY, "Minecraft client not available");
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
            return future.get(5, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            throw new RpcException(ErrorCodes.INTERNAL, "JEI query timed out");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RpcException(ErrorCodes.INTERNAL, "JEI query interrupted");
        } catch (ExecutionException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            if (cause instanceof RpcException rpc) {
                throw rpc;
            }
            throw new RpcException(ErrorCodes.INTERNAL,
                    cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage());
        }
    }
}
