package id.jarvis.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import id.jarvis.Config;
import id.jarvis.JarvisMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Cosmetic dari balok-balok kecil pada model pemain. Hanya terlihat di layar sendiri. */
final class Cosmetic extends RenderLayer<AvatarRenderState, PlayerModel> {
    static final String[] WARNA_NAMA = {"Biru neon", "Emas", "Ungu", "Merah", "Hijau", "Putih"};
    static final int[] WARNA = {0xFF35D6FF, 0xFFFFC933, 0xFFB46BFF, 0xFFFF4D5E, 0xFF52E58A, 0xFFF2F6FF};
    private static final int GELAP = 0xFF1B2135;
    static final String[] TOPI_NAMA = {"Tidak ada", "Natal", "Rubah", "Axolotl"};
    static final String[] IMUT_NAMA = {"Pink", "Kuning", "Biru", "Putih"};
    static final int[] IMUT = {0xFFFF8FC4, 0xFFFFD84D, 0xFF6FB7FF, 0xFFF4F4F8};
    private static final int BULU = 0xFFFFFFFF;
    private static final int TERANG = 0xF000F0;
    private static final Identifier PUTIH = Identifier.fromNamespaceAndPath("jarvis", "putih.png");

    Cosmetic(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector nodes, int light, AvatarRenderState state,
                       float yRot, float xRot) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || state.id != mc.player.getId() || state.isInvisible) return;
        Config c = JarvisMod.config;
        int w = WARNA[Math.floorMod(c.warnaCosmetic, WARNA.length)];
        PlayerModel m = getParentModel();

        if (c.cosSayap) {
            // mengepak pelan, ujungnya menyusul sedikit terlambat
            float kepak = 26F + 16F * (float) Math.sin(state.ageInTicks * 0.12F);
            float lengkung = 9F + 5F * (float) Math.sin(state.ageInTicks * 0.12F - 0.9F);
            for (int sisi : new int[] {-1, 1}) {
                pose.pushPose();
                m.body.translateAndRotate(pose);
                pose.translate(sisi / 16F, 2F / 16F, 3.2F / 16F);
                pose.mulPose(Axis.YP.rotationDegrees(-sisi * kepak));
                sayap(pose, nodes, light, w, sisi, lengkung);
                pose.popPose();
            }
        }

        // koordinat dalam piksel model: y ke bawah positif, depan = z negatif
        int imut = IMUT[Math.floorMod(c.warnaImut, IMUT.length)];
        int topi = Math.floorMod(c.topi, TOPI_NAMA.length);
        if (topi != 0) topi(pose, nodes, m.head, light, topi, imut);
        if (c.cosBoneka) boneka(pose, nodes, m.body, light, imut);

        if (c.cosKepala && topi == 0) { // mahkota
            kotak(pose, nodes, m.head, light, w, -4.6F, -10F, -4.6F, 4.6F, -8.6F, -3.8F);
            kotak(pose, nodes, m.head, light, w, -4.6F, -10F, 3.8F, 4.6F, -8.6F, 4.6F);
            kotak(pose, nodes, m.head, light, w, -4.6F, -10F, -3.8F, -3.8F, -8.6F, 3.8F);
            kotak(pose, nodes, m.head, light, w, 3.8F, -10F, -3.8F, 4.6F, -8.6F, 3.8F);
            for (float x : new float[] {-4.6F, -0.6F, 3.4F}) {
                kotak(pose, nodes, m.head, TERANG, w, x, -12F, -4.6F, x + 1.2F, -10F, -3.8F);
            }
        }
        if (c.cosMuka) { // visor
            kotak(pose, nodes, m.head, light, GELAP, -4.7F, -5.2F, -4.9F, 4.7F, -2.8F, -4.5F);
            kotak(pose, nodes, m.head, TERANG, w, -3.8F, -4.5F, -5.1F, 3.8F, -3.5F, -4.9F);
        }
        if (c.cosBadan) { // inti energi di dada dan sirip di punggung
            kotak(pose, nodes, m.body, light, GELAP, -2.2F, 2F, -2.7F, 2.2F, 6.4F, -2.2F);
            kotak(pose, nodes, m.body, TERANG, w, -1.1F, 3.1F, -2.9F, 1.1F, 5.3F, -2.7F);
            kotak(pose, nodes, m.body, TERANG, w, -6.5F, 1F, 2.6F, -2F, 2.2F, 3.2F);
            kotak(pose, nodes, m.body, TERANG, w, 2F, 1F, 2.6F, 6.5F, 2.2F, 3.2F);
            kotak(pose, nodes, m.body, TERANG, w, -5.5F, 3.2F, 2.6F, -2F, 4.2F, 3.2F);
            kotak(pose, nodes, m.body, TERANG, w, 2F, 3.2F, 2.6F, 5.5F, 4.2F, 3.2F);
        }
        if (c.cosTangan) { // gelang
            kotak(pose, nodes, m.rightArm, TERANG, w, -3.5F, 6F, -2.5F, 1.5F, 7.4F, 2.5F);
            kotak(pose, nodes, m.leftArm, TERANG, w, -1.5F, 6F, -2.5F, 3.5F, 7.4F, 2.5F);
        }
        for (ModelPart kaki : new ModelPart[] {m.rightLeg, m.leftLeg}) {
            if (c.cosKaki) { // pelindung lutut
                kotak(pose, nodes, kaki, light, GELAP, -2.3F, 4.5F, -2.9F, 2.3F, 7.5F, -2.2F);
                kotak(pose, nodes, kaki, TERANG, w, -1F, 5.4F, -3.1F, 1F, 6.6F, -2.9F);
            }
            if (c.cosSepatu) {
                kotak(pose, nodes, kaki, light, GELAP, -2.5F, 9.5F, -2.8F, 2.5F, 12.4F, 2.5F);
                kotak(pose, nodes, kaki, TERANG, w, -2.6F, 11.5F, -2.9F, 2.6F, 12.1F, 2.6F);
            }
        }
    }

    /** Warna yang sama, lebih gelap */
    private static int teduh(int warna) {
        int r = ((warna >> 16) & 0xFF) * 3 / 4;
        int g = ((warna >> 8) & 0xFF) * 3 / 4;
        int b = (warna & 0xFF) * 3 / 4;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static void topi(PoseStack pose, SubmitNodeCollector n, ModelPart k, int light, int jenis, int w) {
        if (jenis == 1) { // Natal: kerucut bertingkat, ujungnya jatuh ke samping
            kotak(pose, n, k, light, w == BULU ? 0xFFD8DCE8 : BULU, -4.8F, -9.8F, -4.8F, 4.8F, -7.8F, 4.8F);
            kotak(pose, n, k, light, w, -3.8F, -11.8F, -3.8F, 3.8F, -9.8F, 3.8F);
            kotak(pose, n, k, light, w, -2.4F, -13.8F, -2.8F, 3.2F, -11.8F, 2.8F);
            kotak(pose, n, k, light, w, 0F, -15.2F, -1.8F, 4.8F, -13.8F, 1.8F);
            kotak(pose, n, k, light, w, 3.4F, -14.4F, -1F, 6.2F, -12F, 1F);
            kotak(pose, n, k, light, BULU, 4.6F, -12.4F, -1.6F, 7.6F, -9.6F, 1.6F);
            return;
        }
        kotak(pose, n, k, light, w, -4.8F, -9.6F, -4.8F, 4.8F, -7.8F, 4.8F); // dasar topi
        // mata di depan topi
        kotak(pose, n, k, light, GELAP, -2.6F, -9.2F, -5F, -1.4F, -8.2F, -4.8F);
        kotak(pose, n, k, light, GELAP, 1.4F, -9.2F, -5F, 2.6F, -8.2F, -4.8F);
        if (jenis == 2) { // rubah: telinga runcing dan moncong putih
            for (int s : new int[] {-1, 1}) {
                balokSisi(pose, n, k, light, w, s, 1.6F, 4.8F, -11.6F, -9.6F, -2F, 0F);
                balokSisi(pose, n, k, light, w, s, 2.4F, 4.8F, -13.2F, -11.6F, -2F, 0F);
                balokSisi(pose, n, k, light, GELAP, s, 3.4F, 4.8F, -14.4F, -13.2F, -2F, 0F);
                balokSisi(pose, n, k, light, BULU, s, 2.6F, 3.8F, -11.4F, -10F, -2.2F, -2F);
            }
            kotak(pose, n, k, light, BULU, -1.4F, -8.8F, -6.2F, 1.4F, -7.6F, -4.8F);
            kotak(pose, n, k, light, GELAP, -0.5F, -9.1F, -6.4F, 0.5F, -8.5F, -5.6F);
        } else { // axolotl: tiga pasang insang di samping
            for (int s : new int[] {-1, 1}) {
                for (int i = 0; i < 3; i++) {
                    float y = -9F + i * 2.4F;
                    balokSisi(pose, n, k, light, teduh(w), s, 4.8F, 7.4F, y, y + 1F, -0.5F, 0.5F);
                    balokSisi(pose, n, k, light, teduh(w), s, 6.6F, 8.2F, y - 1.2F, y, -0.5F, 0.5F);
                }
            }
            kotak(pose, n, k, light, teduh(w), -1F, -8.4F, -5F, 1F, -8F, -4.8F); // mulut
        }
    }

    /** Boneka beruang kecil duduk di bahu kiri */
    private static void boneka(PoseStack pose, SubmitNodeCollector n, ModelPart b, int light, int w) {
        kotak(pose, n, b, light, w, 4.4F, -3.2F, -1.4F, 7.4F, 0F, 1.4F);          // badan
        kotak(pose, n, b, light, w, 4F, -6.6F, -1.8F, 7.8F, -3.2F, 1.8F);          // kepala
        kotak(pose, n, b, light, teduh(w), 4F, -8F, -0.6F, 5.4F, -6.6F, 0.6F);     // telinga
        kotak(pose, n, b, light, teduh(w), 6.4F, -8F, -0.6F, 7.8F, -6.6F, 0.6F);
        kotak(pose, n, b, light, GELAP, 4.7F, -5.6F, -2F, 5.4F, -4.9F, -1.8F);     // mata
        kotak(pose, n, b, light, GELAP, 6.4F, -5.6F, -2F, 7.1F, -4.9F, -1.8F);
        kotak(pose, n, b, light, BULU, 5.2F, -4.7F, -2.2F, 6.6F, -3.6F, -1.8F);    // moncong
        kotak(pose, n, b, light, teduh(w), 4.2F, -1F, -2.8F, 5.6F, 0F, -1.4F);     // kaki
        kotak(pose, n, b, light, teduh(w), 6.2F, -1F, -2.8F, 7.6F, 0F, -1.4F);
    }

    /** Balok yang dicerminkan kiri/kanan (sisi = -1 atau 1) */
    private static void balokSisi(PoseStack pose, SubmitNodeCollector n, ModelPart bagian, int light, int warna,
                                  int sisi, float x1, float x2, float y1, float y2, float z1, float z2) {
        kotak(pose, n, bagian, light, warna, Math.min(sisi * x1, sisi * x2), y1, z1,
            Math.max(sisi * x1, sisi * x2), y2, z2);
    }

    private static void kotak(PoseStack pose, SubmitNodeCollector nodes, ModelPart bagian, int light, int warna,
                              float x1, float y1, float z1, float x2, float y2, float z2) {
        pose.pushPose();
        bagian.translateAndRotate(pose);
        balok(pose, nodes, light, warna, x1, y1, z1, x2, y2, z2);
        pose.popPose();
    }

    /**
     * Satu sayap: empat ruas yang makin menekuk ke belakang. Tiap bagian punya tebal,
     * jadi dari samping atau atas tidak tinggal garis.
     */
    private static void sayap(PoseStack pose, SubmitNodeCollector n, int light, int warna, int sisi,
                              float lengkung) {
        float[][] bulu = {{6F, 7.5F}, {9F, 10.5F}, {12F, 12.5F}, {11F, 8F}}; // panjang bulu tiap ruas
        for (int i = 0; i < bulu.length; i++) {
            if (i > 0) pose.mulPose(Axis.YP.rotationDegrees(-sisi * lengkung));
            // tulang atas dan garis menyala di puncaknya
            potong(pose, n, light, GELAP, sisi, -0.2F, 4.2F, -1F, 1.2F, 1.1F);
            potong(pose, n, TERANG, warna, sisi, 0F, 4F, -1.5F, -0.9F, 0.7F);
            // lapisan bulu pendek, menonjol di depan dan belakang
            potong(pose, n, light, teduh(warna), sisi, 0.1F, 3.9F, 1.1F, 3.6F, 0.95F);
            for (int j = 0; j < 2; j++) {
                float x = j * 2F;
                float panjang = bulu[i][j];
                float tebal = j == 0 ? 0.65F : 0.5F; // beda tebal supaya permukaan tidak berkedip
                potong(pose, n, light, GELAP, sisi, x + 0.05F, x + 1.95F, 1.1F, panjang * 0.65F, tebal);
                potong(pose, n, light, warna, sisi, x + 0.3F, x + 1.7F, panjang * 0.65F, panjang, tebal * 0.85F);
                potong(pose, n, TERANG, warna, sisi, x + 0.6F, x + 1.4F, panjang, panjang + 1.4F, tebal * 0.6F);
            }
            // pindah ke sendi berikutnya, sedikit naik
            pose.translate(sisi * 4F / 16F, -1.4F / 16F, 0F);
        }
    }

    /** Balok sayap dalam piksel; x dicerminkan menurut sisi, z setebal +-tebal */
    private static void potong(PoseStack pose, SubmitNodeCollector n, int light, int warna, int sisi,
                               float x1, float x2, float y1, float y2, float tebal) {
        balok(pose, n, light, warna, Math.min(sisi * x1, sisi * x2), y1, -tebal,
            Math.max(sisi * x1, sisi * x2), y2, tebal);
    }

    private static void balok(PoseStack pose, SubmitNodeCollector nodes, int light, int warna,
                              float x1, float y1, float z1, float x2, float y2, float z2) {
        float a = x1 / 16F, b = y1 / 16F, d = z1 / 16F, e = x2 / 16F, f = y2 / 16F, g = z2 / 16F;
        nodes.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(PUTIH), (p, v) -> {
            sisi(p, v, light, warna, 0, -1, 0, a, b, d, e, b, d, e, b, g, a, b, g);
            sisi(p, v, light, warna, 0, 1, 0, a, f, d, e, f, d, e, f, g, a, f, g);
            sisi(p, v, light, warna, 0, 0, -1, a, b, d, e, b, d, e, f, d, a, f, d);
            sisi(p, v, light, warna, 0, 0, 1, a, b, g, e, b, g, e, f, g, a, f, g);
            sisi(p, v, light, warna, -1, 0, 0, a, b, d, a, f, d, a, f, g, a, b, g);
            sisi(p, v, light, warna, 1, 0, 0, e, b, d, e, f, d, e, f, g, e, b, g);
        });
    }

    private static void sisi(PoseStack.Pose p, VertexConsumer v, int light, int warna, float nx, float ny, float nz,
                             float... t) {
        for (int i = 0; i < 12; i += 3) {
            v.addVertex(p, t[i], t[i + 1], t[i + 2]).setColor(warna).setUv(0F, 0F)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
        }
    }
}
