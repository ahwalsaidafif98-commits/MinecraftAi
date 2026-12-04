package id.jarvis;

import java.util.Map;
import java.util.Random;

/** Syarat ditentukan kode, bukan AI, supaya AI tidak bisa dibujuk memberi item gratis. */
public final class Prices {
    public static final int MAKS_NILAI = 2000;

    public enum Jenis { ITEM, XP, BUNUH }

    public record Syarat(Jenis jenis, String target, int jumlah) {
    }

    private Prices() {
    }

    public static boolean dilarang(String id) {
        return id.matches("minecraft:(air|barrier|bedrock|light|jigsaw|debug_stick|knowledge_book|dragon_egg"
            + "|end_portal_frame|reinforced_deepslate|spawner|trial_spawner|vault|structure_block|structure_void"
            + "|test_block|test_instance_block)")
            || id.contains("command_block") || id.endsWith("_spawn_egg");
    }

    public static int nilai(String id, Map<String, Integer> khusus) {
        Integer k = khusus == null ? null : khusus.get(id);
        if (k != null) return Math.max(1, k);
        String p = id.substring(id.indexOf(':') + 1);
        if (p.equals("netherite_block")) return 5400;
        if (p.equals("elytra") || p.equals("beacon")) return 2000;
        if (p.equals("nether_star") || p.equals("mace") || p.equals("heavy_core")
            || p.equals("enchanted_golden_apple")) return 1500;
        if (p.contains("netherite") || p.equals("ancient_debris")) return 600;
        if (p.equals("trident") || p.equals("totem_of_undying") || p.contains("shulker")) return 800;
        if (p.equals("diamond_block")) return 900;
        if (p.equals("diamond")) return 100;
        if (p.startsWith("diamond_")) return 800;
        if (p.equals("emerald_block") || p.equals("gold_block")) return 540;
        if (p.equals("iron_block")) return 144;
        if (p.equals("emerald") || p.equals("golden_apple")) return 60;
        if (p.equals("gold_ingot") || p.equals("ender_pearl")) return 30;
        if (p.equals("iron_ingot") || p.startsWith("iron_")) return 16;
        return 4;
    }

    /** total harus 1..MAKS_NILAI */
    public static Syarat buat(String itemId, int total, Random r) {
        switch (r.nextInt(3)) {
            case 0:
                return new Syarat(Jenis.XP, "level", Math.max(1, total / 250));
            case 1: {
                String[] mob = {"minecraft:zombie", "minecraft:skeleton", "minecraft:spider"};
                return new Syarat(Jenis.BUNUH, mob[r.nextInt(mob.length)], Math.max(5, Math.min(15, total / 130)));
            }
            default: {
                String bayar = total > 500 ? "minecraft:iron_ingot"
                    : total > 100 ? "minecraft:coal" : "minecraft:cobblestone";
                if (bayar.equals(itemId)) bayar = "minecraft:oak_log";
                int satuan = switch (bayar) {
                    case "minecraft:iron_ingot" -> 16;
                    case "minecraft:coal" -> 4;
                    case "minecraft:oak_log" -> 2;
                    default -> 1;
                };
                return new Syarat(Jenis.ITEM, bayar, Math.max(2, Math.min(32, total / (satuan * 4))));
            }
        }
    }
}
