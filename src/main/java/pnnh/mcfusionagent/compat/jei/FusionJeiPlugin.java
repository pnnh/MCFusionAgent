package pnnh.mcfusionagent.compat.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.runtime.IJeiRuntime;

import net.minecraft.resources.ResourceLocation;

import pnnh.mcfusionagent.MCFusionAgent;

/**
 * Captures JEI runtime for bridge queries. Only loaded/used when JEI is installed.
 */
@JeiPlugin
public final class FusionJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(MCFusionAgent.MOD_ID, "jei");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        JeiAccess.setRuntime(jeiRuntime);
        MCFusionAgent.LOGGER.info("MCFusionAgent: JEI runtime available");
    }

    @Override
    public void onRuntimeUnavailable() {
        JeiAccess.setRuntime(null);
        MCFusionAgent.LOGGER.info("MCFusionAgent: JEI runtime unavailable");
    }
}
