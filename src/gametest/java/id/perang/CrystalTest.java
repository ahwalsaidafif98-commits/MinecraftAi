package id.perang;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public class CrystalTest {
    /** Dimulai setelah tes lain selesai supaya tidak bentrok. */
    @GameTest(maxTicks = 54000)
    public void crystal(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        helper.runAfterDelay(46600, () -> CrystalPvp.start(player));
        for (int t : new int[] {46900, 48000, 49500, 51000}) {
            helper.runAfterDelay(t, () -> System.out.println("CRYSTAL t=" + (t - 46600) + ": " + CrystalPvp.report()));
        }
        helper.runAfterDelay(52000, () -> {
            CrystalPvp.stop(server);
            helper.succeed();
        });
    }
}
