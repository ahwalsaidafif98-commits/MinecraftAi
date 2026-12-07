package id.perang;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Toko mode Gem: item apa pun, harga sesuai kelangkaan. Jual = setengah harga. */
final class GemShop {
    record Entry(Item item, int price, int qty) {}

    private static final String TABLE = """
        cobblestone:2 oak_planks:2 dirt:1 sand:2 glass:4 stone_bricks:3 oak_log:4 ladder:2 torch:1 crafting_table:6 furnace:8 chest:10 bucket:30 water_bucket:35 lava_bucket:45 \
        bread:5 apple:6 cooked_beef:12 cooked_porkchop:12 cooked_chicken:10 golden_carrot:25 golden_apple:150 enchanted_golden_apple:1800 \
        wooden_sword:8 stone_sword:15 iron_sword:60 diamond_sword:400 netherite_sword:2200 \
        wooden_pickaxe:8 stone_pickaxe:15 iron_pickaxe:70 diamond_pickaxe:450 netherite_pickaxe:2300 \
        iron_axe:60 diamond_axe:420 netherite_axe:2250 iron_shovel:30 diamond_shovel:200 shears:25 fishing_rod:15 flint_and_steel:25 \
        bow:40 arrow:3 crossbow:60 shield:50 trident:2500 mace:6000 wind_charge:15 snowball:1 \
        leather_helmet:10 leather_chestplate:16 leather_leggings:14 leather_boots:8 \
        chainmail_helmet:50 chainmail_chestplate:80 chainmail_leggings:70 chainmail_boots:40 \
        iron_helmet:75 iron_chestplate:120 iron_leggings:105 iron_boots:60 \
        diamond_helmet:600 diamond_chestplate:960 diamond_leggings:840 diamond_boots:480 \
        netherite_helmet:3000 netherite_chestplate:4400 netherite_leggings:3800 netherite_boots:2800 \
        coal:3 copper_ingot:5 iron_ingot:12 gold_ingot:25 redstone:6 lapis_lazuli:7 quartz:8 amethyst_shard:15 emerald:110 diamond:130 netherite_scrap:350 netherite_ingot:1500 \
        iron_block:100 gold_block:220 diamond_block:1100 emerald_block:950 obsidian:45 tnt:70 \
        ender_pearl:70 blaze_rod:45 ender_eye:100 experience_bottle:60 end_crystal:600 firework_rocket:15 \
        anvil:130 enchanting_table:450 bookshelf:70 ender_chest:350 respawn_anchor:650 saddle:60 name_tag:50 spyglass:45 compass:25 clock:25 \
        totem_of_undying:800 elytra:3000 heart_of_the_sea:1800 nether_star:6000 beacon:14000 dragon_head:5000 netherite_upgrade_smithing_template:2500""";

    static final List<Entry> CAT = new ArrayList<>();
    static {
        for (String t : TABLE.split("\\s+")) {
            String[] kv = t.split(":");
            Item it = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(kv[0]));
            if (it == null || it == Items.AIR) continue;
            int price = Integer.parseInt(kv[1]);
            CAT.add(new Entry(it, price, price <= 5 ? 32 : price <= 15 ? 16 : 1));
        }
    }

    static final int PAGE = 45;

    static void open(ServerPlayer p) { open(p, 0); }

    static void open(ServerPlayer p, int page) {
        SimpleContainer box = new SimpleContainer(54);
        fill(box, page, p);
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new GemShopMenu(id, inv, box, page), Component.literal("Toko Gem - klik untuk beli")));
    }

    static void fill(SimpleContainer box, int page, ServerPlayer p) {
        box.clearContent();
        for (int i = 0; i < PAGE; i++) {
            int idx = page * PAGE + i;
            if (idx >= CAT.size()) break;
            Entry e = CAT.get(idx);
            ItemStack s = new ItemStack(e.item, e.qty);
            s.set(DataComponents.CUSTOM_NAME, Component.literal(s.getHoverName().getString() + " x" + e.qty + " - $" + e.price * e.qty));
            box.setItem(i, s);
        }
        named(box, 45, Items.ARROW, "<< Halaman " + page);
        named(box, 49, Items.GOLD_NUGGET, "Uangmu: $" + Gem.balance(p.getScoreboardName()) + " (halaman " + (page + 1) + ")");
        named(box, 53, Items.ARROW, "Halaman " + (page + 2) + " >>");
    }

    private static void named(SimpleContainer box, int slot, Item item, String name) {
        ItemStack s = new ItemStack(item);
        s.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        box.setItem(slot, s);
    }

    static void buy(ServerPlayer p, Entry e) {
        String me = p.getScoreboardName();
        int cost = e.price * e.qty;
        if (Gem.balance(me) < cost) { p.sendSystemMessage(Component.literal("Uang kurang: butuh $" + cost)); return; }
        Gem.add(me, -cost);
        p.getInventory().add(new ItemStack(e.item, e.qty));
        p.sendSystemMessage(Component.literal("Dibeli. Sisa uang: $" + Gem.balance(me)));
    }

    /** /shop <id> (nama item tanpa "minecraft:"). */
    static void buyId(ServerPlayer p, String id) {
        for (Entry e : CAT) if (BuiltInRegistries.ITEM.getKey(e.item).getPath().equals(id)) { buy(p, e); return; }
        p.sendSystemMessage(Component.literal("Barang tidak ada. Ketik /shop untuk lihat daftar."));
    }

    static void sell(ServerPlayer p) {
        ItemStack held = p.getMainHandItem();
        if (held.isEmpty()) { p.sendSystemMessage(Component.literal("Pegang barang yang mau dijual.")); return; }
        if (Gem.isGem(held)) { p.sendSystemMessage(Component.literal("Gem tidak bisa dijual.")); return; }
        int unit = 1;
        for (Entry e : CAT) if (held.is(e.item)) unit = Math.max(1, e.price);
        int total = Math.max(1, held.getCount() * unit / 2);
        if (unit == 1 && CAT.stream().noneMatch(e -> held.is(e.item))) total = held.getCount();
        held.shrink(held.getCount());
        Gem.add(p.getScoreboardName(), total);
        p.sendSystemMessage(Component.literal("Terjual +$" + total + ". Uangmu: $" + Gem.balance(p.getScoreboardName())));
    }
}
