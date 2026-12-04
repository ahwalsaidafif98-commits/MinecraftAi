package id.jarvis.client;

import id.jarvis.Config;
import id.jarvis.JarvisMod;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Pengaturan sisi pemain, dibuka lewat Mod Menu. */
final class PengaturanScreen extends Screen {
    private final Screen induk;
    private int baris;

    PengaturanScreen(Screen induk) {
        super(Component.literal("Pengaturan Jarvis Ai"));
        this.induk = induk;
    }

    @Override
    protected void init() {
        Config c = JarvisMod.config;
        baris = 0;
        tombol(() -> "Balasan suara: " + nyala(c.balasSuara), () -> c.balasSuara = !c.balasSuara);
        tombol(() -> "Bacakan arahan jalan: " + nyala(c.bacaArahan), () -> c.bacaArahan = !c.bacaArahan);
        // 20% sampai 100%, lalu kembali ke awal
        tombol(() -> "Volume suara: " + Math.round(c.volumeSuara * 100) + "%", () -> {
            int persen = Math.round(c.volumeSuara * 100) + 20;
            c.volumeSuara = (persen > 100 ? 20 : persen) / 100F;
        });
        tombol(() -> "Dynamic island: " + nyala(c.dynamicIsland), () -> c.dynamicIsland = !c.dynamicIsland);
        addRenderableWidget(Button.builder(Component.literal("Selesai"), b -> onClose())
            .bounds(width / 2 - 100, 40 + baris * 24 + 12, 200, 20).build());
    }

    private static String nyala(boolean v) {
        return v ? "Nyala" : "Mati";
    }

    private void tombol(Supplier<String> label, Runnable ubah) {
        addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
            ubah.run();
            b.setMessage(Component.literal(label.get()));
        }).bounds(width / 2 - 100, 40 + baris++ * 24, 200, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 18, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        JarvisMod.config.save(FabricLoader.getInstance().getConfigDir().resolve("jarvis.json"));
        minecraft.setScreen(induk);
    }
}
