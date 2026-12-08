package id.perang;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public class DuelsTest {
    @GameTest(maxTicks = 66000)
    public void duels(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        helper.runAfterDelay(60000, () -> { Cmd.verbose = true; Duels.start(player, "bang jago", false); });
        for (int t : new int[] {60300, 61000, 62500}) {
            helper.runAfterDelay(t, () -> System.out.println("DUELS t=" + (t - 60000) + ": " + Duels.report()));
        }
        helper.runAfterDelay(63500, () -> { Duels.stop(server); Cmd.verbose = false; helper.succeed(); });
    }
}
