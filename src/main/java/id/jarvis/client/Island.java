package id.jarvis.client;

import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/** Kapsul di atas layar yang bergerak saat Jarvis berbicara. */
final class Island {
    private static final Identifier ICON = Identifier.fromNamespaceAndPath("jarvis", "icon.png");
    private static final int BUKA = 220;

    private static String text = "";
    private static long mulai;
    private static long lama;

    private Island() {
    }

    private static String arah = "";
    private static long arahDiterima;

    /** Dipanggil terus selama penunjuk jalan aktif */
    static void navigasi(String isi) {
        arah = isi;
        arahDiterima = System.currentTimeMillis();
    }

    /** Selama Jarvis tidak bicara, island menampilkan arah jalan */
    private static void renderArah(GuiGraphics g) {
        if (arah.isEmpty() || System.currentTimeMillis() - arahDiterima > 1000) return;
        Font font = Minecraft.getInstance().font;
        int lebar = Math.min(g.guiWidth() - 20, Math.max(120, font.width(arah) + 48));
        int x = (g.guiWidth() - lebar) / 2;
        Kaca.panel(g, x, 4, lebar, 30, 15);
        g.blit(RenderPipelines.GUI_TEXTURED, ICON, x + 6, 9, 0F, 0F, 20, 20, 256, 256, 256, 256);
        g.drawString(font, arah, x + 34, 15, 0xFFFFFFFF);
    }

    /** Samakan lama gelombang dengan panjang audio yang sebenarnya */
    static void sinkron(long ms) {
        mulai = System.currentTimeMillis() - BUKA;
        lama = ms + 500;
    }

    static void show(String isi) {
        text = isi;
        mulai = System.currentTimeMillis();
        // lama bicara diperkirakan dari panjang kalimat
        lama = Math.max(2500, Math.min(14000, isi.length() * 75L));
    }

    static void render(GuiGraphics g, DeltaTracker delta) {
        if (!id.jarvis.JarvisMod.config.dynamicIsland) return;
        long t = System.currentTimeMillis() - mulai;
        if (text.isEmpty() || t > lama + BUKA) {
            renderArah(g);
            return;
        }

        // 0 = tertutup, 1 = terbuka penuh
        float buka = Math.min(1F, Math.min(t / (float) BUKA, (lama + BUKA - t) / (float) BUKA));
        buka = 1F - (1F - buka) * (1F - buka);

        Font font = Minecraft.getInstance().font;
        int lebarPenuh = Math.min(260, g.guiWidth() - 20);
        List<FormattedCharSequence> baris = font.split(Component.literal(text), lebarPenuh - 66);
        int lebar = (int) (40 + (lebarPenuh - 40) * buka);
        int tinggi = 30;
        int x = (g.guiWidth() - lebar) / 2;
        int y = 4;

        Kaca.panel(g, x, y, lebar, tinggi, 15);
        g.blit(RenderPipelines.GUI_TEXTURED, ICON, x + 6, y + 5, 0F, 0F, 20, 20, 256, 256, 256, 256);
        if (buka < 0.95F) return;

        // teks panjang ditampilkan bergantian, dua baris sekali
        int halaman = (baris.size() + 1) / 2;
        int ke = (int) Math.min(halaman - 1, t * halaman / lama);
        int jumlah = Math.min(2, baris.size() - ke * 2);
        for (int i = 0; i < jumlah; i++) {
            g.drawString(font, baris.get(ke * 2 + i), x + 32, y + (jumlah == 1 ? 11 : 6 + i * 10), 0xFFFFFFFF);
        }

        // gelombang suara
        for (int i = 0; i < 5; i++) {
            double gerak = Math.abs(Math.sin(t / 110.0 + i * 1.3) * Math.sin(t / 290.0 + i));
            int h = t < lama - 400 ? 3 + (int) (gerak * 14) : 3;
            int bx = x + lebar - 30 + i * 4;
            g.fill(bx, y + 15 - h / 2, bx + 2, y + 15 - h / 2 + h, 0xFF6FD6FF);
        }
    }
}
