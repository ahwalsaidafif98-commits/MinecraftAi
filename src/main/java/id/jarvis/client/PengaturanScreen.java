package id.jarvis.client;

import id.jarvis.Config;
import id.jarvis.JarvisMod;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Menu MineAi: ikon di kiri atas, menu General di bawahnya, isi di kanan. */
final class PengaturanScreen extends Screen {
    private static final Identifier IKON = Identifier.fromNamespaceAndPath("jarvis", "icon_menu.png");

    private final Screen induk;
    private int baris;
    private int x0, y0, lebar, tinggi, isiX, isiLebar;

    PengaturanScreen(Screen induk) {
        super(Component.literal("MineAi"));
        this.induk = induk;
    }

    @Override
    protected void init() {
        Config c = JarvisMod.config;
        lebar = Math.min(width - 8, 360);
        tinggi = Math.min(height - 8, 232);
        x0 = (width - lebar) / 2;
        y0 = (height - tinggi) / 2;
        isiX = x0 + 100;
        isiLebar = lebar - 108;
        baris = 0;

        menuGeneral();
        tombolAksen(x0 + 6, y0 + tinggi - 28, 80, 20, "Selesai", this::onClose);

        pilihan("Karakter AI", c::tampil, () -> {
            Suara.berhenti();
            c.pilihKarakter(c.jarvis() ? "yuki" : "jarvis");
        });
        saklar("HUD koordinat", () -> c.hudKoordinat, () -> c.hudKoordinat = !c.hudKoordinat);
        saklar("HUD nama biome", () -> c.hudBiome, () -> c.hudBiome = !c.hudBiome);
        saklar("Dynamic island", () -> c.dynamicIsland, () -> c.dynamicIsland = !c.dynamicIsland);
        pilihan("Warna kaca HUD", () -> nama(Kaca.NAMA, c.warnaKaca),
            () -> c.warnaKaca = (c.warnaKaca + 1) % Kaca.NAMA.length);
        saklar("Particle saat kena", () -> c.particleHit, () -> c.particleHit = !c.particleHit);
        pilihan("Jenis particle", () -> nama(Efek.NAMA, c.jenisParticle),
            () -> c.jenisParticle = (c.jenisParticle + 1) % Efek.NAMA.length);
        slider("Jumlah particle", "", 5, 40, 5, () -> c.jumlahParticle, v -> c.jumlahParticle = v);
    }

    // ---------- komponen umum ----------

    private void menuGeneral() {
        addRenderableWidget(new Tombol(x0 + 6, y0 + 52, 80, 22, () -> "General", (g, x, y, w, h, sorot) -> {
            Kaca.bulat(g, x, y, w, h, 7, Tema.AKSEN);
            g.drawString(font, "General", x + 8, y + 7, Tema.PUTIH, false);
        }, () -> {
        }));
    }

    private void tombolAksen(int x, int y, int w, int h, String label, Runnable aksi) {
        addRenderableWidget(new Tombol(x, y, w, h, () -> label, (g, bx, by, bw, bh, sorot) -> {
            Kaca.bulat(g, bx, by, bw, bh, 8, sorot ? 0xFF1F8FD8 : Tema.AKSEN);
            tengah(g, label, bx + bw / 2, by + (bh - 8) / 2, Tema.PUTIH);
        }, aksi));
    }

    private int barisY() {
        return y0 + 28 + baris++ * 23;
    }

    /** Baris dengan sakelar di kanan */
    private Tombol baris(int x, int y, int w, String label, BooleanSupplier nilai, Runnable ubah) {
        return new Tombol(x, y, w, 20, () -> label + ": " + (nilai.getAsBoolean() ? "Nyala" : "Mati"),
            (g, bx, by, bw, bh, sorot) -> {
                boolean on = nilai.getAsBoolean();
                Kaca.bulat(g, bx, by, bw, bh, 7, sorot ? Tema.SOROT : Tema.KARTU);
                g.drawString(font, label, bx + 7, by + 6, Tema.TEKS, false);
                Kaca.bulat(g, bx + bw - 29, by + 4, 24, 12, 6, on ? Tema.AKSEN : Tema.MATI);
                Kaca.bulat(g, bx + bw - (on ? 16 : 28), by + 5, 10, 10, 5, Tema.PUTIH);
            }, ubah);
    }

    private void saklar(String label, BooleanSupplier nilai, Runnable ubah) {
        addRenderableWidget(baris(isiX, barisY(), isiLebar, label, nilai, ubah));
    }

    /** Baris dengan nilai di kanan; klik untuk mengganti */
    private void pilihan(String label, Supplier<String> nilai, Runnable ubah) {
        addRenderableWidget(new Tombol(isiX, barisY(), isiLebar, 20, () -> label + ": " + nilai.get(),
            (g, x, y, w, h, sorot) -> {
                Kaca.bulat(g, x, y, w, h, 7, sorot ? Tema.SOROT : Tema.KARTU);
                g.drawString(font, label, x + 7, y + 6, Tema.TEKS, false);
                String isi = nilai.get() + " >";
                g.drawString(font, isi, x + w - 7 - font.width(isi), y + 6, Tema.AKSEN, false);
            }, ubah));
    }

    private void slider(String nama, String satuan, int min, int maks, int langkah,
                        IntSupplier ambil, IntConsumer simpan) {
        addRenderableWidget(new SliderKaca(isiX, barisY(), isiLebar, nama, satuan, min, maks, langkah,
            ambil, simpan));
    }

    private static String nama(String[] daftar, int i) {
        return daftar[Math.floorMod(i, daftar.length)];
    }

    private void tengah(GuiGraphics g, String teks, int x, int y, int warna) {
        g.drawString(font, teks, x - font.width(teks) / 2, y, warna, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        // jendela digambar dulu supaya tombol berada di atasnya
        Kaca.bulat(g, x0 - 2, y0 - 2, lebar + 4, tinggi + 4, 14, Tema.TEPI);
        Kaca.bulat(g, x0, y0, lebar, tinggi, 12, Tema.JENDELA);
        Kaca.bulat(g, x0 + 3, y0 + 3, 88, tinggi - 6, 10, Tema.SAMPING);
        g.blit(RenderPipelines.GUI_TEXTURED, IKON, x0 + 8, y0 + 8, 0F, 0F, 36, 36, 72, 72, 72, 72);
        g.drawString(font, "MineAi", x0 + 49, y0 + 22, Tema.TEKS, false);
        g.drawString(font, "General", isiX, y0 + 12, Tema.TEKS, false);
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        JarvisMod.config.save(FabricLoader.getInstance().getConfigDir().resolve("jarvis.json"));
        minecraft.setScreen(induk);
    }
}
