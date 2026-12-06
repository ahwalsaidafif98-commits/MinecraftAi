package id.perang;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public class SkywarsTest {
    /** Dimulai setelah tes lain selesai supaya tidak bentrok. */
    @GameTest(maxTicks = 48000)
    public void skywars(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        helper.runAfterDelay(40600, () -> Skywars.start(player));
        for (int t : new int[] {40800, 42000, 43500, 45000}) {
            helper.runAfterDelay(t, () -> System.out.println("SKYWARS t=" + (t - 40600) + ": " + Skywars.report()));
        }
        helper.runAfterDelay(46000, () -> {
            Skywars.stop(server);
            helper.succeed();
        });
    }
}
