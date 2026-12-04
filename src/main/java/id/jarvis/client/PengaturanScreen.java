package id.jarvis.client;

import id.jarvis.Config;
import id.jarvis.JarvisMod;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Pengaturan sisi pemain: menu di kiri, isinya di kanan. */
final class PengaturanScreen extends Screen {
    private static final String[] MENU = {"Sound", "HUD", "Particle", "Cosmetic"};

    private final Screen induk;
    private int tab;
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

        for (int i = 0; i < MENU.length; i++) {
            int nomor = i;
            TombolKaca b = new TombolKaca(kiri() + 6, 38 + i * 22, 72, () -> MENU[nomor], () -> {
                tab = nomor;
                rebuildWidgets();
            });
            b.terpilih = tab == i;
            addRenderableWidget(b);
        }

        switch (tab) {
            case 0 -> {
                saklar("Balasan suara", () -> c.balasSuara, () -> c.balasSuara = !c.balasSuara);
                saklar("Bacakan arahan jalan", () -> c.bacaArahan, () -> c.bacaArahan = !c.bacaArahan);
                slider("Volume suara", "%", 10, 100, 10, () -> Math.round(c.volumeSuara * 100),
                    v -> c.volumeSuara = v / 100F);
            }
            case 1 -> {
                saklar("HUD koordinat", () -> c.hudKoordinat, () -> c.hudKoordinat = !c.hudKoordinat);
                saklar("HUD nama biome", () -> c.hudBiome, () -> c.hudBiome = !c.hudBiome);
                saklar("Dynamic island", () -> c.dynamicIsland, () -> c.dynamicIsland = !c.dynamicIsland);
                tombol(() -> "Warna kaca: " + nama(Kaca.NAMA, c.warnaKaca),
                    () -> c.warnaKaca = (c.warnaKaca + 1) % Kaca.NAMA.length);
            }
            case 2 -> {
                saklar("Particle saat kena", () -> c.particleHit, () -> c.particleHit = !c.particleHit);
                tombol(() -> "Jenis: " + nama(Efek.NAMA, c.jenisParticle),
                    () -> c.jenisParticle = (c.jenisParticle + 1) % Efek.NAMA.length);
                slider("Jumlah", "", 5, 40, 5, () -> c.jumlahParticle, v -> c.jumlahParticle = v);
            }
            default -> {
                saklar("Kepala (mahkota)", () -> c.cosKepala, () -> c.cosKepala = !c.cosKepala);
                saklar("Muka (visor)", () -> c.cosMuka, () -> c.cosMuka = !c.cosMuka);
                saklar("Badan (inti energi)", () -> c.cosBadan, () -> c.cosBadan = !c.cosBadan);
                saklar("Tangan (gelang)", () -> c.cosTangan, () -> c.cosTangan = !c.cosTangan);
                saklar("Kaki (pelindung)", () -> c.cosKaki, () -> c.cosKaki = !c.cosKaki);
                saklar("Sepatu", () -> c.cosSepatu, () -> c.cosSepatu = !c.cosSepatu);
                tombol(() -> "Warna: " + nama(Cosmetic.WARNA_NAMA, c.warnaCosmetic),
                    () -> c.warnaCosmetic = (c.warnaCosmetic + 1) % Cosmetic.WARNA_NAMA.length);
            }
        }

        addRenderableWidget(new TombolKaca(width / 2 - 100, 204, 200, () -> "Selesai", this::onClose));
    }

    private static String nama(String[] daftar, int i) {
        return daftar[Math.floorMod(i, daftar.length)];
    }

    private int barisY() {
        return 38 + baris++ * 22;
    }

    private void tombol(Supplier<String> label, Runnable aksi) {
        addRenderableWidget(new TombolKaca(kiri() + 96, barisY(), 206, label, aksi));
    }

    private void saklar(String label, BooleanSupplier nilai, Runnable ubah) {
        tombol(() -> label + ": " + (nilai.getAsBoolean() ? "Nyala" : "Mati"), ubah);
    }

    private void slider(String nama, String satuan, int min, int maks, int langkah,
                        java.util.function.IntSupplier ambil, java.util.function.IntConsumer simpan) {
        addRenderableWidget(new SliderKaca(kiri() + 96, barisY(), 206, nama, satuan, min, maks, langkah,
            ambil, simpan));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        // panel digambar dulu supaya tombol berada di atasnya
        Kaca.panel(g, kiri(), 32, 84, 166, 10);
        Kaca.panel(g, kiri() + 90, 32, 218, 166, 10);
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 16, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        JarvisMod.config.save(FabricLoader.getInstance().getConfigDir().resolve("jarvis.json"));
        minecraft.setScreen(induk);
    }
}
