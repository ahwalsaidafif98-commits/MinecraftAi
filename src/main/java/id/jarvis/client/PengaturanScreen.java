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

/** Pengaturan sisi pemain: menu Sound dan HUD di kiri, isinya di kanan. */
final class PengaturanScreen extends Screen {
    private final Screen induk;
    private boolean tabHud;
    private int baris;

    PengaturanScreen(Screen induk) {
        super(Component.literal("Pengaturan Jarvis Ai"));
        this.induk = induk;
    }

    private int kiri() {
        return width / 2 - 155;
    }

    @Override
    protected void init() {
        Config c = JarvisMod.config;
        baris = 0;

        menu("Sound", false, 48);
        menu("HUD", true, 72);

        if (tabHud) {
            tombol(() -> "HUD koordinat: " + nyala(c.hudKoordinat), () -> c.hudKoordinat = !c.hudKoordinat);
            tombol(() -> "HUD nama biome: " + nyala(c.hudBiome), () -> c.hudBiome = !c.hudBiome);
            tombol(() -> "Dynamic island: " + nyala(c.dynamicIsland), () -> c.dynamicIsland = !c.dynamicIsland);
        } else {
            tombol(() -> "Balasan suara: " + nyala(c.balasSuara), () -> c.balasSuara = !c.balasSuara);
            tombol(() -> "Bacakan arahan jalan: " + nyala(c.bacaArahan), () -> c.bacaArahan = !c.bacaArahan);
            addRenderableWidget(new Volume(kiri() + 96, 48 + baris++ * 24));
        }

        addRenderableWidget(Button.builder(Component.literal("Selesai"), b -> onClose())
            .bounds(width / 2 - 100, 140, 200, 20).build());
    }

    private void menu(String nama, boolean hud, int y) {
        Button b = Button.builder(Component.literal(nama), x -> {
            tabHud = hud;
            rebuildWidgets();
        }).bounds(kiri() + 6, y, 72, 20).build();
        b.active = tabHud != hud; // menu yang sedang dibuka tampak redup
        addRenderableWidget(b);
    }

    private static String nyala(boolean v) {
        return v ? "Nyala" : "Mati";
    }

    private void tombol(Supplier<String> label, Runnable ubah) {
        addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
            ubah.run();
            b.setMessage(Component.literal(label.get()));
        }).bounds(kiri() + 96, 48 + baris++ * 24, 206, 20).build());
    }

    /** Slider 10% sampai 100%, naik per 10 */
    private static final class Volume extends AbstractSliderButton {
        Volume(int x, int y) {
            super(x, y, 206, 20, Component.empty(),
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

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        // panel kaca digambar dulu supaya tombol berada di atasnya
        Kaca.panel(g, kiri(), 40, 84, 90, 10);
        Kaca.panel(g, kiri() + 90, 40, 218, 90, 10);
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 20, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        JarvisMod.config.save(FabricLoader.getInstance().getConfigDir().resolve("jarvis.json"));
        minecraft.setScreen(induk);
    }
}
