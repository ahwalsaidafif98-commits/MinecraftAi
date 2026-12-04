package id.jarvis.client;

import id.jarvis.Config;
import id.jarvis.JarvisMod;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Menu MineAi: ikon di kiri atas, pilihan menu di bawahnya, isi di kanan. */
final class PengaturanScreen extends Screen {
    private static final String[][] MENU = {{"Karakter AI", "& Suara"}, {"HUD"}, {"Particle"}, {"Cosmetic"}};
    private static final Identifier IKON = Identifier.fromNamespaceAndPath("jarvis", "icon_menu.png");

    private final Screen induk;
    private int tab;
    private int halaman; // halaman di dalam Cosmetic: 0 pakaian, 1 topi
    private int putar;   // putaran pratinjau, dalam derajat
    private int baris;
    private int x0, y0, lebar, tinggi, isiX, isiLebar;

    PengaturanScreen(Screen induk) {
        super(Component.literal("MineAi"));
        this.induk = induk;
    }

    @Override
    protected void init() {
        Config c = JarvisMod.config;
        lebar = Math.min(width - 8, 420);
        tinggi = Math.min(height - 8, 232);
        x0 = (width - lebar) / 2;
        y0 = (height - tinggi) / 2;
        isiX = x0 + 100;
        isiLebar = lebar - 108;
        baris = 0;

        for (int i = 0; i < MENU.length; i++) {
            menu(i, y0 + 52 + i * 29);
        }
        tombolAksen(x0 + 6, y0 + tinggi - 28, 80, 20, "Selesai", this::onClose);

        switch (tab) {
            case 0 -> {
                pilihan("Karakter", c::tampil, () -> {
                    Suara.berhenti();
                    c.pilihKarakter(c.jarvis() ? "yuki" : "jarvis");
                });
                saklar("Balasan suara", () -> c.balasSuara, () -> c.balasSuara = !c.balasSuara);
                saklar("Bacakan arahan jalan", () -> c.bacaArahan, () -> c.bacaArahan = !c.bacaArahan);
                slider("Volume suara", "%", 10, 100, 10, () -> Math.round(c.volumeSuara * 100),
                    v -> c.volumeSuara = v / 100F);
                tombolAksen(isiX, barisY(), isiLebar, 20, "Tes suara",
                    () -> Suara.bicara("Halo, aku " + c.tampil() + ". Ini suaraku.", c.jarvis()));
                // isinya sengaja tidak ditampilkan lagi supaya key tidak terlihat saat rekam layar
                EditBox kunci = new EditBox(font, isiX, barisY(), isiLebar, 20,
                    Component.literal("API key Gemini"));
                kunci.setMaxLength(200);
                kunci.setHint(Component.literal(c.keySuara().isEmpty()
                    ? "Tempel API key Gemini" : "Key tersimpan"));
                kunci.setResponder(v -> {
                    if (!v.isBlank()) c.geminiKey = v.trim();
                });
                addRenderableWidget(kunci);
            }
            case 1 -> {
                saklar("HUD koordinat", () -> c.hudKoordinat, () -> c.hudKoordinat = !c.hudKoordinat);
                saklar("HUD nama biome", () -> c.hudBiome, () -> c.hudBiome = !c.hudBiome);
                saklar("Dynamic island", () -> c.dynamicIsland, () -> c.dynamicIsland = !c.dynamicIsland);
                pilihan("Warna kaca HUD", () -> nama(Kaca.NAMA, c.warnaKaca),
                    () -> c.warnaKaca = (c.warnaKaca + 1) % Kaca.NAMA.length);
            }
            case 2 -> {
                saklar("Particle saat kena", () -> c.particleHit, () -> c.particleHit = !c.particleHit);
                pilihan("Jenis", () -> nama(Efek.NAMA, c.jenisParticle),
                    () -> c.jenisParticle = (c.jenisParticle + 1) % Efek.NAMA.length);
                slider("Jumlah", "", 5, 40, 5, () -> c.jumlahParticle, v -> c.jumlahParticle = v);
            }
            default -> cosmetic(c);
        }
    }

    // ---------- Cosmetic ----------

    private int lebarPratinjau() {
        return Math.max(72, Math.min(130, isiLebar * 36 / 100));
    }

    private int lebarKisi() {
        return isiLebar - lebarPratinjau() - 6;
    }

    private void cosmetic(Config c) {
        int kolom = (lebarKisi() - 3) / 2;
        subTab(0, "Pakaian", isiX, kolom);
        subTab(1, "Topi", isiX + kolom + 3, kolom);

        if (halaman == 0) {
            kartu(0, Items.GOLDEN_HELMET, "Kepala", () -> c.cosKepala, () -> c.cosKepala = !c.cosKepala);
            kartu(1, Items.SPYGLASS, "Muka", () -> c.cosMuka, () -> c.cosMuka = !c.cosMuka);
            kartu(2, Items.DIAMOND_CHESTPLATE, "Badan", () -> c.cosBadan, () -> c.cosBadan = !c.cosBadan);
            kartu(3, Items.SHIELD, "Tangan", () -> c.cosTangan, () -> c.cosTangan = !c.cosTangan);
            kartu(4, Items.IRON_LEGGINGS, "Kaki", () -> c.cosKaki, () -> c.cosKaki = !c.cosKaki);
            kartu(5, Items.LEATHER_BOOTS, "Sepatu", () -> c.cosSepatu, () -> c.cosSepatu = !c.cosSepatu);
            kartu(6, Items.ELYTRA, "Sayap", () -> c.cosSayap, () -> c.cosSayap = !c.cosSayap);
            // menyala berarti armor terlihat
            kartu(7, Items.ARMOR_STAND, "Armor", () -> !c.sembunyikanArmor,
                () -> c.sembunyikanArmor = !c.sembunyikanArmor);
            for (int i = 0; i < Cosmetic.WARNA.length; i++) {
                int n = i;
                warna(i, Cosmetic.WARNA[i], Cosmetic.WARNA_NAMA[i],
                    () -> c.warnaCosmetic == n, () -> c.warnaCosmetic = n);
            }
        } else {
            Item[] ikon = {Items.BARRIER, Items.SNOWBALL, Items.SWEET_BERRIES, Items.AXOLOTL_BUCKET};
            String[] label = {"Polos", "Natal", "Rubah", "Axolotl"};
            for (int i = 0; i < label.length; i++) {
                int n = i;
                kartu(i, ikon[i], label[i], () -> c.topi == n, () -> c.topi = n);
            }
            addRenderableWidget(baris(isiX, y0 + 100, lebarKisi(), "Boneka bahu",
                () -> c.cosBoneka, () -> c.cosBoneka = !c.cosBoneka));
            for (int i = 0; i < Cosmetic.IMUT.length; i++) {
                int n = i;
                warna(i, Cosmetic.IMUT[i], Cosmetic.IMUT_NAMA[i],
                    () -> c.warnaImut == n, () -> c.warnaImut = n);
            }
        }

        tombolAksen(isiX + lebarKisi() + 6, y0 + tinggi - 28, lebarPratinjau(), 20, "Putar",
            () -> putar = (putar + 45) % 360);
    }

    private void subTab(int nomor, String label, int x, int w) {
        addRenderableWidget(new Tombol(x, y0 + 28, w, 18, () -> label, (g, bx, by, bw, bh, sorot) -> {
            boolean aktif = halaman == nomor;
            Kaca.bulat(g, bx, by, bw, bh, 6, aktif ? Tema.AKSEN : sorot ? Tema.SOROT : Tema.SAMPING);
            tengah(g, label, bx + bw / 2, by + 5, aktif ? Tema.PUTIH : Tema.TEKS);
        }, () -> {
            halaman = nomor;
            rebuildWidgets();
        }));
    }

    /** Kartu berikon, dua kolom; biru kalau sedang dipakai */
    private void kartu(int nomor, Item item, String label, BooleanSupplier aktif, Runnable aksi) {
        int w = (lebarKisi() - 3) / 2;
        ItemStack ikon = new ItemStack(item);
        addRenderableWidget(new Tombol(isiX + nomor % 2 * (w + 3), y0 + 50 + nomor / 2 * 24, w, 22,
            () -> label + (aktif.getAsBoolean() ? " dipakai" : ""), (g, x, y, bw, bh, sorot) -> {
                boolean on = aktif.getAsBoolean();
                Kaca.bulat(g, x, y, bw, bh, 6, on ? Tema.AKSEN : sorot ? Tema.TEPI : Tema.SAMPING);
                Kaca.bulat(g, x + 1, y + 1, bw - 2, bh - 2, 5, on ? Tema.AKSEN : sorot ? Tema.SOROT : Tema.KARTU);
                g.renderItem(ikon, x + 2, y + 3);
                g.drawString(font, label, x + 20, y + 7, on ? Tema.PUTIH : Tema.TEKS, false);
            }, aksi));
    }

    /** Kotak pilihan warna */
    private void warna(int nomor, int warna, String label, BooleanSupplier aktif, Runnable aksi) {
        addRenderableWidget(new Tombol(isiX + nomor * 20, y0 + 160, 16, 16, () -> "Warna " + label,
            (g, x, y, w, h, sorot) -> {
                if (aktif.getAsBoolean() || sorot) {
                    Kaca.bulat(g, x - 2, y - 2, w + 4, h + 4, 6, aktif.getAsBoolean() ? Tema.TEKS : Tema.TEPI);
                }
                Kaca.bulat(g, x - 1, y - 1, w + 2, h + 2, 5, Tema.PUTIH);
                Kaca.bulat(g, x, y, w, h, 4, warna);
            }, aksi));
    }

    /** Model pemain sendiri lengkap dengan cosmetic yang dipilih */
    private void pratinjau(GuiGraphics g) {
        int x = isiX + lebarKisi() + 6;
        int y = y0 + 28;
        int w = lebarPratinjau();
        int h = tinggi - 60;
        Kaca.bulat(g, x, y, w, h, 8, Tema.TEPI);
        Kaca.bulat(g, x + 1, y + 1, w - 2, h - 2, 7, 0xFF9FD6FB);
        LivingEntity pemain = minecraft.player;
        if (pemain == null) {
            tengah(g, "Masuk dunia", x + w / 2, y + h / 2 - 10, Tema.TEKS);
            tengah(g, "dulu", x + w / 2, y + h / 2 + 2, Tema.TEKS);
            return;
        }
        EntityRenderer<? super LivingEntity, ?> perender = minecraft.getEntityRenderDispatcher().getRenderer(pemain);
        EntityRenderState data = perender.createRenderState(pemain, 1.0F);
        data.lightCoords = 0xF000F0;
        data.shadowPieces.clear();
        data.outlineColor = 0;
        if (data instanceof LivingEntityRenderState badan) {
            badan.bodyRot = 180F + putar;
            badan.yRot = 0F;
            badan.xRot = 0F;
        }
        float skala = Math.min(h / 2.9F, w / 1.7F);
        g.submitEntityRenderState(data, skala, new Vector3f(0F, data.boundingBoxHeight / 2F + 0.1F, 0F),
            new Quaternionf().rotateZ((float) Math.PI), null, x + 1, y + 1, x + w - 1, y + h - 1);
    }

    // ---------- komponen umum ----------

    private void menu(int nomor, int y) {
        String[] label = MENU[nomor];
        addRenderableWidget(new Tombol(x0 + 6, y, 80, 26, () -> String.join(" ", label),
            (g, x, by, w, h, sorot) -> {
                boolean aktif = tab == nomor;
                if (aktif || sorot) Kaca.bulat(g, x, by, w, h, 7, aktif ? Tema.AKSEN : Tema.SOROT);
                int atas = by + (label.length == 1 ? 9 : 4);
                for (int i = 0; i < label.length; i++) {
                    g.drawString(font, label[i], x + 8, atas + i * 10, aktif ? Tema.PUTIH : Tema.TEKS, false);
                }
            }, () -> {
                tab = nomor;
                rebuildWidgets();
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
        g.drawString(font, String.join(" ", MENU[tab]), isiX, y0 + 12, Tema.TEKS, false);
        super.render(g, mouseX, mouseY, delta);
        if (tab == 0) tengah(g, Suara.status, isiX + isiLebar / 2, y0 + 172, Tema.TEKS_PUDAR);
        if (tab == 3) {
            g.drawString(font, "Warna", isiX, y0 + 148, Tema.TEKS_PUDAR, false);
            pratinjau(g);
        }
    }

    @Override
    public void onClose() {
        JarvisMod.config.save(FabricLoader.getInstance().getConfigDir().resolve("jarvis.json"));
        minecraft.setScreen(induk);
    }
}
