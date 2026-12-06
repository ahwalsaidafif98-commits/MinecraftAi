package id.perang;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

/** GUI toko: klik item untuk membeli. Item tidak bisa diambil atau dipindah. */
final class ShopMenu extends ChestMenu {
    ShopMenu(int id, Inventory inv, SimpleContainer items) {
        super(MenuType.GENERIC_9x3, id, inv, items, 3);
    }

    @Override
    public void clicked(int slot, int button, ContainerInput type, Player player) {
        if (slot >= 0 && slot < Shop.ALL.size() && player instanceof ServerPlayer sp) Shop.buy(sp, Shop.ALL.get(slot).id());
        broadcastFullState();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }
}
