package id.perang;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Urutan kualitas perlengkapan yang dipakai bot. */
final class Gear {
    static final EquipmentSlot[] SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};

    static final Item[][] TIERS = {
        {Items.LEATHER_HELMET, Items.IRON_HELMET, Items.DIAMOND_HELMET},
        {Items.LEATHER_CHESTPLATE, Items.IRON_CHESTPLATE, Items.DIAMOND_CHESTPLATE},
        {Items.LEATHER_LEGGINGS, Items.IRON_LEGGINGS, Items.DIAMOND_LEGGINGS},
        {Items.LEATHER_BOOTS, Items.IRON_BOOTS, Items.DIAMOND_BOOTS},
        {Items.STONE_SWORD, Items.IRON_SWORD, Items.DIAMOND_SWORD},
    };

    /** 0 = kosong/bukan perlengkapan, 3 = diamond. */
    static int rank(int slot, ItemStack stack) {
        for (int tier = 0; tier < TIERS[slot].length; tier++) {
            if (stack.is(TIERS[slot][tier])) return tier + 1;
        }
        return 0;
    }

    /** Slot mana yang jadi lebih bagus kalau bot memakai item ini; -1 kalau tidak ada. */
    static int upgradeSlot(BotEntity bot, ItemStack stack) {
        if (stack.isEmpty()) return -1;
        for (int slot = 0; slot < SLOTS.length; slot++) {
            int rank = rank(slot, stack);
            if (rank > 0) return rank > rank(slot, bot.getItemBySlot(SLOTS[slot])) ? slot : -1;
        }
        return -1;
    }

    static boolean fullDiamond(BotEntity bot) {
        for (int slot = 0; slot < SLOTS.length; slot++) {
            if (rank(slot, bot.getItemBySlot(SLOTS[slot])) < 3) return false;
        }
        return true;
    }
}
