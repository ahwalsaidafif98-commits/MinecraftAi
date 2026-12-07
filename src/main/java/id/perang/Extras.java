package id.perang;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Ore loot di Skywars dan TNT yang langsung menyala di Bedwars. */
final class Extras {
    private static final Random R = new Random();
    private static final List<BlockPos> tnt = new ArrayList<>();

    static void register() {
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, be) -> {
            if (!Skywars.active() || !(world instanceof ServerLevel level)) return true;
            Block b = state.getBlock();
            ItemStack drop;
            if (b == Blocks.IRON_ORE) {
                int k = R.nextInt(3);
                drop = k == 0 ? new ItemStack(Items.ARROW, 8) : k == 1 ? new ItemStack(Items.SNOWBALL, 8) : new ItemStack(Items.TNT, 2);
            } else if (b == Blocks.REDSTONE_ORE) {
                ItemLike[] o = {Items.COOKED_BEEF, Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.OAK_PLANKS};
                int k = R.nextInt(o.length);
                drop = new ItemStack(o[k], k == 0 || k == 3 ? 12 : 2);
            } else if (b == Blocks.DIAMOND_ORE) {
                ItemLike[] o = {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS,
                    Items.DIAMOND_SWORD, Items.DIAMOND_PICKAXE, Items.DIAMOND_AXE};
                drop = new ItemStack(o[R.nextInt(o.length)]);
            } else if (b == Blocks.EMERALD_ORE) {
                ItemLike[] o = {Items.ENDER_PEARL, Items.GOLDEN_APPLE, Items.BOW, Items.WATER_BUCKET, Items.TNT,
                    Items.IRON_CHESTPLATE, Items.SHIELD, Items.DIAMOND_BOOTS};
                ItemLike pick = o[R.nextInt(o.length)];
                drop = new ItemStack(pick, pick == Items.TNT ? 4 : pick == Items.GOLDEN_APPLE ? 3 : 1);
            } else return true;
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop));
            return false;
        });

        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (Bedwars.active() && !world.isClientSide() && player.getItemInHand(hand).is(Items.TNT)) {
                tnt.add(hit.getBlockPos());
                tnt.add(hit.getBlockPos().relative(hit.getDirection()));
            }
            return InteractionResult.PASS;
        });
    }

    /** Dipanggil tiap tick: TNT yang baru dipasang langsung jadi TNT menyala. */
    static void tick(net.minecraft.server.MinecraftServer server) {
        if (tnt.isEmpty()) return;
        ServerLevel level = server.overworld();
        for (BlockPos p : new ArrayList<>(tnt)) {
            if (level.getBlockState(p).is(Blocks.TNT)) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                level.addFreshEntity(new PrimedTnt(level, p.getX() + 0.5, p.getY(), p.getZ() + 0.5, null));
            }
        }
        tnt.clear();
    }

    /** Taruh ore di pulau Skywars (kecil: besi + redstone, tengah: berlian + zamrud). */
    static void ores(ServerLevel l, List<BlockPos> log, BlockPos top, boolean center) {
        Block[] a = center ? new Block[] {Blocks.DIAMOND_ORE, Blocks.EMERALD_ORE, Blocks.DIAMOND_ORE, Blocks.EMERALD_ORE}
            : new Block[] {Blocks.IRON_ORE, Blocks.REDSTONE_ORE, Blocks.IRON_ORE};
        int r = center ? 8 : 3;
        for (int i = 0; i < a.length; i++) {
            double ang = i * Math.PI * 2 / a.length + (center ? 0.4 : 1.0);
            MapKit.set(l, log, top.offset((int) Math.round(Math.cos(ang) * r), 0, (int) Math.round(Math.sin(ang) * r)), a[i].defaultBlockState());
        }
    }
}
