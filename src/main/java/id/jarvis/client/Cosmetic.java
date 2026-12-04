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
    private static final int[] WARNA = {0xFF35D6FF, 0xFFFFC933, 0xFFB46BFF, 0xFFFF4D5E, 0xFF52E58A, 0xFFF2F6FF};
    private static final int GELAP = 0xFF1B2135;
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
            // mengepak pelan
            float kepak = 28F + 18F * (float) Math.sin(state.ageInTicks * 0.12F);
            for (int sisi : new int[] {-1, 1}) {
                pose.pushPose();
                m.body.translateAndRotate(pose);
                pose.translate(sisi / 16F, 2F / 16F, 2.8F / 16F);
                pose.mulPose(Axis.YP.rotationDegrees(-sisi * kepak));
                // tulang atas naik ke ujung, bulu-bulu menjuntai di bawahnya
                for (int i = 0; i < 7; i++) {
                    float dekat = i * 2.4F;
                    float jauh = dekat + 2.2F;
                    float atas = -i * 1.1F;
                    float panjang = 6F + (i < 4 ? i * 1.8F : (7 - i) * 2F);
                    sayap(pose, nodes, TERANG, w, sisi * dekat, atas, sisi * jauh, atas + 1.4F);
                    sayap(pose, nodes, light, GELAP, sisi * dekat, atas + 1.4F, sisi * jauh, atas + panjang);
                    sayap(pose, nodes, TERANG, w, sisi * (dekat + 0.6F), atas + panjang,
                        sisi * (jauh - 0.6F), atas + panjang + 1.2F);
                }
                pose.popPose();
            }
        }

        // koordinat dalam piksel model: y ke bawah positif, depan = z negatif
        if (c.cosKepala) { // mahkota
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

    private static void kotak(PoseStack pose, SubmitNodeCollector nodes, ModelPart bagian, int light, int warna,
                              float x1, float y1, float z1, float x2, float y2, float z2) {
        pose.pushPose();
        bagian.translateAndRotate(pose);
        balok(pose, nodes, light, warna, x1, y1, z1, x2, y2, z2);
        pose.popPose();
    }

    private static void sayap(PoseStack pose, SubmitNodeCollector nodes, int light, int warna,
                              float x1, float y1, float x2, float y2) {
        balok(pose, nodes, light, warna, Math.min(x1, x2), y1, -0.3F, Math.max(x1, x2), y2, 0.3F);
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
