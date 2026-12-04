package id.jarvis.client;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Slider dengan kelipatan tetap. */
final class SliderKaca extends AbstractWidget {
    private final String nama;
    private final String satuan;
    private final int min;
    private final int maks;
    private final int langkah;
    private final IntSupplier ambil;
    private final IntConsumer simpan;

    SliderKaca(int x, int y, int w, String nama, String satuan, int min, int maks, int langkah,
               IntSupplier ambil, IntConsumer simpan) {
        super(x, y, w, 20, Component.literal(nama));
        this.nama = nama;
        this.satuan = satuan;
        this.min = min;
        this.maks = maks;
        this.langkah = langkah;
        this.ambil = ambil;
        this.simpan = simpan;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int nilai = Math.max(min, Math.min(maks, ambil.getAsInt()));
        Kaca.bulat(g, getX(), getY(), getWidth(), getHeight(), 7, Tema.KARTU);
        int isi = 12 + (getWidth() - 12) * (nilai - min) / (maks - min);
        Kaca.bulat(g, getX(), getY(), isi, getHeight(), 7, Tema.TEPI);
        String teks = nama + ": " + nilai + satuan;
        var font = Minecraft.getInstance().font;
        g.drawString(font, teks, getX() + (getWidth() - font.width(teks)) / 2, getY() + 6, Tema.TEKS, false);
    }

    private void geser(double mouseX) {
        double bagian = Math.max(0, Math.min(1, (mouseX - getX() - 4) / (getWidth() - 8)));
        simpan.accept(min + (int) Math.round(bagian * (maks - min) / langkah) * langkah);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        geser(event.x());
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
        geser(event.x());
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
