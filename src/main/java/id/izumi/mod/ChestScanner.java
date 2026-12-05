package id.izumi.mod;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Menghitung item tertentu di semua kontainer (chest, barrel, shulker, ...) di sekitar pemain. */
public final class ChestScanner {
    public record Result(int total, int containers, List<BlockPos> positions, BlockPos nearest) {}

    private ChestScanner() {}

    public static Result scan(ServerLevel level, BlockPos center, int radius, Item item) {
        int total = 0;
        List<BlockPos> found = new ArrayList<>();
        BlockPos nearest = null;
        double best = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-radius, -16, -radius), center.offset(radius, 16, radius))) {
            if (!level.hasChunkAt(p)) {
                continue;
            }
            BlockEntity be = level.getBlockEntity(p);
            if (be instanceof Container c) {
                int count = 0;
                for (int i = 0; i < c.getContainerSize(); i++) {
                    ItemStack s = c.getItem(i);
                    if (s.is(item)) {
                        count += s.getCount();
                    }
                }
                if (count > 0) {
                    total += count;
                    BlockPos imm = p.immutable();
                    found.add(imm);
                    double d = imm.distSqr(center);
                    if (d < best) {
                        best = d;
                        nearest = imm;
                    }
                }
            }
        }
        return new Result(total, found.size(), found, nearest);
    }
}
