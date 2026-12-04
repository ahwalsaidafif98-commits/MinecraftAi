package id.jarvis;

import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import java.util.Arrays;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import java.nio.file.Path;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.audiochannel.LocationalAudioChannel;
import de.maxhenkel.voicechat.api.audiochannel.AudioPlayer;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** Hanya dimuat kalau Simple Voice Chat terpasang. */
public class Voice implements VoicechatPlugin {
    private static final int RATE = 48000;
    private static final int MAX_SAMPLES = RATE * 12;

    private static final class Rekaman {
        OpusDecoder decoder;
        final short[] pcm = new short[MAX_SAMPLES];
        int length;
        long last;
    }

    private final Map<UUID, Rekaman> recordings = new ConcurrentHashMap<>();
    private VoicechatApi api;

    private static volatile VoicechatServerApi serverApi;
    private static final Map<BlockPos, AudioPlayer> JUKEBOX = new ConcurrentHashMap<>();

    /** Putar lagu dari posisi jukebox; klik lagi untuk berhenti. Dipanggil di thread server. */
    static void putar(ServerPlayer player, ServerLevel level, BlockPos pos, Path folder, String lagu) {
        BlockPos kunci = pos.immutable();
        AudioPlayer lama = JUKEBOX.remove(kunci);
        if (lama != null && lama.isPlaying()) {
            lama.stopPlaying();
            Actions.say(player, "Lagu dihentikan.");
            return;
        }
        VoicechatServerApi api = serverApi;
        if (api == null || !Musik.daftar().contains(lagu)) {
            Actions.say(player, api == null ? "Voice chat belum siap." : "File lagunya tidak ditemukan.");
            return;
        }
        try {
            // dibaca di thread server: file besar bisa membuat tersendat sesaat
            short[] pcm = Audio.baca(folder.resolve(lagu + ".wav").toFile());
            LocationalAudioChannel channel = api.createLocationalAudioChannel(UUID.randomUUID(),
                api.fromServerLevel(level), api.createPosition(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5));
            if (channel == null) {
                Actions.say(player, "Tidak bisa membuat saluran suara.");
                return;
            }
            channel.setDistance(48F);
            AudioPlayer audio = api.createAudioPlayer(channel, api.createEncoder(), pcm);
            audio.startPlaying();
            JUKEBOX.put(kunci, audio);
            Actions.say(player, "Memutar " + lagu + ".");
        } catch (Exception e) {
            System.err.println("[Jarvis] lagu: " + e);
            Actions.say(player, "Lagu gagal diputar. Pastikan formatnya WAV biasa (PCM).");
        }
    }

    @Override
    public String getPluginId() {
        return "jarvis";
    }

    @Override
    public void initialize(VoicechatApi api) {
        this.api = api;
        Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "jarvis-voice");
            t.setDaemon(true);
            return t;
        }).scheduleAtFixedRate(this::flushSilent, 200, 200, TimeUnit.MILLISECONDS);
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(MicrophonePacketEvent.class, this::onMicrophone);
        registration.registerEvent(VoicechatServerStartedEvent.class, e -> serverApi = e.getVoicechat());
    }

    private void onMicrophone(MicrophonePacketEvent event) {
        VoicechatConnection connection = event.getSenderConnection();
        if (connection == null) return;
        UUID id = connection.getPlayer().getUuid();
        if (!JarvisMod.VOICE_ON.contains(id)) return;
        byte[] opus = event.getPacket().getOpusEncodedData();
        if (opus.length == 0) return;
        JarvisMod.PAKET_SUARA.merge(id, 1, Integer::sum);

        Rekaman r = recordings.computeIfAbsent(id, k -> new Rekaman());
        synchronized (r) {
            if (r.decoder == null) r.decoder = api.createDecoder();
            if (r.decoder == null) return;
            short[] frame = r.decoder.decode(opus);
            int n = Math.min(frame.length, MAX_SAMPLES - r.length);
            System.arraycopy(frame, 0, r.pcm, r.length, n);
            r.length += n;
            r.last = System.currentTimeMillis();
        }
    }

    /** Diam 0,8 detik dianggap akhir kalimat */
    private void flushSilent() {
        try {
            long now = System.currentTimeMillis();
            recordings.forEach((id, r) -> {
                short[] audio = null;
                synchronized (r) {
                    if (r.length > 0 && now - r.last > 800) {
                        if (r.length > RATE / 2) audio = Arrays.copyOf(r.pcm, r.length);
                        r.length = 0;
                        if (r.decoder != null) r.decoder.resetState();
                    } else if (r.length == 0 && now - r.last > 60000) {
                        if (r.decoder != null) r.decoder.close();
                        r.decoder = null;
                        recordings.remove(id, r);
                    }
                }
                if (audio != null) JarvisMod.onSpeech(id, Wav.encode(audio, audio.length, RATE));
            });
        } catch (RuntimeException e) {
            System.err.println("[Jarvis] voice: " + e);
        }
    }
}
