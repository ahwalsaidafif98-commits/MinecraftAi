package id.perang;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.server.MinecraftServer;

/** Custom map: lantai 121x121 di langit, tembok, 9 bangunan berisi chest, dan tempat berlindung. */
final class Arena {
    static final int X = 3000;
    static final int Y = 200;
    static final int Z = 3000;
    static final int HALF = 60;

    private static final Random RANDOM = new Random();

    static void build(MinecraftServer server) {
        // Bersihkan sisa pertandingan sebelumnya
        for (int y = 1; y <= 10; y++) {
            fill(server, -HALF, y, -HALF, HALF, y, HALF, "air");
        }
        fill(server, -HALF, 0, -HALF, HALF, 0, HALF, "grass_block");

        // Jalan
        fill(server, -HALF, 0, -2, HALF, 0, 2, "gravel");
        fill(server, -2, 0, -HALF, 2, 0, HALF, "gravel");

        // Tembok pinggir
        fill(server, -HALF, 1, -HALF, HALF, 6, -HALF, "stone_bricks");
        fill(server, -HALF, 1, HALF, HALF, 6, HALF, "stone_bricks");
        fill(server, -HALF, 1, -HALF, -HALF, 6, HALF, "stone_bricks");
        fill(server, HALF, 1, -HALF, HALF, 6, HALF, "stone_bricks");

        for (int gx = -1; gx <= 1; gx++) {
            for (int gz = -1; gz <= 1; gz++) {
                house(server, gx * 32 + (gx == 0 ? 10 : 0), gz * 32 + (gz == 0 ? 10 : 0));
            }
        }

        // Tumpukan kotak untuk berlindung
        for (int i = 0; i < 40; i++) {
            int x = RANDOM.nextInt(101) - 50;
            int z = RANDOM.nextInt(101) - 50;
            if (nearHouse(x, z) || x * x + z * z > 46 * 46) continue;
            fill(server, x, 1, z, x + 1, 1 + RANDOM.nextInt(2), z, "oak_planks");
        }
    }

    private static boolean nearHouse(int x, int z) {
        for (int gx = -1; gx <= 1; gx++) {
            for (int gz = -1; gz <= 1; gz++) {
                int hx = gx * 32 + (gx == 0 ? 10 : 0);
                int hz = gz * 32 + (gz == 0 ? 10 : 0);
                if (Math.abs(x - hx) <= 6 && Math.abs(z - hz) <= 6) return true;
            }
        }
        return false;
    }

    /** Rumah 9x9 dengan 2 pintu, jendela, lampu, dan 2 chest. */
    private static void house(MinecraftServer server, int x, int z) {
        fill(server, x - 4, 0, z - 4, x + 4, 0, z + 4, "spruce_planks");
        fill(server, x - 4, 1, z - 4, x + 4, 4, z + 4, "bricks");
        fill(server, x - 3, 1, z - 3, x + 3, 4, z + 3, "air");
        fill(server, x - 4, 5, z - 4, x + 4, 5, z + 4, "dark_oak_planks");
        fill(server, x, 1, z - 4, x, 2, z - 4, "air");
        fill(server, x, 1, z + 4, x, 2, z + 4, "air");
        fill(server, x - 4, 2, z - 1, x - 4, 2, z + 1, "glass");
        fill(server, x + 4, 2, z - 1, x + 4, 2, z + 1, "glass");
        fill(server, x, 4, z, x, 4, z, "lantern[hanging=true]");
        chest(server, x - 3, z - 3);
        chest(server, x + 3, z + 3);
    }

    private static void chest(MinecraftServer server, int dx, int dz) {
        String pos = (X + dx) + " " + (Y + 1) + " " + (Z + dz);
        Cmd.run(server, "setblock " + pos + " minecraft:chest");

        List<String> loot = new ArrayList<>();
        Gun[] guns = {Gun.RIFLE, Gun.RIFLE, Gun.SHOTGUN, Gun.SHOTGUN, Gun.SNIPER, Gun.PISTOL};
        loot.add(guns[RANDOM.nextInt(guns.length)].item() + " 1");
        loot.add(Gun.AMMO + " " + (16 + RANDOM.nextInt(17)));
        loot.add("minecraft:bread " + (3 + RANDOM.nextInt(4)));
        loot.add("minecraft:cooked_beef " + (2 + RANDOM.nextInt(4)));
        if (RANDOM.nextInt(3) == 0) loot.add("minecraft:golden_apple 1");
        loot.add("minecraft:oak_planks " + (16 + RANDOM.nextInt(33)));
        loot.add("minecraft:cobblestone " + (8 + RANDOM.nextInt(25)));

        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < 27; i++) slots.add(i);
        Collections.shuffle(slots, RANDOM);
        for (int i = 0; i < loot.size(); i++) {
            Cmd.run(server, "item replace block " + pos + " container." + slots.get(i) + " with " + loot.get(i));
        }
    }

    private static void fill(MinecraftServer server, int x1, int y1, int z1, int x2, int y2, int z2, String block) {
        Cmd.run(server, "fill " + (X + x1) + " " + (Y + y1) + " " + (Z + z1) + " "
            + (X + x2) + " " + (Y + y2) + " " + (Z + z2) + " minecraft:" + block);
    }
}
