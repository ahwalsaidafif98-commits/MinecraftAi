package id.perang;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;

public class PerangTest {
    /** Bangun map di area yang BELUM dimuat, lalu periksa bangunan, chest, dan bot. */
    @GameTest(maxTicks = 1200)
    public void pertandingan(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        var level = server.overworld();

        // Perbandingan: cara lama (/fill) di area yang belum dimuat
        Cmd.verbose = true;
        Cmd.run(server, "fill 9000 200 9000 9001 200 9001 minecraft:bricks");
        Cmd.verbose = false;

        Arena.build(server);
        int chests = 0;
        for (int[] house : Arena.HOUSES) {
            for (int side : new int[] {-3, 3}) {
                BlockPos pos = new BlockPos(Arena.X + house[0] + side, Arena.Y + 1, Arena.Z + house[1] + side);
                if (level.getBlockEntity(pos) instanceof Container c && !c.isEmpty()) chests++;
            }
        }
        System.out.println("HASIL chest berisi = " + chests);
        check(chests == 24, "chest");

        var player = helper.makeMockServerPlayerInLevel();
        Match.start(player, true);
        helper.runAfterDelay(130, () -> {
            System.out.println("HASIL bot hidup saat persiapan = " + Match.aliveBots());
            check(Match.aliveBots() == 39, "bot");
            System.out.println("HASIL nyawa bos = " + Match.bossHealth());
            check(Match.bossHealth() == 80, "bos");
            player.setYRot(0);
            player.setItemInHand(InteractionHand.MAIN_HAND, Gun.grenade(1));
            check(Guns.tryShoot(player, player.getItemInHand(InteractionHand.MAIN_HAND)), "granat");
        });
        helper.runAfterDelay(900, () -> {
            System.out.println("HASIL bot hidup setelah bertempur = " + Match.aliveBots());
            System.out.println("HASIL total nyawa bot = " + Match.totalHealth());
            if (Match.aliveBots() >= 0) {
                Match.testAirdrop();
                int[] d = Match.drop();
                BlockPos pos = new BlockPos(Arena.X + d[0], Arena.Y + 1, Arena.Z + d[1]);
                check(level.getBlockEntity(pos) instanceof Container c && !c.isEmpty(), "peti bantuan");
                System.out.println("HASIL peti bantuan berisi");
            } else {
                System.out.println("HASIL pertandingan sudah selesai sebelum tes peti");
            }
            Match.stop(server);
            helper.succeed();
        });
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new IllegalStateException("GAGAL: " + what);
    }
}
