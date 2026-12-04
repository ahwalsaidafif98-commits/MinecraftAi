package id.jarvis.client;

import id.jarvis.Config;
import id.jarvis.JarvisMod;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Panel koordinat dan nama biome di kiri atas. */
final class Hud {
    private Hud() {
    }

    static void render(GuiGraphics g, DeltaTracker delta) {
        Config c = JarvisMod.config;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || (!c.hudKoordinat && !c.hudBiome)) return;
        if (mc.getDebugOverlay().showDebugScreen()) return; // supaya tidak menumpuk dengan F3

        BlockPos pos = mc.player.blockPosition();
        List<Component> baris = new ArrayList<>();
        if (c.hudKoordinat) {
            baris.add(Component.literal("X " + pos.getX() + "  Y " + pos.getY() + "  Z " + pos.getZ()));
        }
        if (c.hudBiome) {
            mc.level.getBiome(pos).unwrapKey().ifPresent(key -> baris.add(Component.translatable(
                "biome." + key.identifier().getNamespace() + "." + key.identifier().getPath())));
        }
        if (baris.isEmpty()) return;

        int lebar = baris.stream().mapToInt(mc.font::width).max().orElse(0) + 16;
        int tinggi = baris.size() * 11 + 9;
        // di layar sempit diturunkan supaya tidak tertutup dynamic island
        int y = g.guiWidth() < 520 ? 40 : 6;
        Kaca.panel(g, 6, y, lebar, tinggi, 8);
        for (int i = 0; i < baris.size(); i++) {
            g.drawString(mc.font, baris.get(i), 14, y + 6 + i * 11,
                i == 0 && c.hudKoordinat ? 0xFFFFFFFF : 0xFF9FE3FF);
        }
    }
}
