package id.jarvis;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Penunjuk jalan. Sepenuhnya dari server; hanya terlihat oleh pemain yang meminta. */
public final class Guide {
    private static final class Tujuan {
        final String nama;
        final BlockPos pos;
        final String dimensi;
        final boolean tahuY;
        String arahTerakhir = "";
        long waktuTerakhir;

        Tujuan(String nama, BlockPos pos, String dimensi, boolean tahuY) {
            this.tahuY = tahuY;
            this.nama = nama;
            this.pos = pos;
            this.dimensi = dimensi;
        }
    }

    /** Jeda minimal antar pesan arah, dan pengingat kalau arahnya tidak berubah */
    private static final long JEDA = 8000;
    private static final long PENGINGAT = 30000;

    private static final Map<UUID, Tujuan> AKTIF = new ConcurrentHashMap<>();
    private static final int SAMPAI = 8;
    private static int tick;

    private Guide() {
    }

    public static void start(ServerPlayer player, String nama, BlockPos pos, boolean tahuY) {
        String dimensi = player.level().dimension().identifier().toString();
        AKTIF.put(player.getUUID(), new Tujuan(nama, pos, dimensi, tahuY));
    }

    public static boolean stop(UUID id) {
        return AKTIF.remove(id) != null;
    }

    public static void reset() {
        AKTIF.clear();
    }

    public static void tick(MinecraftServer server) {
        if (++tick % 5 != 0) return; // 4 kali per detik
        AKTIF.forEach((id, tujuan) -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) return;
            ServerLevel level = player.level();
            if (!level.dimension().identifier().toString().equals(tujuan.dimensi)) return;

            double dx = tujuan.pos.getX() + 0.5 - player.getX();
            double dz = tujuan.pos.getZ() + 0.5 - player.getZ();
            double jarak = Math.sqrt(dx * dx + dz * dz);
            if (jarak <= SAMPAI) {
                int beda = tujuan.tahuY ? tujuan.pos.getY() - player.getBlockY() : 0;
                if (Math.abs(beda) <= SAMPAI) {
                    AKTIF.remove(id);
                    Actions.say(player, "Kita sudah sampai di " + tujuan.nama + ".");
                    return;
                }
                // posisi mendatar sudah pas, tinggal naik atau turun
                String teks = (beda < 0 ? "Turun " : "Naik ") + Math.abs(beda) + " blok (ke Y=" + tujuan.pos.getY() + ")";
                player.displayClientMessage(Component.literal(teks), true);
                if (System.currentTimeMillis() - tujuan.waktuTerakhir >= PENGINGAT) {
                    Actions.say(player, "Kamu sudah di titik X/Z-nya. " + teks + ". Jangan gali lurus ke bawah.");
                    tujuan.waktuTerakhir = System.currentTimeMillis();
                }
                return;
            }

            player.displayClientMessage(Component.literal(Arah.panah(dx, dz, player.getYRot()) + " "
                + tujuan.nama + " - " + (int) jarak + " blok"), true);

            // arahan di chat: saat arah berubah, atau sebagai pengingat
            String arah = Arah.ringkas(dx, dz, player.getYRot());
            long lewat = System.currentTimeMillis() - tujuan.waktuTerakhir;
            if (lewat >= PENGINGAT || (lewat >= JEDA && !arah.equals(tujuan.arahTerakhir))) {
                Actions.say(player, "Dari arah kamu sekarang: " + arah + " (" + (int) jarak + " blok lagi).");
                tujuan.arahTerakhir = arah;
                tujuan.waktuTerakhir = System.currentTimeMillis();
            }

            // jejak partikel 2 sampai 12 blok di depan, setinggi pinggang
            for (int i = 2; i <= 12 && i < jarak; i++) {
                level.sendParticles(player, ParticleTypes.END_ROD, true, true,
                    player.getX() + dx / jarak * i, player.getY() + 0.8, player.getZ() + dz / jarak * i,
                    1, 0.0, 0.0, 0.0, 0.0);
            }
        });
    }
}
