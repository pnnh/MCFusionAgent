package pnnh.mcfusionagent.client;

import org.joml.Matrix4f;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import pnnh.mcfusionagent.rpc.ErrorCodes;
import pnnh.mcfusionagent.rpc.RpcException;

/**
 * Renders an {@link ItemStack} to a PNG byte array on the client render thread.
 */
@OnlyIn(Dist.CLIENT)
public final class ItemIconRenderer {
    private ItemIconRenderer() {}

    /**
     * Must run on the Minecraft client thread.
     */
    public static byte[] renderPng(ItemStack stack, int sizePx) {
        if (stack == null || stack.isEmpty()) {
            throw new RpcException(ErrorCodes.ITEM_NOT_FOUND, "empty item stack");
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            throw new RpcException(ErrorCodes.GAME_NOT_READY, "Minecraft client not available");
        }
        int size = Math.min(256, Math.max(16, sizePx));
        TextureTarget target = new TextureTarget(size, size, true, Minecraft.ON_OSX);
        try {
            target.setClearColor(0f, 0f, 0f, 0f);
            target.clear(Minecraft.ON_OSX);
            target.bindWrite(true);

            RenderSystem.backupProjectionMatrix();
            Matrix4f ortho = new Matrix4f().setOrtho(0, size, size, 0, 1000, 3000);
            RenderSystem.setProjectionMatrix(ortho, VertexSorting.ORTHOGRAPHIC_Z);

            var modelView = RenderSystem.getModelViewStack();
            modelView.pushMatrix();
            modelView.identity();
            modelView.translate(0f, 0f, -2000f);
            RenderSystem.applyModelViewMatrix();

            GuiGraphics graphics = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
            graphics.pose().pushPose();
            float scale = size / 16.0f;
            graphics.pose().scale(scale, scale, scale);
            Lighting.setupForFlatItems();
            graphics.renderItem(stack, 0, 0);
            graphics.flush();
            graphics.pose().popPose();

            modelView.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.restoreProjectionMatrix();

            mc.getMainRenderTarget().bindWrite(true);

            try (NativeImage image = Screenshot.takeScreenshot(target)) {
                return image.asByteArray();
            }
        } catch (RpcException e) {
            throw e;
        } catch (Exception e) {
            throw new RpcException(
                    ErrorCodes.INTERNAL,
                    e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        } finally {
            target.destroyBuffers();
        }
    }
}
