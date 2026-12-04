package id.jarvis;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

/** Resep dibaca langsung dari data game, bukan dikarang AI. */
public final class Resep {
    private Resep() {
    }

    /** Baris-baris penjelasan, kosong kalau tidak ada resep meja kerja. */
    public static List<String> cari(ServerPlayer player, Item item) {
        ContextMap context = SlotDisplayContext.fromLevel(player.level());
        for (RecipeHolder<?> holder : player.level().getServer().getRecipeManager().getRecipes()) {
            for (RecipeDisplay display : holder.value().display()) {
                if (display.result().resolveForStacks(context).stream().noneMatch(s -> s.is(item))) continue;
                if (display instanceof ShapedCraftingRecipeDisplay bentuk) {
                    return susunan(bentuk, context);
                }
                if (display instanceof ShapelessCraftingRecipeDisplay bebas) {
                    Map<String, Integer> bahan = new LinkedHashMap<>();
                    for (SlotDisplay slot : bebas.ingredients()) {
                        String n = nama(slot, context);
                        if (!n.equals("-")) bahan.merge(n, 1, Integer::sum);
                    }
                    List<String> teks = new ArrayList<>();
                    bahan.forEach((n, j) -> teks.add(j + "x " + n));
                    return List.of("Taruh bebas di meja kerja: " + String.join(", ", teks));
                }
            }
        }
        return List.of();
    }

    private static List<String> susunan(ShapedCraftingRecipeDisplay d, ContextMap context) {
        List<String> baris = new ArrayList<>();
        for (int y = 0; y < d.height(); y++) {
            List<String> kolom = new ArrayList<>();
            for (int x = 0; x < d.width(); x++) {
                kolom.add(nama(d.ingredients().get(y * d.width() + x), context));
            }
            baris.add("Baris " + (y + 1) + ": " + String.join(" | ", kolom));
        }
        return baris;
    }

    /** "-" berarti kotak kosong */
    private static String nama(SlotDisplay slot, ContextMap context) {
        List<ItemStack> pilihan = slot.resolveForStacks(context);
        if (pilihan.isEmpty()) return "-";
        String n = BuiltInRegistries.ITEM.getKey(pilihan.get(0).getItem()).getPath().replace('_', ' ');
        return pilihan.size() > 1 ? n + " (atau sejenis)" : n;
    }
}
