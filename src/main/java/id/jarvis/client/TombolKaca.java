package id.jarvis.client;

import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Tombol transparan bergaya kaca. */
class TombolKaca extends AbstractWidget {
    private final Supplier<String> label;
    private final Runnable aksi;
    boolean terpilih;

    TombolKaca(int x, int y, int w, Supplier<String> label, Runnable aksi) {
        super(x, y, w, 20, Component.literal(label.get()));
        this.label = label;
        this.aksi = aksi;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Kaca.panel(g, getX(), getY(), getWidth(), getHeight(), 8);
        if (terpilih || isHoveredOrFocused()) {
            Kaca.bulat(g, getX(), getY(), getWidth(), getHeight(), 8, terpilih ? 0x48FFFFFF : 0x28FFFFFF);
        }
        g.drawCenteredString(Minecraft.getInstance().font, label.get(),
            getX() + getWidth() / 2, getY() + 6, 0xFFFFFFFF);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        aksi.run();
        setMessage(Component.literal(label.get()));
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
