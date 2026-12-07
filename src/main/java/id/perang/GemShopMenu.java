package id.perang;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

/** GUI toko Gem 6 baris, 45 barang per halaman, tombol halaman di baris bawah. */
final class GemShopMenu extends ChestMenu {
    private final SimpleContainer box;
    private int page;

    GemShopMenu(int id, Inventory inv, SimpleContainer box, int page) {
        super(MenuType.GENERIC_9x6, id, inv, box, 6);
        this.box = box;
        this.page = page;
    }

    @Override
    public void clicked(int slot, int button, ContainerInput type, Player player) {
        if (player instanceof ServerPlayer sp && slot >= 0 && slot < 54) {
            if (slot < GemShop.PAGE) {
                int idx = page * GemShop.PAGE + slot;
                if (idx < GemShop.CAT.size()) GemShop.buy(sp, GemShop.CAT.get(idx));
            } else if (slot == 45 && page > 0) {
                page--;
            } else if (slot == 53 && (page + 1) * GemShop.PAGE < GemShop.CAT.size()) {
                page++;
            }
            GemShop.fill(box, page, sp);
        }
        broadcastFullState();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }
}
