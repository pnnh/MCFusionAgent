package pnnh.mcfusionagent.compat;

import net.neoforged.fml.ModList;

/**
 * Optional-mod presence via NeoForge ModList. No third-party type imports.
 */
public final class ModPresence {
    public static final String JEI = "jei";
    public static final String COMPLEXITY_ANALYZER = "complexityanalyzer";
    public static final String MCPFABRIC = "mcpfabric";

    private ModPresence() {}

    public static boolean isLoaded(String modId) {
        try {
            return ModList.get().isLoaded(modId);
        } catch (Throwable t) {
            // Unit tests / early bootstrap without a live ModList.
            return false;
        }
    }

    public static boolean jei() {
        return isLoaded(JEI);
    }

    public static boolean complexityAnalyzer() {
        return isLoaded(COMPLEXITY_ANALYZER);
    }

    public static boolean mcpfabric() {
        return isLoaded(MCPFABRIC);
    }
}
