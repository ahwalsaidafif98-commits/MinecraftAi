package id.perang;

import java.util.List;
import java.util.Random;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Bahan bangunan peta minigame. Semua blok yang dipasang dicatat supaya bisa dibersihkan. */
final class MapKit {
    private static final Random R = new Random();

    static void set(ServerLevel l, List<BlockPos> log, BlockPos p, BlockState s) {
        l.setBlock(p, s, 2);
        log.add(p);
    }

    /** Pulau melayang: cakram bulat berpermukaan rumput, tanah mengerucut ke bawah seperti di Hypixel. */
    static void island(ServerLevel l, List<BlockPos> log, BlockPos top, int r, BlockState surface) {
        int depth = r + 3;
        for (int dy = 0; dy <= depth; dy++) {
            int rr = Math.max(1, r - dy * r / (depth + 1) - (dy > 1 ? R.nextInt(2) : 0));
            BlockState s = dy == 0 ? surface : dy <= 2 ? Blocks.DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState();
            for (int x = -rr; x <= rr; x++) for (int z = -rr; z <= rr; z++) {
                if (x * x + z * z <= rr * rr + rr / 2) set(l, log, top.offset(x, -dy, z), s);
            }
        }
    }

    /** Tiang dengan lentera di puncaknya. */
    static void pillar(ServerLevel l, List<BlockPos> log, BlockPos base, int h, BlockState block) {
        for (int y = 0; y < h; y++) set(l, log, base.above(y), block);
        set(l, log, base.above(h), Blocks.LANTERN.defaultBlockState());
    }

    static void tree(ServerLevel l, List<BlockPos> log, BlockPos base) {
        for (int y = 0; y <= 3; y++) set(l, log, base.above(y), Blocks.OAK_LOG.defaultBlockState());
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = 2; dy <= 4; dy++) {
            if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
            if (dy == 4 && (Math.abs(dx) > 1 || Math.abs(dz) > 1)) continue;
            if (dx == 0 && dz == 0 && dy < 4) continue;
            set(l, log, base.offset(dx, dy, dz), Blocks.OAK_LEAVES.defaultBlockState());
        }
    }
}
