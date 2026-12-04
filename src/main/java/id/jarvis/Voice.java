package id.jarvis;

import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import java.util.Arrays;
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
