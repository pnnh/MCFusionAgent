package pnnh.mcfusionagent.query;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

class ItemDtosTest {
    @Test
    void filterByNamespaceAndQuery() {
        List<String> ids = List.of(
                "minecraft:diamond",
                "minecraft:dirt",
                "ae2:certus_quartz_crystal");
        assertEquals(List.of("minecraft:diamond"), ItemPaging.filterIds(ids, "diamond", "minecraft"));
        assertEquals(List.of("ae2:certus_quartz_crystal"), ItemPaging.filterIds(ids, "certus", "ae2"));
    }

    @Test
    void clampPageSize() {
        assertEquals(64, ItemPaging.clampPageSize(0));
        assertEquals(256, ItemPaging.clampPageSize(999));
        assertEquals(10, ItemPaging.clampPageSize(10));
    }
}
