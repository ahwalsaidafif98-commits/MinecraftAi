package id.izumi.mod.client;

import java.util.List;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** "Dynamic island" Izumi: pil hitam di atas layar yang melebar, bergelombang saat dia bicara, dan berubah sesuai emosi. */
final class IzumiIsland {
    private static float vis = 0f;       // 0 tersembunyi .. 1 tampil penuh
    private static float width = 90f;
    private static float height = 34f;
    private static float amp = 0f;       // amplitudo gelombang (dihaluskan)
    private static long lastNanos = System.nanoTime();
    private static final int BARS = 11;

    private IzumiIsland() {}

    private static void pill(GuiGraphics g, int x, int y, int w, int h, int color) {
        int r = Math.min(h / 2, 14);
        for (int row = 0; row < h; row++) {
            double d = 0;
            if (row < r) {
                d = r - row - 0.5;
            } else if (row >= h - r) {
                d = row - (h - r) + 0.5;
            }
            int inset = d > 0 ? (int) Math.round(r - Math.sqrt(Math.max(0.0, (double) r * r - d * d))) : 0;
            g.fill(x + inset, y + row, x + w - inset, y + row + 1, color);
        }
    }

    static void render(GuiGraphics g, DeltaTracker delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastNanos) / 1.0e9f);
        lastNanos = now;
        float k = 1f - (float) Math.exp(-dt * 12f);

        boolean show = Speech.hold > 0;
        vis += ((show ? 1f : 0f) - vis) * k;
        amp += ((Speech.speaking() ? 1f : 0.12f) - amp) * (1f - (float) Math.exp(-dt * 18f));
        if (vis < 0.01f) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        int screenW = g.guiWidth();
        String message = Speech.text;

        int textMax = 190;
        List<FormattedCharSequence> lines = font.split(Component.literal(message), textMax);
        int shown = Math.min(lines.size(), 4);
        int textW = 0;
        for (int i = 0; i < shown; i++) {
            textW = Math.max(textW, font.width(lines.get(i)));
        }
        float targetW = Math.max(150f, 24 + 10 + textW + 10 + BARS * 5 + 14);
        float targetH = Math.max(34f, 14 + shown * 10);
        width += (targetW - width) * k;
        height += (targetH - height) * k;

        int emo = Speech.emotion;
        int accent = emo == 1 ? 0xFFFF8FB8 : emo == 2 ? 0xFFFF5A5A : 0xFFB48CFF;
        float t = now / 1.0e9f;
        float shakeX = emo == 2 ? (float) Math.sin(t * 40f) * 1.2f : 0f;
        float bobY = (float) Math.sin(t * (emo == 1 ? 9f : 3f)) * (emo == 1 ? 1.5f : 0.6f) * (0.4f + amp);

        int w = Math.round(width);
        int h = Math.round(height);
        int x = Math.round((screenW - w) / 2f + shakeX);
        int y = Math.round(6f - (1f - vis) * (h + 10) + bobY);

        // glow berdenyut sesuai suara
        int glow = Math.round(2f + amp * 3f);
        int glowAlpha = (int) (60 + 60 * amp) << 24;
        pill(g, x - glow, y - glow, w + glow * 2, h + glow * 2, (accent & 0x00FFFFFF) | glowAlpha);
        pill(g, x, y, w, h, 0xF2000000);

        // wajah
        int[][] face = Faces.pixels(emo);
        int fx = x + 10;
        int fy = y + (h - Faces.SIZE * 2) / 2;
        for (int py = 0; py < Faces.SIZE; py++) {
            for (int px = 0; px < Faces.SIZE; px++) {
                int c = face[py][px];
                if (c != 0) {
                    g.fill(fx + px * 2, fy + py * 2, fx + px * 2 + 2, fy + py * 2 + 2, c);
                }
            }
        }

        // teks
        int tx = fx + Faces.SIZE * 2 + 10;
        int ty = y + (h - shown * 10) / 2 + 1;
        for (int i = 0; i < shown; i++) {
            g.drawString(font, lines.get(i), tx, ty + i * 10, 0xFFFFFFFF, false);
        }

        // gelombang suara di sisi kanan
        int bx = x + w - 14 - BARS * 5;
        int cy = y + h / 2;
        int maxHalf = Math.max(4, h / 2 - 5);
        for (int i = 0; i < BARS; i++) {
            float phase = t * 11f + i * 0.75f;
            float wave = 0.5f + 0.5f * (float) Math.sin(phase) * (0.6f + 0.4f * (float) Math.sin(t * 5.3f + i * 1.9f));
            int half = Math.max(1, Math.round(1 + (maxHalf - 1) * wave * amp));
            int hue = accent | 0xFF000000;
            g.fill(bx + i * 5, cy - half, bx + i * 5 + 3, cy + half, hue);
        }
    }
}
