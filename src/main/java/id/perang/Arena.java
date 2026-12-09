package id.perang;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Tempat di overworld: cari daratan, ratakan sedikit, lalu susun piramida chest. */
final class Arena {
    static final int FLAT = 20;                       // radius tanah yang diratakan
    static final int[] LAYERS = {4, 3, 2, 1, 0};      // piramida 9x9, 7x7, 5x5, 3x3, 1
    private static final Random RANDOM = new Random();

    /** Tinggi permukaan (posisi udara pertama). Chunk dimuat dulu kalau belum ada. */
    static int surface(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    private static boolean isLand(ServerLevel level, int x, int z) {
        int y = surface(level, x, z);
        return level.getFluidState(new BlockPos(x, y - 1, z)).isEmpty();
    }

    /** Cari daratan yang cukup rata, sejauh min..max blok dari titik asal. */
    static BlockPos findLand(ServerLevel level, int originX, int originZ, int min, int max) {
        BlockPos fallback = null;
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2;
            int distance = min + RANDOM.nextInt(max - min);
            int x = originX + (int) (Math.cos(angle) * distance);
            int z = originZ + (int) (Math.sin(angle) * distance);
            int y = surface(level, x, z);
            fallback = new BlockPos(x, y, z);
            if (!isLand(level, x, z)) continue;
            boolean good = true;
            for (int[] side : new int[][] {{16, 0}, {-16, 0}, {0, 16}, {0, -16}}) {
                good &= isLand(level, x + side[0], z + side[1])
                    && Math.abs(surface(level, x + side[0], z + side[1]) - y) <= 6;
            }
            if (good) return fallback;
        }
        return fallback;
    }

    /** Ratakan tanah lalu bangun piramida. Mengembalikan posisi semua chest. */
    static List<BlockPos> build(ServerLevel level, BlockPos center) {
        int ground = center.getY() - 1;
        for (int dx = -FLAT; dx <= FLAT; dx++) {
            for (int dz = -FLAT; dz <= FLAT; dz++) {
                if (dx * dx + dz * dz > FLAT * FLAT) continue;
                level.getChunk((center.getX() + dx) >> 4, (center.getZ() + dz) >> 4);
                for (int h = 1; h <= 14; h++) {
                    set(level, center.getX() + dx, ground + h, center.getZ() + dz, Blocks.AIR.defaultBlockState());
                }
                set(level, center.getX() + dx, ground, center.getZ() + dz, Blocks.GRASS_BLOCK.defaultBlockState());
                for (int h = 1; h <= 3; h++) {
                    set(level, center.getX() + dx, ground - h, center.getZ() + dz, Blocks.DIRT.defaultBlockState());
                }
            }
        }
        List<BlockPos> chests = new ArrayList<>();
        for (int layer = 0; layer < LAYERS.length; layer++) {
            int half = LAYERS[layer];
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = -half; dz <= half; dz++) {
                    BlockPos pos = center.offset(dx, layer, dz);
                    level.setBlock(pos, Blocks.CHEST.defaultBlockState(), 2);
                    if (level.getBlockEntity(pos) instanceof Container chest) {
                        fillChest(chest);
                        chests.add(pos);
                    }
                }
            }
        }
        extras(level, chests);
        return chests;
    }

    private static void put(MinecraftServer server, BlockPos p, int slot, String item) {
        Cmd.run(server, "item replace block " + p.getX() + " " + p.getY() + " " + p.getZ() + " container." + slot + " with " + item);
    }

    /** Chest teratas = paling bagus (netherite + totem). Sebagian chest lain dapat spear Lunge/Knockback. */
    private static void extras(ServerLevel level, List<BlockPos> chests) {
        MinecraftServer server = level.getServer();
        int top = Integer.MIN_VALUE;
        for (BlockPos p : chests) top = Math.max(top, p.getY());
        for (BlockPos p : chests) {
            if (p.getY() == top) {
                String[] best = {"netherite_helmet", "netherite_chestplate", "netherite_leggings", "netherite_boots",
                    "netherite_sword[enchantments={\"minecraft:sharpness\":5,\"minecraft:unbreaking\":3}]",
                    "netherite_pickaxe[enchantments={\"minecraft:efficiency\":5}]", "netherite_axe", "totem_of_undying 3",
                    "flint_and_steel", "cobweb 16", "golden_apple 8", "cooked_beef 32",
                    "netherite_spear[enchantments={\"minecraft:lunge\":3,\"minecraft:unbreaking\":3}]",
                    "netherite_spear[enchantments={\"minecraft:knockback\":2}]"};
                for (int i = 0; i < best.length; i++) put(server, p, i, "minecraft:" + best[i]);
            } else if (RANDOM.nextInt(9) == 0) {
                String en = RANDOM.nextBoolean() ? "\"minecraft:lunge\":" + (1 + RANDOM.nextInt(2)) : "\"minecraft:knockback\":" + (1 + RANDOM.nextInt(2));
                put(server, p, 26, "minecraft:" + (RANDOM.nextBoolean() ? "iron_spear" : "diamond_spear") + "[enchantments={" + en + "}]");
            }
        }
    }

    private static void set(ServerLevel level, int x, int y, int z, BlockState state) {
        BlockPos pos = new BlockPos(x, y, z);
        if (level.getBlockState(pos) != state) level.setBlock(pos, state, 2);
    }

    static void fillChest(Container chest) {
        List<ItemStack> loot = new ArrayList<>();
        for (int i = 0; i < 3; i++) loot.add(new ItemStack(randomGear()));
        loot.add(new ItemStack(RANDOM.nextBoolean() ? Items.BREAD : Items.COOKED_BEEF, 2 + RANDOM.nextInt(5)));
        loot.add(new ItemStack(RANDOM.nextBoolean() ? Items.OAK_PLANKS : Items.COBBLESTONE, 8 + RANDOM.nextInt(25)));
        if (RANDOM.nextInt(5) == 0) loot.add(new ItemStack(Items.GOLDEN_APPLE));
        if (RANDOM.nextInt(10) == 0) loot.add(new ItemStack(Items.BOW));
        if (RANDOM.nextInt(6) == 0) loot.add(new ItemStack(Items.ARROW, 8 + RANDOM.nextInt(9)));
        if (RANDOM.nextInt(12) == 0) loot.add(new ItemStack(Items.IRON_PICKAXE));
        if (RANDOM.nextInt(8) == 0) loot.add(new ItemStack(Items.DIAMOND, 1 + RANDOM.nextInt(3)));
        if (RANDOM.nextInt(15) == 0) loot.add(new ItemStack(Items.SHIELD));
        if (RANDOM.nextInt(20) == 0) loot.add(new ItemStack(Items.ENDER_PEARL, 2));
        if (RANDOM.nextInt(10) == 0) loot.add(new ItemStack(Items.FLINT_AND_STEEL));
        if (RANDOM.nextInt(5) == 0) loot.add(new ItemStack(Items.COBWEB, 3 + RANDOM.nextInt(6)));
        if (RANDOM.nextInt(18) == 0) {
            Item[] n = {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS,
                Items.NETHERITE_SWORD, Items.NETHERITE_PICKAXE, Items.NETHERITE_AXE, Items.NETHERITE_SHOVEL};
            loot.add(new ItemStack(n[RANDOM.nextInt(n.length)]));
        }
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < chest.getContainerSize(); i++) slots.add(i);
        Collections.shuffle(slots, RANDOM);
        chest.clearContent();
        for (int i = 0; i < loot.size(); i++) chest.setItem(slots.get(i), loot.get(i));
        chest.setChanged();
    }

    private static Item randomGear() {
        int slot = RANDOM.nextInt(Gear.TIERS.length);
        int roll = RANDOM.nextInt(100);
        int tier = roll < 15 ? 0 : roll < 45 ? 1 : 2;   // 55% diamond
        return Gear.TIERS[slot][tier];
    }
}
