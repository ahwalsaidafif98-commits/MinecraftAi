package id.perang;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public class GemTest {
    @GameTest(maxTicks = 60000)
    public void gem(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        helper.runAfterDelay(54000, () -> { Cmd.verbose = true; Cmd.run(server, "forceload add -48 -48 48 48"); Gem.start(player); });
        for (int t : new int[] {54300, 55000, 56000, 57000}) {
            helper.runAfterDelay(t, () -> System.out.println("GEM t=" + (t - 54000) + ": " + Gem.report()));
        }
        helper.runAfterDelay(57200, () -> {
            Gem.add(player.getScoreboardName(), 5000);
            GemShop.buyId(player, "iron_sword");
            GemShop.open(player);
            Gem.teleport(player, null);
            System.out.println("GEM beli: " + Gem.report() + " katalog=" + GemShop.CAT.size());
        });
        helper.runAfterDelay(58000, () -> {
            Gem.stop(server); Cmd.run(server, "forceload remove all");
            Cmd.verbose = false;
            helper.succeed();
        });
    }
}
