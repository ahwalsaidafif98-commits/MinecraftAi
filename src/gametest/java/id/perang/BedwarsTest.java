package id.perang;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class BedwarsTest {
    /** Dimulai setelah PerangTest selesai supaya tidak bentrok. */
    @GameTest(maxTicks = 42000)
    public void bedwars(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        helper.runAfterDelay(34500, () -> Bedwars.start(player));
        helper.runAfterDelay(34700, () -> {
            System.out.println("BEDWARS awal: " + Bedwars.report());
            player.getInventory().add(new ItemStack(Items.IRON_INGOT, 20));
            Shop.buy(player, "pedang_batu");
            check(Shop.count(player, Items.IRON_INGOT) == 10 && Shop.count(player, Items.STONE_SWORD) == 1, "beli");
            Shop.take(player, Items.STONE_SWORD, 1);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE_SWORD));
            Shop.sell(player);
            check(Shop.count(player, Items.IRON_INGOT) == 15, "jual");
            System.out.println("BEDWARS toko beli+jual OK");
            Shop.open(player);
            check(player.containerMenu instanceof ShopMenu, "gui toko");
            System.out.println("BEDWARS gui toko terbuka OK");
        });
        helper.runAfterDelay(35500, () -> System.out.println("BEDWARS menit 1: " + Bedwars.report()));
        helper.runAfterDelay(36700, () -> System.out.println("BEDWARS menit 2: " + Bedwars.report()));
        helper.runAfterDelay(38000, () -> System.out.println("BEDWARS menit 3.5: " + Bedwars.report()));
        helper.runAfterDelay(40000, () -> {
            System.out.println("BEDWARS menit 5: " + Bedwars.report());
            Bedwars.stop(server);
            helper.succeed();
        });
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new IllegalStateException("GAGAL: " + what);
    }
}
