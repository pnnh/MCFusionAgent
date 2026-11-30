package pnnh.mcfusionagent.query;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;

import pnnh.mcfusionagent.query.CostDto.ScoreParts;
import pnnh.mcfusionagent.rpc.ErrorCodes;

class CostDtoTest {
    @Test
    void finiteScoreIsValid() {
        ScoreParts parts = CostDto.classifyScore(12.5);
        assertTrue(parts.valid());
        assertEquals(12.5, parts.finiteScore());
        assertNull(parts.scoreSpecial());
        assertNull(parts.error());
    }

    @Test
    void negativeIsUncalculable() {
        ScoreParts parts = CostDto.classifyScore(-1.0);
        assertFalse(parts.valid());
        assertEquals(ErrorCodes.UNCALCULABLE, parts.error());
    }

    @Test
    void infinityIsUnobtainable() {
        ScoreParts parts = CostDto.classifyScore(Double.POSITIVE_INFINITY);
        assertFalse(parts.valid());
        assertEquals("infinity", parts.scoreSpecial());
        assertEquals(ErrorCodes.UNOBTAINABLE, parts.error());
    }

    @Test
    void reportJsonUsesNullScoreForSpecial() {
        ScoreParts parts = CostDto.classifyScore(Double.POSITIVE_INFINITY);
        JsonObject json = CostDto.report("mod:x", true, parts.valid(), parts.finiteScore(), parts.scoreSpecial(),
                "UNOBTAINABLE", parts.error());
        assertTrue(json.get("score").isJsonNull());
        assertEquals("infinity", json.get("scoreSpecial").getAsString());
        assertFalse(json.get("valid").getAsBoolean());
    }
}
