package id.izumi.mod.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Penuntun di sisi client: garis partikel ke target + arahan suara kanan/kiri/lurus/putar balik. */
final class Guide {
    private static boolean active;
    private static int tx;
    private static int tz;
    private static String label = "";
    private static int lastCategory = -1;
    private static int sinceAnnounce = 1000;

    private static List<BlockPos> marks = new ArrayList<>();
    private static int markTicks = 0;

    private Guide() {}

    static void set(boolean on, int x, int z, String name) {
        active = on;
        tx = x;
        tz = z;
        label = name;
        lastCategory = -1;
        sinceAnnounce = 1000;
    }

    static void mark(List<BlockPos> positions) {
        marks = new ArrayList<>(positions);
        markTicks = 400;
    }

    static void tick(Minecraft mc) {
        Player p = mc.player;
        if (p == null || mc.level == null) {
            return;
        }
        if (markTicks > 0) {
            markTicks--;
            if (markTicks % 8 == 0) {
                for (BlockPos b : marks) {
                    mc.level.addParticle(ParticleTypes.HAPPY_VILLAGER, b.getX() + 0.5, b.getY() + 1.2, b.getZ() + 0.5, 0, 0, 0);
                }
            }
        }
        if (!active) {
            return;
        }
        double dx = tx + 0.5 - p.getX();
        double dz = tz + 0.5 - p.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist < 8.0) {
            active = false;
            Speech.say("Kita sampai! " + label + " ada di sekitar sini. Unya~", 0, new String[] {"sampai"}, false);
            return;
        }
        // garis partikel bergelombang di depan pemain, mengarah ke target
        if (p.tickCount % 3 == 0) {
            double nx = dx / dist;
            double nz = dz / dist;
            for (int i = 0; i < 9; i++) {
                double d = 2.0 + i * 1.6;
                double wob = Math.sin(p.tickCount * 0.3 - i * 0.7) * 0.15;
                mc.level.addParticle(ParticleTypes.END_ROD, p.getX() + nx * d, p.getY() + 0.9 + wob, p.getZ() + nz * d, 0, 0, 0);
            }
        }
        sinceAnnounce++;
        if (p.tickCount % 10 != 0) {
            return;
        }
        float rel = Mth.wrapDegrees((float) (Mth.atan2(dz, dx) * 57.29577951308232 - 90.0) - p.getYRot());
        int cat;
        if (Math.abs(rel) < 25.0F) {
            cat = 0;
        } else if (Math.abs(rel) > 135.0F) {
            cat = 3;
        } else {
            cat = rel > 0 ? 1 : 2; // yaw bertambah searah jarum jam -> positif = kanan
        }
        boolean changed = cat != lastCategory && sinceAnnounce >= 50;
        if (changed || sinceAnnounce >= 300) {
            lastCategory = cat;
            sinceAnnounce = 0;
            String away = " (" + Math.round(dist) + " blok lagi)";
            switch (cat) {
                case 0 -> Speech.say("Lurus terus ya~" + away, 0, new String[] {"lurus"}, false);
                case 1 -> Speech.say("Belok kanan~" + away, 0, new String[] {"kanan"}, false);
                case 2 -> Speech.say("Belok kiri~" + away, 0, new String[] {"kiri"}, false);
                default -> Speech.say("Putar balik! Kamu salah arah!" + away, 0, new String[] {"putar"}, false);
            }
        }
    }
}
