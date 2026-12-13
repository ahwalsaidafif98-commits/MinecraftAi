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

/** TNT yang langsung menyala di Bedwars. */
final class Extras {
    private static final Random R = new Random();
    private static final List<BlockPos> tnt = new ArrayList<>();

    static void register() {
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
}
