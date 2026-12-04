package id.jarvis.client;

import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Tombol yang tampilannya digambar oleh pemanggil. */
final class Tombol extends AbstractWidget {
    interface Gambar {
        void gambar(GuiGraphics g, int x, int y, int w, int h, boolean sorot);
    }

    private final Supplier<String> keterangan;
    private final Gambar gambar;
    private final Runnable aksi;

    Tombol(int x, int y, int w, int h, Supplier<String> keterangan, Gambar gambar, Runnable aksi) {
        super(x, y, w, h, Component.literal(keterangan.get()));
        this.keterangan = keterangan;
        this.gambar = gambar;
        this.aksi = aksi;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
        gambar.gambar(g, getX(), getY(), getWidth(), getHeight(), isHoveredOrFocused());
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        aksi.run();
        setMessage(Component.literal(keterangan.get()));
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
