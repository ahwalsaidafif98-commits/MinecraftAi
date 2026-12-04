package id.jarvis.client;

import net.minecraft.client.gui.GuiGraphics;

/** Gambar panel bergaya liquid glass: tembus pandang, tepi terang, pantulan di atas. */
final class Kaca {
    private Kaca() {
    }

    static void panel(GuiGraphics g, int x, int y, int w, int h, int radius) {
        bulat(g, x - 1, y - 1, w + 2, h + 2, radius + 1, 0x38FFFFFF); // tepi
        bulat(g, x, y, w, h, radius, 0x8C141A2E);                     // badan kaca
        bulat(g, x + 2, y + 1, w - 4, h / 2, Math.max(1, radius - 2), 0x14FFFFFF); // kilau atas
        int r = Math.min(radius, h / 2);
        g.fill(x + r, y, x + w - r, y + 1, 0x70FFFFFF);               // garis pantulan
    }

    /** Persegi bersudut bulat */
    static void bulat(GuiGraphics g, int x, int y, int w, int h, int radius, int warna) {
        double r = Math.min(radius, Math.min(w, h) / 2.0);
        for (int baris = 0; baris < h; baris++) {
            double d = Math.max(0, Math.max(r - baris - 0.5, baris + 0.5 - (h - r)));
            int potong = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - d * d)));
            g.fill(x + potong, y + baris, x + w - potong, y + baris + 1, warna);
        }
    }
}
