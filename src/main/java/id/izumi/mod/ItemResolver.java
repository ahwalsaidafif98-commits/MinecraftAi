package id.izumi.mod;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Mencari item Minecraft dari teks bebas (nama Inggris atau alias Indonesia) + jumlahnya. */
public final class ItemResolver {
    private static final String[][] ALIAS = {
            {"berlian", "diamond"}, {"besi", "iron_ingot"}, {"iron", "iron_ingot"}, {"emas", "gold_ingot"},
            {"gold", "gold_ingot"}, {"batu bara", "coal"}, {"arang", "charcoal"}, {"kayu", "oak_log"},
            {"roti", "bread"}, {"apel", "apple"}, {"daging", "cooked_beef"}, {"steak", "cooked_beef"},
            {"tembaga", "copper_ingot"}, {"copper", "copper_ingot"}, {"zamrud", "emerald"},
            {"batu", "cobblestone"}, {"pasir", "sand"}, {"tanah", "dirt"}, {"lapis", "lapis_lazuli"},
            {"tongkat", "stick"}, {"telur", "egg"}, {"tulang", "bone"}, {"benang", "string"},
            {"netherite", "netherite_ingot"}, {"anak panah", "arrow"}, {"busur", "bow"}, {"ember", "bucket"},
            {"pedang", "diamond_sword"}, {"kapak", "diamond_axe"}, {"sekop", "diamond_shovel"},
            {"pickaxe", "diamond_pickaxe"}, {"kapak besi", "iron_axe"}, {"totem", "totem_of_undying"},
            {"obor", "torch"}, {"kasur", "red_bed"}, {"bed", "red_bed"}, {"kaca", "glass"},
            {"ikan", "cooked_cod"}, {"wortel", "carrot"}, {"kentang", "potato"}, {"gandum", "wheat"},
    };

    /** Item yang tidak boleh diberikan (khusus admin / merusak permainan). */
    private static final Set<String> BLOCKED = Set.of(
            "command_block", "chain_command_block", "repeating_command_block", "command_block_minecart",
            "structure_block", "structure_void", "jigsaw", "barrier", "light", "debug_stick", "bedrock",
            "knowledge_book", "test_block", "test_instance_block", "petrified_oak_slab", "reinforced_deepslate",
            "end_portal_frame", "spawner", "trial_spawner", "vault");

    private static final Pattern NUMBER = Pattern.compile("(\\d{1,4})");

    private ItemResolver() {}

    public static boolean isBlocked(Item item) {
        return BLOCKED.contains(BuiltInRegistries.ITEM.getKey(item).getPath());
    }

    public static int quantity(String text, int fallback) {
        Matcher m = NUMBER.matcher(text);
        return m.find() ? Math.max(1, Integer.parseInt(m.group(1))) : fallback;
    }

    public static Optional<Item> find(String text) {
        String t = " " + text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 _]", " ") + " ";
        Item best = null;
        int bestLen = 0;
        for (String[] a : ALIAS) {
            if (t.contains(" " + a[0]) && a[0].length() > bestLen) {
                Item it = byPath(a[1]);
                if (it != null) {
                    best = it;
                    bestLen = a[0].length();
                }
            }
        }
        for (Identifier id : BuiltInRegistries.ITEM.keySet()) {
            if (!"minecraft".equals(id.getNamespace())) continue;
            String path = id.getPath();
            if (path.length() < 3 || path.equals("air")) continue;
            String spaced = path.replace('_', ' ');
            if (spaced.length() > bestLen && t.contains(" " + spaced)) {
                Item it = byPath(path);
                if (it != null) {
                    best = it;
                    bestLen = spaced.length();
                }
            }
        }
        return Optional.ofNullable(best);
    }

    private static Item byPath(String path) {
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(path));
        return item == Items.AIR ? null : item;
    }
}
