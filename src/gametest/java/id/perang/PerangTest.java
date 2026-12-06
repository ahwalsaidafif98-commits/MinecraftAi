package id.perang;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Container;

public class PerangTest {
    /** Jalankan satu pertandingan: piramida, bot looting selama masa damai, masa bebas, perang akhir. */
    @GameTest(maxTicks = 36000)
    public void pertandingan(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        var player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        Match.start(player, false);

        helper.runAfterDelay(100, () -> {
            Match match = Match.current();
            check(match != null && match.phase() == Match.Phase.PEACE, "masa damai");
            int filled = 0;
            for (BlockPos pos : match.chests()) {
                if (match.level().getBlockEntity(pos) instanceof Container c && !c.isEmpty()) filled++;
            }
            System.out.println("HASIL chest piramida berisi = " + filled + ", bot = " + match.bots().size());
            check(filled == 165 && match.bots().size() == 40, "piramida/bot");
            check(!Match.allowDamage(match.bots().get(0).mob, match.bots().get(1).mob), "damai harus aman");
            Match.invite(player, match.bots().get(0).mob);
            check(match.bots().get(0).ally, "ajak tim");
        });
        helper.runAfterDelay(1300, () -> report("damai menit 1"));
        helper.runAfterDelay(3700, () -> report("damai menit 3"));
        helper.runAfterDelay(6000, () -> report("damai menit 5"));
        helper.runAfterDelay(6300, () -> {
            check(Match.current() != null && Match.current().phase() == Match.Phase.FREE, "masa bebas");
        });
        // Masa bebas dibiarkan berjalan penuh 20 menit
        helper.runAfterDelay(12000, () -> report("bebas menit 5"));
        helper.runAfterDelay(18000, () -> report("bebas menit 10"));
        helper.runAfterDelay(29900, () -> report("bebas menit 20"));
        helper.runAfterDelay(29950, () -> Cmd.verbose = true);
        helper.runAfterDelay(30400, () -> report("practice akhir, 10 detik pertama"));
        helper.runAfterDelay(31300, () -> {
            report("practice akhir");
            Match match = Match.current();
            check(match == null || match.phase() == Match.Phase.FINAL, "practice akhir");
        });
        helper.runAfterDelay(34000, () -> {
            Cmd.verbose = false;
            report("akhir tes");
            Match.stop(server);
            helper.succeed();
        });
    }

    private static void report(String when) {
        Match match = Match.current();
        if (match == null) {
            System.out.println("HASIL " + when + ": pertandingan sudah selesai");
            return;
        }
        int alive = 0, full = 0, pieces = 0;
        for (Bot bot : match.bots()) {
            if (!bot.mob.isAlive()) continue;
            alive++;
            if (Gear.fullDiamond(bot.mob)) full++;
            for (int s = 0; s < Gear.SLOTS.length; s++) {
                if (Gear.rank(s, bot.mob.getItemBySlot(Gear.SLOTS[s])) > 0) pieces++;
            }
        }
        System.out.println("HASIL " + when + ": bot hidup = " + alive + ", full diamond = " + full
            + ", total perlengkapan = " + pieces);
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new IllegalStateException("GAGAL: " + what);
    }
}
