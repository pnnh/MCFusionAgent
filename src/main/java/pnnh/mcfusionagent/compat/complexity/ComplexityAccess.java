package pnnh.mcfusionagent.compat.complexity;

import java.util.Optional;

import net.minecraft.world.item.Item;

import org.complexityanalyzer.api.ComplexityAnalyzerAPI;
import org.complexityanalyzer.data.ComplexityCategory;

import pnnh.mcfusionagent.compat.ModPresence;

/**
 * Facade over Complexity Analyzer. Safe when the mod is absent (callers must still
 * gate on {@link ModPresence#complexityAnalyzer()} / {@link #isApiAvailable()}).
 */
public final class ComplexityAccess {
    private ComplexityAccess() {}

    public static boolean isModPresent() {
        return ModPresence.complexityAnalyzer();
    }

    public static boolean isApiAvailable() {
        try {
            return ComplexityAnalyzerAPI.isAvailable();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isReady() {
        try {
            return ComplexityAnalyzerAPI.getOptional().map(ComplexityAnalyzerAPI::isReady).orElse(false);
        } catch (Throwable t) {
            return false;
        }
    }

    public static Optional<ItemCost> queryItem(Item item) {
        try {
            Optional<ComplexityAnalyzerAPI> api = ComplexityAnalyzerAPI.getOptional();
            if (api.isEmpty() || !api.get().isReady()) {
                return Optional.empty();
            }
            ComplexityAnalyzerAPI a = api.get();
            double score = a.items().getComplexity(item);
            ComplexityCategory category = a.items().getCategory(item);
            String tier = category == null ? null : category.name();
            return Optional.of(new ItemCost(score, tier));
        } catch (Throwable t) {
            return Optional.empty();
        }
    }

    public record ItemCost(double score, String tier) {}
}
