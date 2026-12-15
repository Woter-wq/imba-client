package com.imba.client.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;

public class InventoryUtility {

    public static class SearchResult {
        private final int slot;
        private final boolean found;
        public SearchResult(int slot, boolean found) { this.slot = slot; this.found = found; }
        public boolean found() { return found; }
        public int slot() { return slot; }
        public void switchTo(MinecraftClient mc) {
            if (found && mc.player != null) mc.player.getInventory().selectedSlot = slot;
        }
    }

    public static SearchResult getSwordHotBar(MinecraftClient mc) {
        return findHotBar(mc, SwordItem.class);
    }

    public static SearchResult getAxeHotBar(MinecraftClient mc) {
        return findHotBar(mc, AxeItem.class);
    }

    private static SearchResult findHotBar(MinecraftClient mc, Class<?> clazz) {
        if (mc.player == null) return new SearchResult(-1, false);
        PlayerInventory inv = mc.player.getInventory();
        for (int i = 0; i < 9; i++) {
            ItemStack stack = inv.getStack(i);
            if (!stack.isEmpty() && clazz.isInstance(stack.getItem())) {
                return new SearchResult(i, true);
            }
        }
        return new SearchResult(-1, false);
    }
}
