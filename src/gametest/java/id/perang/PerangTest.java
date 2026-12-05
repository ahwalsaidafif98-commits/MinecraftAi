package id.perang;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Container;

public class PerangTest {
    /** Bangun map di area yang BELUM dimuat, lalu periksa bangunan, chest, dan bot. */
    @GameTest(maxTicks = 600)
    public void pertandingan(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        var level = server.overworld();

        // Perbandingan: cara lama (/fill) di area yang belum dimuat
        Cmd.verbose = true;
        Cmd.run(server, "fill 9000 200 9000 9001 200 9001 minecraft:bricks");
        Cmd.verbose = false;

        Arena.build(server);
        check(level.getBlockState(new BlockPos(Arena.X - 36, Arena.Y + 1, Arena.Z - 32)).toString().contains("bricks"), "bangunan");
        int chests = 0;
        for (int gx = -1; gx <= 1; gx++) {
            for (int gz = -1; gz <= 1; gz++) {
                int x = Arena.X + gx * 32 + (gx == 0 ? 10 : 0);
                int z = Arena.Z + gz * 32 + (gz == 0 ? 10 : 0);
                for (int side : new int[] {-3, 3}) {
                    if (level.getBlockEntity(new BlockPos(x + side, Arena.Y + 1, z + side)) instanceof Container c && !c.isEmpty()) chests++;
                }
            }
        }
        System.out.println("HASIL chest berisi = " + chests);
        check(chests == 18, "chest");

        var player = helper.makeMockServerPlayerInLevel();
        Match.start(player, true);
        helper.runAfterDelay(130, () -> {
            System.out.println("HASIL bot hidup saat persiapan = " + Match.aliveBots());
            check(Match.aliveBots() == 19, "bot");
        });
        helper.runAfterDelay(500, () -> {
            System.out.println("HASIL bot hidup setelah bertempur = " + Match.aliveBots());
            Match.stop(server);
            helper.succeed();
        });
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new IllegalStateException("GAGAL: " + what);
    }
}
