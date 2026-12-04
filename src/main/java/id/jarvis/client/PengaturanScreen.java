package id.jarvis.client;

import id.jarvis.Config;
import id.jarvis.JarvisMod;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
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
        addRenderableWidget(new Volume(width / 2 - 100, 40 + baris++ * 24));
        tombol(() -> "Dynamic island: " + nyala(c.dynamicIsland), () -> c.dynamicIsland = !c.dynamicIsland);
        addRenderableWidget(Button.builder(Component.literal("Selesai"), b -> onClose())
            .bounds(width / 2 - 100, 40 + baris * 24 + 12, 200, 20).build());
    }

    /** Slider 10% sampai 100%, naik per 10 */
    private static final class Volume extends AbstractSliderButton {
        Volume(int x, int y) {
            super(x, y, 200, 20, Component.empty(),
                (Math.max(10, Math.min(100, JarvisMod.config.volumeSuara * 100)) - 10) / 90.0);
            updateMessage();
        }

        private int persen() {
            return 10 + (int) Math.round(value * 9) * 10;
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal("Volume suara: " + persen() + "%"));
        }

        @Override
        protected void applyValue() {
            JarvisMod.config.volumeSuara = persen() / 100F;
            value = (persen() - 10) / 90.0; // tombol geser menempel di kelipatan 10
        }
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
