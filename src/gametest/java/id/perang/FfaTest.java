package id.perang;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;

public class FfaTest {
    /** Dimulai setelah tes lain selesai supaya tidak bentrok. */
    @GameTest(maxTicks = 62000)
    public void ffaMace(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        helper.runAfterDelay(52500, () -> { Cmd.verbose = true; Ffa.start(player, Ffa.Mode.MACE); });
        helper.runAfterDelay(52800, () -> {
            Cmd.verbose = false;
            var inv = player.getInventory();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack s = inv.getItem(i);
                if (!s.isEmpty()) sb.append(" ").append(s.getHoverName().getString()).append("x").append(s.getCount());
            }
            System.out.println("FFA inventory:" + sb);
            System.out.println("FFA armor: " + player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getHoverName().getString()
                + " | offhand: " + player.getOffhandItem().getHoverName().getString());
            System.out.println("FFA mace enchant: " + inv.getItem(0).get(DataComponents.ENCHANTMENTS));
            System.out.println("FFA awal: " + Ffa.report());
        });
        for (int t : new int[] {54000, 55500, 57000}) {
            helper.runAfterDelay(t, () -> System.out.println("FFA t=" + (t - 52500) + ": " + Ffa.report()));
        }
        helper.runAfterDelay(58500, () -> {
            Ffa.stop(server);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 68000)
    public void ffaCrystal(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        helper.runAfterDelay(59000, () -> { Cmd.verbose = true; Ffa.start(player, Ffa.Mode.CRYSTAL); });
        helper.runAfterDelay(59300, () -> { Cmd.verbose = false; System.out.println("FFAC awal: " + Ffa.report()); });
        for (int t : new int[] {60500, 62000, 64000}) {
            helper.runAfterDelay(t, () -> System.out.println("FFAC t=" + (t - 59000) + ": " + Ffa.report()));
        }
        helper.runAfterDelay(65500, () -> {
            Ffa.stop(server);
            helper.succeed();
        });
    }
}
