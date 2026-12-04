package id.jarvis;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Farm 9x9 di depan pemain. Dipanen manual. Tidak menimpa bangunan yang sudah ada. */
public final class Farm implements Hadiah {
    private static final List<String> JENIS = List.of("gandum", "wortel", "kentang", "bit", "semangka", "labu",
        "tebu", "kaktus", "netherwart", "sapi", "domba", "babi", "ayam", "daging");
    private static final int R = 4;

    private final String jenis;

    private Farm(String jenis) {
        this.jenis = jenis;
    }

    public static String daftar() {
        return String.join(", ", JENIS);
    }

    public static Farm buat(String nama) {
        String n = nama.toLowerCase().replaceAll("[ _]", "");
        n = switch (n) {
            case "wheat" -> "gandum";
            case "carrot" -> "wortel";
            case "potato" -> "kentang";
            case "beetroot" -> "bit";
            case "melon" -> "semangka";
            case "pumpkin" -> "labu";
            case "sugarcane" -> "tebu";
            case "cactus" -> "kaktus";
            case "cow" -> "sapi";
            case "sheep" -> "domba";
            case "pig" -> "babi";
            case "chicken" -> "ayam";
            case "meat" -> "daging";
            default -> n;
        };
        return JENIS.contains(n) ? new Farm(n) : null;
    }

    public int nilai() {
        return jenis.equals("netherwart") || jenis.equals("daging") ? 900 : 600;
    }

    /** Hewan isi kandang; kosong berarti farm tanaman */
    private List<EntityType<?>> hewan() {
        return switch (jenis) {
            case "sapi" -> List.of(EntityType.COW);
            case "domba" -> List.of(EntityType.SHEEP);
            case "babi" -> List.of(EntityType.PIG);
            case "ayam" -> List.of(EntityType.CHICKEN);
            case "daging" -> List.of(EntityType.COW, EntityType.PIG, EntityType.CHICKEN);
            default -> List.of();
        };
    }

    @Override
    public String nama() {
        return (jenis.equals("daging") || hewan().isEmpty() ? "farm " : "kandang ") + jenis;
    }

    private BlockPos pusat(ServerPlayer player) {
        return player.blockPosition().relative(player.getDirection(), R + 3).below();
    }

    @Override
    public String halangan(ServerPlayer player) {
        ServerLevel level = player.level();
        BlockPos c = pusat(player);
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-R, -1, -R), c.offset(R, 4, R))) {
            if (level.isOutsideBuildHeight(p)) return "Terlalu tinggi atau terlalu rendah untuk membuat farm.";
            BlockState s = level.getBlockState(p);
            if (level.getBlockEntity(p) != null
                || (p.getY() > c.getY() && (!s.canBeReplaced() || !s.getFluidState().isEmpty()))) {
                return "Tempatnya belum kosong. Hadapkan badan ke tanah datar yang lapang, lalu bilang selesai lagi.";
            }
        }
        return null;
    }

    @Override
    public void beri(ServerPlayer player) {
        ServerLevel level = player.level();
        BlockPos c = pusat(player);

        // lantai dan penopang dulu, tanaman belakangan
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                BlockPos p = c.offset(x, 0, z);
                if (level.getBlockState(p.below()).canBeReplaced()) set(level, p.below(), Blocks.DIRT.defaultBlockState());
                set(level, p, lantai(x, z));
            }
        }
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                BlockState atas = tanaman(x, z);
                if (atas != null) set(level, c.offset(x, 1, z), atas);
            }
        }

        if (!hewan().isEmpty()) {
            for (BlockPos p : BlockPos.betweenClosed(c.offset(-R, 1, -R), c.offset(R, 1, R))) {
                BlockState s = level.getBlockState(p);
                if (s.is(Blocks.OAK_FENCE)) set(level, p.immutable(), s);
            }
            Direction hadap = player.getDirection();
            BlockPos gerbang = c.above().relative(hadap.getOpposite(), R);
            level.setBlock(gerbang, Blocks.OAK_FENCE_GATE.defaultBlockState()
                .setValue(FenceGateBlock.FACING, hadap), 3);
            // sepasang tiap jenis supaya bisa dikembangbiakkan
            int baris = -2;
            for (EntityType<?> jenisHewan : hewan()) {
                for (int i = -1; i <= 1; i += 2) {
                    jenisHewan.spawn(level, c.offset(i, 1, baris), EntitySpawnReason.COMMAND);
                }
                baris += 2;
            }
        }
    }

    private BlockState lantai(int x, int z) {
        BlockState ladang = Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7);
        return switch (jenis) {
            case "gandum", "wortel", "kentang", "bit" ->
                x == 0 && z == 0 ? Blocks.WATER.defaultBlockState() : ladang;
            // jalur: air di tengah, batang di sebelahnya, tanah kosong untuk buahnya
            case "semangka", "labu" -> x == 0 && Math.abs(z) < R ? Blocks.WATER.defaultBlockState()
                : Math.abs(x) == 1 ? ladang : Blocks.DIRT.defaultBlockState();
            // tepi tetap padat supaya air tidak tumpah
            case "tebu" -> x % 3 == 0 && Math.abs(x) < R && Math.abs(z) < R
                ? Blocks.WATER.defaultBlockState() : Blocks.DIRT.defaultBlockState();
            case "kaktus" -> Blocks.SAND.defaultBlockState();
            case "netherwart" -> Blocks.SOUL_SAND.defaultBlockState();
            default -> Blocks.GRASS_BLOCK.defaultBlockState();
        };
    }

    private BlockState tanaman(int x, int z) {
        Block b = switch (jenis) {
            case "gandum" -> x == 0 && z == 0 ? null : Blocks.WHEAT;
            case "wortel" -> x == 0 && z == 0 ? null : Blocks.CARROTS;
            case "kentang" -> x == 0 && z == 0 ? null : Blocks.POTATOES;
            case "bit" -> x == 0 && z == 0 ? null : Blocks.BEETROOTS;
            case "semangka" -> Math.abs(x) == 1 ? Blocks.MELON_STEM : null;
            case "labu" -> Math.abs(x) == 1 ? Blocks.PUMPKIN_STEM : null;
            case "tebu" -> x % 3 != 0 && Math.abs(z) < R ? Blocks.SUGAR_CANE : null;
            case "kaktus" -> x % 2 == 0 && z % 2 == 0 ? Blocks.CACTUS : null;
            case "netherwart" -> Blocks.NETHER_WART;
            default -> Math.abs(x) == R || Math.abs(z) == R ? Blocks.OAK_FENCE : null;
        };
        return b == null ? null : b.defaultBlockState();
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), 3);
    }
}
