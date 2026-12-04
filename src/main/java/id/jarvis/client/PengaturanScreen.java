package id.jarvis.client;

import id.jarvis.Config;
import id.jarvis.JarvisMod;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Pengaturan sisi pemain: menu di kiri, isinya di kanan. */
final class PengaturanScreen extends Screen {
    private static final String[] MENU = {"Karakter AI & Suara", "HUD", "Particle", "Cosmetic"};

    private final Screen induk;
    private int tab;
    private int baris;

    PengaturanScreen(Screen induk) {
        super(Component.literal("Pengaturan AI"));
        this.induk = induk;
    }

    private int kiri() {
        return width / 2 - 158;
    }

    @Override
    protected void init() {
        Config c = JarvisMod.config;
        baris = 0;

        for (int i = 0; i < MENU.length; i++) {
            int nomor = i;
            TombolKaca b = new TombolKaca(kiri() + 4, 38 + i * 22, 104, () -> MENU[nomor], () -> {
                tab = nomor;
                rebuildWidgets();
            });
            b.terpilih = tab == i;
            addRenderableWidget(b);
        }

        switch (tab) {
            case 0 -> {
                tombol(() -> "Karakter: " + c.tampil(), () -> {
                    Suara.berhenti();
                    c.pilihKarakter(c.jarvis() ? "yuki" : "jarvis");
                });
                saklar("Balasan suara", () -> c.balasSuara, () -> c.balasSuara = !c.balasSuara);
                saklar("Bacakan arahan jalan", () -> c.bacaArahan, () -> c.bacaArahan = !c.bacaArahan);
                slider("Volume suara", "%", 10, 100, 10, () -> Math.round(c.volumeSuara * 100),
                    v -> c.volumeSuara = v / 100F);
                tombol(() -> "Tes suara " + c.tampil(),
                    () -> Suara.bicara("Halo, aku " + c.tampil() + ". Ini suaraku.", c.jarvis()));
                // isinya sengaja tidak ditampilkan lagi supaya key tidak terlihat saat rekam layar
                EditBox kunci = new EditBox(font, kiri() + 120, barisY(), 192, 20, Component.literal("API key Gemini"));
                kunci.setMaxLength(200);
                kunci.setHint(Component.literal(c.keySuara().isEmpty()
                    ? "Tempel API key Gemini di sini" : "Key tersimpan (tempel untuk ganti)"));
                kunci.setResponder(v -> {
                    if (!v.isBlank()) c.geminiKey = v.trim();
                });
                addRenderableWidget(kunci);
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
                // dua kolom supaya muat di layar kecil
                kecil("Kepala", () -> c.cosKepala, () -> c.cosKepala = !c.cosKepala);
                kecil("Muka", () -> c.cosMuka, () -> c.cosMuka = !c.cosMuka);
                kecil("Badan", () -> c.cosBadan, () -> c.cosBadan = !c.cosBadan);
                kecil("Tangan", () -> c.cosTangan, () -> c.cosTangan = !c.cosTangan);
                kecil("Kaki", () -> c.cosKaki, () -> c.cosKaki = !c.cosKaki);
                kecil("Sepatu", () -> c.cosSepatu, () -> c.cosSepatu = !c.cosSepatu);
                kecil("Sayap", () -> c.cosSayap, () -> c.cosSayap = !c.cosSayap);
                addRenderableWidget(new TombolKaca(kiri() + 120 + 98, 38 + 3 * 22, 94,
                    () -> nama(Cosmetic.WARNA_NAMA, c.warnaCosmetic),
                    () -> c.warnaCosmetic = (c.warnaCosmetic + 1) % Cosmetic.WARNA_NAMA.length));
                addRenderableWidget(new TombolKaca(kiri() + 120, 38 + 4 * 22, 94,
                    () -> "Topi: " + nama(Cosmetic.TOPI_NAMA, c.topi),
                    () -> c.topi = (c.topi + 1) % Cosmetic.TOPI_NAMA.length));
                addRenderableWidget(new TombolKaca(kiri() + 120 + 98, 38 + 4 * 22, 94,
                    () -> "Boneka: " + (c.cosBoneka ? "Nyala" : "Mati"), () -> c.cosBoneka = !c.cosBoneka));
                addRenderableWidget(new TombolKaca(kiri() + 120, 38 + 5 * 22, 192,
                    () -> "Warna topi & boneka: " + nama(Cosmetic.IMUT_NAMA, c.warnaImut),
                    () -> c.warnaImut = (c.warnaImut + 1) % Cosmetic.IMUT_NAMA.length));
                addRenderableWidget(new TombolKaca(kiri() + 120, 38 + 6 * 22, 192,
                    () -> "Armor: " + (c.sembunyikanArmor ? "Disembunyikan" : "Terlihat"),
                    () -> c.sembunyikanArmor = !c.sembunyikanArmor));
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
        addRenderableWidget(new TombolKaca(kiri() + 120, barisY(), 192, label, aksi));
    }

    private void saklar(String label, BooleanSupplier nilai, Runnable ubah) {
        tombol(() -> label + ": " + (nilai.getAsBoolean() ? "Nyala" : "Mati"), ubah);
    }

    private void kecil(String label, BooleanSupplier nilai, Runnable ubah) {
        int nomor = baris++;
        addRenderableWidget(new TombolKaca(kiri() + 120 + nomor % 2 * 98, 38 + nomor / 2 * 22, 94,
            () -> label + ": " + (nilai.getAsBoolean() ? "Nyala" : "Mati"), ubah));
    }

    private void slider(String nama, String satuan, int min, int maks, int langkah,
                        java.util.function.IntSupplier ambil, java.util.function.IntConsumer simpan) {
        addRenderableWidget(new SliderKaca(kiri() + 120, barisY(), 192, nama, satuan, min, maks, langkah,
            ambil, simpan));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        // panel digambar dulu supaya tombol berada di atasnya
        Kaca.panel(g, kiri(), 32, 112, 166, 10);
        Kaca.panel(g, kiri() + 116, 32, 200, 166, 10);
        super.render(g, mouseX, mouseY, delta);
        if (tab == 0) g.drawCenteredString(font, Suara.status, kiri() + 216, 176, 0xFFFFE08A);
        g.drawCenteredString(font, title, width / 2, 16, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        JarvisMod.config.save(FabricLoader.getInstance().getConfigDir().resolve("jarvis.json"));
        minecraft.setScreen(induk);
    }
}
