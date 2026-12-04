package id.jarvis;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Rumah dibangun di depan pemain. Tidak pernah menimpa bangunan yang sudah ada. */
public final class Rumah implements Hadiah {
    private record Gaya(Block lantai, Block dinding, Block tiang, Block atap, Block jendela, Block pintu,
                        boolean atapDatar) {
    }

    private static final Map<String, Gaya> GAYA = new LinkedHashMap<>();
    static {
        GAYA.put("kayu", new Gaya(Blocks.SPRUCE_PLANKS, Blocks.OAK_PLANKS, Blocks.OAK_LOG,
            Blocks.DARK_OAK_PLANKS, Blocks.GLASS_PANE, Blocks.OAK_DOOR, false));
        GAYA.put("batu", new Gaya(Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.POLISHED_ANDESITE,
            Blocks.DEEPSLATE_TILES, Blocks.GLASS_PANE, Blocks.SPRUCE_DOOR, false));
        GAYA.put("modern", new Gaya(Blocks.SMOOTH_STONE, Blocks.WHITE_CONCRETE, Blocks.BLACK_CONCRETE,
            Blocks.GRAY_CONCRETE, Blocks.GLASS, Blocks.BIRCH_DOOR, true));
        GAYA.put("sakura", new Gaya(Blocks.BAMBOO_PLANKS, Blocks.CHERRY_PLANKS, Blocks.CHERRY_LOG,
            Blocks.DARK_PRISMARINE, Blocks.GLASS_PANE, Blocks.CHERRY_DOOR, false));
        GAYA.put("gurun", new Gaya(Blocks.CUT_SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.CHISELED_SANDSTONE,
            Blocks.CUT_SANDSTONE, Blocks.GLASS_PANE, Blocks.ACACIA_DOOR, true));
    }

    private final String gaya;
    private final int ukuran; // 1 kecil, 2 sedang, 3 besar

    private Rumah(String gaya, int ukuran) {
        this.gaya = gaya;
        this.ukuran = ukuran;
    }

    public static String daftarGaya() {
        return String.join(", ", GAYA.keySet());
    }

    public static Rumah buat(String gaya, int ukuran) {
        String g = gaya.toLowerCase().trim();
        if (g.isEmpty()) g = "kayu";
        if (g.equals("jepang")) g = "sakura";
        return GAYA.containsKey(g) ? new Rumah(g, Math.max(1, Math.min(3, ukuran == 0 ? 2 : ukuran))) : null;
    }

    public int nilai() {
        return ukuran == 1 ? 300 : ukuran == 2 ? 700 : 1300;
    }

    @Override
    public String nama() {
        return "rumah " + gaya + " " + (ukuran == 1 ? "kecil" : ukuran == 2 ? "sedang" : "besar");
    }

    private int radius() {
        return ukuran + 1;
    }

    private int tinggi() {
        return ukuran == 1 ? 3 : 4;
    }

    private BlockPos pusat(ServerPlayer player) {
        return player.blockPosition().relative(player.getDirection(), radius() + 3).below();
    }

    @Override
    public String halangan(ServerPlayer player) {
        ServerLevel level = player.level();
        BlockPos c = pusat(player);
        int r = radius();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, 0, -r), c.offset(r, tinggi() + r + 1, r))) {
            if (level.isOutsideBuildHeight(p)) return "Terlalu tinggi atau terlalu rendah untuk membangun di sini.";
            BlockState s = level.getBlockState(p);
            boolean lantai = p.getY() == c.getY();
            if (level.getBlockEntity(p) != null
                || (!lantai && (!s.canBeReplaced() || !s.getFluidState().isEmpty()))) {
                return "Tempatnya belum kosong. Cari tanah datar yang lapang, hadapkan badan ke sana, "
                    + "lalu bilang selesai lagi.";
            }
        }
        return null;
    }

    @Override
    public void beri(ServerPlayer player) {
        ServerLevel level = player.level();
        Gaya g = GAYA.get(gaya);
        Direction hadap = player.getDirection();
        BlockPos c = pusat(player);
        int r = radius();
        int h = tinggi();

        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                set(level, c.offset(x, 0, z), g.lantai());
                boolean tepiX = Math.abs(x) == r;
                boolean tepiZ = Math.abs(z) == r;
                if (!tepiX && !tepiZ) continue;
                for (int y = 1; y <= h; y++) {
                    boolean jendela = y == 2 && ((tepiX && Math.abs(z) <= r - 2) || (tepiZ && Math.abs(x) <= r - 2));
                    set(level, c.offset(x, y, z), tepiX && tepiZ ? g.tiang() : jendela ? g.jendela() : g.dinding());
                }
            }
        }

        // atap: datar, atau bertingkat mengerucut
        for (int lapis = 0; lapis <= (g.atapDatar() ? 0 : r); lapis++) {
            int a = r - lapis;
            for (int x = -a; x <= a; x++) {
                for (int z = -a; z <= a; z++) {
                    if (g.atapDatar() || Math.abs(x) == a || Math.abs(z) == a) {
                        set(level, c.offset(x, h + 1 + lapis, z), g.atap());
                    }
                }
            }
        }

        // perabot
        set(level, c.offset(r - 1, 1, r - 1), Blocks.TORCH);
        set(level, c.offset(1 - r, 1, 1 - r), Blocks.TORCH);
        set(level, c.offset(r - 1, 1, 1 - r), Blocks.TORCH);
        set(level, c.offset(1 - r, 1, r - 1), Blocks.TORCH);
        BlockPos belakang = c.above().relative(hadap, r - 1);
        set(level, belakang, Blocks.CRAFTING_TABLE);
        set(level, belakang.relative(hadap.getClockWise()), Blocks.FURNACE);
        set(level, belakang.relative(hadap.getCounterClockWise()), Blocks.CHEST);

        // pintu menghadap pemain
        BlockPos pintu = c.above().relative(hadap.getOpposite(), r);
        BlockState bawah = g.pintu().defaultBlockState().setValue(DoorBlock.FACING, hadap);
        level.setBlock(pintu, bawah, 2);
        level.setBlock(pintu.above(), bawah.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);
    }

    private static void set(ServerLevel level, BlockPos pos, Block block) {
        // updateShape lewat flag 3 supaya kaca panel tersambung
        level.setBlock(pos, Block.updateFromNeighbourShapes(block.defaultBlockState(), level, pos), 3);
    }
}
