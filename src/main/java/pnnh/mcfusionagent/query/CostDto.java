package pnnh.mcfusionagent.query;

import com.google.gson.JsonNull;
import com.google.gson.JsonObject;

import pnnh.mcfusionagent.rpc.ErrorCodes;

/** JSON helpers for cost query results. */
public final class CostDto {
    private CostDto() {}

    public static JsonObject report(
            String itemId,
            boolean ready,
            boolean valid,
            Double finiteScore,
            String scoreSpecial,
            String tier,
            String error) {
        JsonObject o = new JsonObject();
        o.addProperty("item", itemId);
        o.addProperty("ready", ready);
        o.addProperty("valid", valid);
        if (finiteScore != null) {
            o.addProperty("score", finiteScore);
        } else {
            o.add("score", JsonNull.INSTANCE);
        }
        if (scoreSpecial != null) {
            o.addProperty("scoreSpecial", scoreSpecial);
        }
        if (tier != null) {
            o.addProperty("tier", tier);
        } else {
            o.add("tier", JsonNull.INSTANCE);
        }
        if (error != null) {
            o.addProperty("error", error);
        } else {
            o.add("error", JsonNull.INSTANCE);
        }
        return o;
    }

    /**
     * Classify a raw CA score into finite value + optional special marker + validity/error.
     */
    public static ScoreParts classifyScore(double score) {
        if (Double.isNaN(score)) {
            return new ScoreParts(null, "nan", false, ErrorCodes.UNCALCULABLE);
        }
        if (Double.isInfinite(score)) {
            // CA uses +Infinity for unobtainable
            return new ScoreParts(null, "infinity", false, ErrorCodes.UNOBTAINABLE);
        }
        if (score < 0) {
            return new ScoreParts(null, null, false, ErrorCodes.UNCALCULABLE);
        }
        return new ScoreParts(score, null, true, null);
    }

    public record ScoreParts(Double finiteScore, String scoreSpecial, boolean valid, String error) {}
}
