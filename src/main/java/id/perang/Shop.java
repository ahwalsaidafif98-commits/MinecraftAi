package id.perang;

import java.util.List;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** /shop dan /sell. Mata uang: besi, emas, emerald. Harga jual = setengah harga beli. */
final class Shop {
    record Entry(String id, String name, Item[] items, int count, Item currency, int price) {}

    private static Item[] one(Item i) { return new Item[] {i}; }

    static final List<Entry> ALL = List.of(
        new Entry("wool", "Wool x16", one(Bedwars.WOOL_ITEM[0]), 16, Items.IRON_INGOT, 4),
        new Entry("pedang_batu", "Pedang batu", one(Items.STONE_SWORD), 1, Items.IRON_INGOT, 10),
        new Entry("pedang_besi", "Pedang besi", one(Items.IRON_SWORD), 1, Items.GOLD_INGOT, 7),
        new Entry("pedang_diamond", "Pedang diamond", one(Items.DIAMOND_SWORD), 1, Items.EMERALD, 4),
        new Entry("armor_rantai", "Armor rantai (dipakai langsung)", Bedwars.SETS[0], 1, Items.IRON_INGOT, 24),
        new Entry("armor_besi", "Armor besi (dipakai langsung)", Bedwars.SETS[1], 1, Items.GOLD_INGOT, 12),
        new Entry("armor_diamond", "Armor diamond (dipakai langsung)", Bedwars.SETS[2], 1, Items.EMERALD, 6),
        new Entry("busur", "Busur", one(Items.BOW), 1, Items.GOLD_INGOT, 12),
        new Entry("panah", "Panah x8", one(Items.ARROW), 8, Items.GOLD_INGOT, 2),
        new Entry("apel_emas", "Apel emas", one(Items.GOLDEN_APPLE), 1, Items.GOLD_INGOT, 3),
        new Entry("tnt", "TNT", one(Items.TNT), 1, Items.GOLD_INGOT, 4),
        new Entry("korek", "Korek api", one(Items.FLINT_AND_STEEL), 1, Items.IRON_INGOT, 8),
        new Entry("beliung", "Beliung besi", one(Items.IRON_PICKAXE), 1, Items.IRON_INGOT, 10),
        new Entry("mutiara", "Ender pearl", one(Items.ENDER_PEARL), 1, Items.EMERALD, 4));

    static final List<String> IDS = ALL.stream().map(Entry::id).toList();

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("shop")
            .executes(c -> { var p = c.getSource().getPlayerOrException(); if (Gem.active()) GemShop.open(p); else open(p); return 1; })
            .then(Commands.argument("barang", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(IDS, b))
                .executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    if (Gem.active()) GemShop.buyId(p, StringArgumentType.getString(c, "barang"));
                    else buy(p, StringArgumentType.getString(c, "barang"));
                    return 1;
                })));
        d.register(Commands.literal("sell").executes(c -> { var p = c.getSource().getPlayerOrException(); if (Gem.active()) GemShop.sell(p); else sell(p); return 1; }));
    }

    private static void say(ServerPlayer p, String text) {
        p.sendSystemMessage(Component.literal(text));
    }

    private static String cur(Item i) {
        return i == Items.IRON_INGOT ? "besi" : i == Items.GOLD_INGOT ? "emas" : "emerald";
    }

    static void open(ServerPlayer p) {
        if (!Bedwars.inGame(p)) { say(p, "Toko hanya buka saat minigame."); return; }
        SimpleContainer box = new SimpleContainer(27);
        for (int i = 0; i < ALL.size(); i++) {
            Entry e = ALL.get(i);
            Item shown = e.id.equals("wool") ? Bedwars.WOOL_ITEM[0] : e.items.length == 4 ? e.items[1] : e.items[0];
            ItemStack s = new ItemStack(shown, e.count);
            s.set(DataComponents.CUSTOM_NAME, Component.literal(e.name + " - " + e.price + " " + cur(e.currency)));
            box.setItem(i, s);
        }
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new ShopMenu(id, inv, box), Component.literal("Toko Bedwars - klik untuk beli")));
    }

    static void list(ServerPlayer p) {
        StringBuilder s = new StringBuilder("== TOKO (beli: /shop <id>, jual barang di tangan: /sell) ==");
        for (Entry e : ALL) s.append("\n").append(e.id).append(" - ").append(e.name).append(": ").append(e.price)
            .append(" ").append(cur(e.currency));
        say(p, s.toString());
    }

    static void buy(ServerPlayer p, String id) {
        if (!Bedwars.inGame(p)) { say(p, "Toko hanya buka saat minigame."); return; }
        for (Entry e : ALL) {
            if (!e.id.equals(id)) continue;
            if (count(p, e.currency) < e.price) { say(p, "Kurang: butuh " + e.price + " " + cur(e.currency)); return; }
            take(p, e.currency, e.price);
            if (e.items.length == 4) {
                for (int i = 0; i < 4; i++) p.setItemSlot(Gear.SLOTS[i], new ItemStack(e.items[i]));
            } else {
                p.getInventory().add(new ItemStack(id.equals("wool") ? Bedwars.WOOL_ITEM[0] : e.items[0], e.count));
            }
            say(p, "Dibeli: " + e.name);
            return;
        }
        say(p, "Barang tidak ada. Ketik /shop untuk daftar.");
    }

    static void sell(ServerPlayer p) {
        if (!Bedwars.inGame(p)) { say(p, "Jual hanya bisa saat minigame."); return; }
        ItemStack held = p.getMainHandItem();
        for (Entry e : ALL) {
            if (e.items.length != 1 || !(held.is(e.items[0]) || (e.id.equals("wool") && held.is(ItemTags.WOOL)))) continue;
            int total = (int) Math.floor(held.getCount() * (e.price / (double) e.count) / 2);
            if (total <= 0) { say(p, "Terlalu sedikit untuk dijual."); return; }
            held.shrink(held.getCount());
            p.getInventory().add(new ItemStack(e.currency, total));
            say(p, "Terjual: dapat " + total + " " + cur(e.currency));
            return;
        }
        say(p, "Barang di tanganmu tidak bisa dijual.");
    }

    static int count(ServerPlayer p, Item item) {
        int n = 0;
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(item)) n += inv.getItem(i).getCount();
        return n;
    }

    static void take(ServerPlayer p, Item item, int n) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize() && n > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (!s.is(item)) continue;
            int k = Math.min(n, s.getCount());
            s.shrink(k);
            n -= k;
        }
    }
}
