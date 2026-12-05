package id.perang;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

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
            fill(server, -HALF, y, -HALF, HALF, y, HALF, Blocks.AIR);
        }
        fill(server, -HALF, 0, -HALF, HALF, 0, HALF, Blocks.GRASS_BLOCK);

        // Tembok pinggir
        fill(server, -HALF, 1, -HALF, HALF, 6, -HALF, Blocks.STONE_BRICKS);
        fill(server, -HALF, 1, HALF, HALF, 6, HALF, Blocks.STONE_BRICKS);
        fill(server, -HALF, 1, -HALF, -HALF, 6, HALF, Blocks.STONE_BRICKS);
        fill(server, HALF, 1, -HALF, HALF, 6, HALF, Blocks.STONE_BRICKS);

        // Satu kota yang menyatu: lantai batu penuh, 12 rumah mengelilingi alun-alun
        fill(server, -30, 0, -30, 30, 0, 30, Blocks.STONE_BRICKS);
        for (int[] house : HOUSES) {
            house(server, house[0], house[1]);
        }

        // Karung pasir di alun-alun
        for (int side : new int[] {-8, 8}) {
            fill(server, -3, 1, side, 3, 1, side, Blocks.COBBLESTONE);
            fill(server, side, 1, -3, side, 1, 3, Blocks.COBBLESTONE);
        }

        // Menara pengintai dengan tangga
        for (int[] tower : new int[][] {{-35, -35}, {35, -35}, {-35, 35}, {35, 35}}) {
            tower(server, tower[0], tower[1]);
        }

        // Tumpukan kotak untuk berlindung di luar kota
        for (int i = 0; i < 40; i++) {
            int x = RANDOM.nextInt(101) - 50;
            int z = RANDOM.nextInt(101) - 50;
            boolean inTown = Math.abs(x) <= 31 && Math.abs(z) <= 31;
            if (inTown || x * x + z * z > 46 * 46) continue;
            fill(server, x, 1, z, x + 1, 1 + RANDOM.nextInt(2), z, Blocks.OAK_PLANKS);
        }
    }

    static final int[][] HOUSES = {
        {-24, -24}, {-12, -24}, {12, -24}, {24, -24},
        {-24, -12}, {24, -12}, {-24, 12}, {24, 12},
        {-24, 24}, {-12, 24}, {12, 24}, {24, 24},
    };

    /** Menara: panggung setinggi 4 blok, dinaiki lewat anak tangga blok. */
    private static void tower(MinecraftServer server, int x, int z) {
        for (int dx : new int[] {-2, 2}) {
            for (int dz : new int[] {-2, 2}) {
                fill(server, x + dx, 1, z + dz, x + dx, 3, z + dz, Blocks.SPRUCE_PLANKS);
            }
        }
        fill(server, x - 2, 4, z - 2, x + 2, 4, z + 2, Blocks.SPRUCE_PLANKS);
        int step = z < 0 ? 1 : -1;   // tangga menghadap ke tengah map
        for (int h = 1; h <= 4; h++) {
            int sz = z + step * (7 - h);
            fill(server, x, h, sz, x, h, sz, Blocks.OAK_PLANKS);
        }
    }

    /** Rumah 9x9 dengan pintu di 4 sisi, jendela, lampu, dan 2 chest. */
    private static void house(MinecraftServer server, int x, int z) {
        fill(server, x - 4, 0, z - 4, x + 4, 0, z + 4, Blocks.SPRUCE_PLANKS);
        fill(server, x - 4, 1, z - 4, x + 4, 4, z + 4, Blocks.BRICKS);
        fill(server, x - 3, 1, z - 3, x + 3, 4, z + 3, Blocks.AIR);
        fill(server, x - 4, 5, z - 4, x + 4, 5, z + 4, Blocks.DARK_OAK_PLANKS);
        fill(server, x, 1, z - 4, x, 2, z - 4, Blocks.AIR);
        fill(server, x, 1, z + 4, x, 2, z + 4, Blocks.AIR);
        fill(server, x - 4, 1, z, x - 4, 2, z, Blocks.AIR);
        fill(server, x + 4, 1, z, x + 4, 2, z, Blocks.AIR);
        for (int side : new int[] {-2, 2}) {
            fill(server, x - 4, 2, z + side, x - 4, 2, z + side, Blocks.GLASS);
            fill(server, x + 4, 2, z + side, x + 4, 2, z + side, Blocks.GLASS);
        }
        set(server, x, 4, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        chest(server, x - 3, z - 3);
        chest(server, x + 3, z + 3);
    }

    /** Peti bantuan berisi barang langka. */
    static void airdrop(MinecraftServer server, int dx, int dz) {
        Gun[] rare = {Gun.BAZOOKA, Gun.SNIPER, Gun.LMG};
        putChest(server, dx, dz, new ArrayList<>(List.of(
            rare[RANDOM.nextInt(rare.length)].stack(),
            Gun.ammo(64),
            Gun.grenade(3),
            Gun.medkit(2),
            new ItemStack(Items.GOLDEN_APPLE, 2))));
    }

    private static void chest(MinecraftServer server, int dx, int dz) {
        List<ItemStack> loot = new ArrayList<>();
        Gun[] guns = Gun.values();
        for (int i = 0; i < 2; i++) {
            Gun gun = guns[RANDOM.nextInt(guns.length)];
            // Bazooka dibuat langka
            if (gun == Gun.BAZOOKA && RANDOM.nextBoolean()) gun = Gun.RIFLE;
            loot.add(gun.stack());
        }
        loot.add(Gun.ammo(32 + RANDOM.nextInt(33)));
        loot.add(new ItemStack(Items.BREAD, 3 + RANDOM.nextInt(4)));
        loot.add(new ItemStack(Items.COOKED_BEEF, 2 + RANDOM.nextInt(4)));
        if (RANDOM.nextInt(3) == 0) loot.add(new ItemStack(Items.GOLDEN_APPLE));
        loot.add(new ItemStack(Items.OAK_PLANKS, 16 + RANDOM.nextInt(33)));
        loot.add(new ItemStack(Items.COBBLESTONE, 8 + RANDOM.nextInt(25)));
        if (RANDOM.nextBoolean()) loot.add(Gun.grenade(1 + RANDOM.nextInt(2)));
        if (RANDOM.nextInt(3) == 0) loot.add(Gun.medkit(1));
        putChest(server, dx, dz, loot);
    }

    private static void putChest(MinecraftServer server, int dx, int dz, List<ItemStack> loot) {
        ServerLevel level = server.overworld();
        set(server, dx, 1, dz, Blocks.CHEST.defaultBlockState());
        if (!(level.getBlockEntity(new BlockPos(X + dx, Y + 1, Z + dz)) instanceof Container chest)) return;

        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < 27; i++) slots.add(i);
        Collections.shuffle(slots, RANDOM);
        chest.clearContent();
        for (int i = 0; i < loot.size(); i++) {
            chest.setItem(slots.get(i), loot.get(i));
        }
        chest.setChanged();
    }

    /** Pasang blok langsung (bukan lewat /fill), jadi chunk yang belum siap otomatis dimuat dulu. */
    private static void fill(MinecraftServer server, int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
        BlockState state = block.defaultBlockState();
        for (int x = x1; x <= x2; x++) {
            for (int y = y1; y <= y2; y++) {
                for (int z = z1; z <= z2; z++) {
                    set(server, x, y, z, state);
                }
            }
        }
    }

    private static void set(MinecraftServer server, int x, int y, int z, BlockState state) {
        ServerLevel level = server.overworld();
        BlockPos pos = new BlockPos(X + x, Y + y, Z + z);
        if (level.getBlockState(pos) != state) level.setBlock(pos, state, 2);
    }
}
