package id.jarvis.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.text2speech.Narrator;
import id.jarvis.Config;
import id.jarvis.JarvisMod;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/** Suara balasan: Gemini TTS kalau ada geminiKey, kalau tidak text-to-speech sistem. */
final class Suara {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private static final ExecutorService PEKERJA = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "yuki-suara");
        t.setDaemon(true);
        return t;
    });
    /** Kalimat yang sering diulang (arahan jalan) tidak diminta dua kali */
    private static final Map<String, byte[]> SIMPAN = new LinkedHashMap<>(32, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, byte[]> e) {
            return size() > 20;
        }
    };
    private static volatile int urutan;
    /** Keterangan suara terakhir, ditampilkan di menu pengaturan */
    static volatile String status = "";
    private static Narrator narrator;

    private Suara() {
    }

    static void berhenti() {
        urutan++;
        if (narrator != null) narrator.clear();
    }

    /** Dipanggil di thread game */
    static void bicara(String teks, boolean jarvis) {
        berhenti();
        int nomor = urutan;
        Config c = JarvisMod.config;
        String key = c.keySuara();
        if (key.isEmpty()) {
            status = "Suara sistem: key Gemini kosong";
            sistem(teks);
            return;
        }
        String suara = jarvis ? c.suaraJarvis : c.suaraNama;
        String gaya = jarvis ? c.gayaJarvis : c.gayaSuara;
        status = "Meminta suara ke Gemini...";
        PEKERJA.execute(() -> {
            if (nomor != urutan) return;
            try {
                String kunci = suara + "|" + teks;
                byte[] wav = SIMPAN.get(kunci);
                if (wav == null) {
                    wav = minta(c, key, teks, suara, gaya);
                    SIMPAN.put(kunci, wav);
                }
                status = "Suara Gemini: " + suara;
                putar(wav, nomor);
            } catch (Exception e) {
                System.err.println("[Yuki] suara: " + e);
                status = sebab(e);
                net.minecraft.client.Minecraft.getInstance().execute(() -> {
                    if (nomor == urutan) sistem(teks);
                });
            }
        });
    }

    /** Alasan singkat kenapa suara Gemini gagal */
    private static String sebab(Exception e) {
        String p = String.valueOf(e.getMessage());
        if (p.startsWith("API 429")) return "Gagal: kuota Gemini habis";
        if (p.startsWith("API 401") || p.startsWith("API 403") || p.contains("API_KEY_INVALID")
            || p.contains("API key not valid")) return "Gagal: key Gemini ditolak";
        if (p.startsWith("API 404")) return "Gagal: model suara tidak ada";
        if (p.startsWith("API ")) return "Gagal: Gemini error " + p.substring(4, Math.min(7, p.length()));
        if (e instanceof java.io.IOException) return "Gagal: tidak bisa terhubung";
        return "Gagal: suara tidak bisa diputar";
    }

    private static byte[] minta(Config c, String key, String teks, String suara, String style) throws Exception {
        JsonObject gaya = new JsonObject();
        gaya.addProperty("style", style);
        JsonObject part = new JsonObject();
        part.addProperty("text", teks);
        part.add("speech_metadata", gaya);
        JsonArray parts = new JsonArray();
        parts.add(part);
        JsonObject isi = new JsonObject();
        isi.addProperty("role", "user");
        isi.add("parts", parts);
        JsonArray contents = new JsonArray();
        contents.add(isi);

        JsonObject voice = new JsonObject();
        voice.addProperty("voice", suara);
        JsonObject speech = new JsonObject();
        speech.add("voiceConfig", voice);
        JsonArray modal = new JsonArray();
        modal.add("AUDIO");
        JsonObject konfig = new JsonObject();
        konfig.add("responseModalities", modal);
        konfig.add("speechConfig", speech);

        JsonObject body = new JsonObject();
        body.add("contents", contents);
        body.add("generationConfig", konfig);

        HttpRequest request = HttpRequest.newBuilder(URI.create(
                "https://generativelanguage.googleapis.com/v1beta/models/" + c.modelTts + ":generateContent"))
            .timeout(Duration.ofSeconds(30))
            .header("x-goog-api-key", key)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
        HttpResponse<String> r = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() != 200) throw new IllegalStateException("API " + r.statusCode() + ": " + r.body());
        String data = JsonParser.parseString(r.body()).getAsJsonObject()
            .getAsJsonArray("candidates").get(0).getAsJsonObject()
            .getAsJsonObject("content").getAsJsonArray("parts").get(0).getAsJsonObject()
            .getAsJsonObject("inlineData").get("data").getAsString();
        return Base64.getDecoder().decode(data);
    }

    private static void putar(byte[] wav, int nomor) throws Exception {
        try (AudioInputStream in = AudioSystem.getAudioInputStream(new ByteArrayInputStream(wav))) {
            AudioFormat f = in.getFormat();
            byte[] pcm = in.readAllBytes();
            // volume diterapkan langsung ke sampel 16-bit little-endian
            float volume = Math.max(0F, Math.min(1F, JarvisMod.config.volumeSuara));
            for (int i = 0; i + 1 < pcm.length; i += 2) {
                int s = (short) ((pcm[i] & 0xFF) | (pcm[i + 1] << 8));
                s = Math.round(s * volume);
                pcm[i] = (byte) s;
                pcm[i + 1] = (byte) (s >> 8);
            }
            long ms = (long) (pcm.length / f.getFrameSize() / f.getFrameRate() * 1000);
            net.minecraft.client.Minecraft.getInstance().execute(() -> Island.sinkron(ms));
            try (SourceDataLine line = AudioSystem.getSourceDataLine(f)) {
                line.open(f);
                line.start();
                for (int i = 0; i < pcm.length && nomor == urutan; i += 4800) {
                    line.write(pcm, i, Math.min(4800, pcm.length - i));
                }
                if (nomor == urutan) line.drain();
            }
        }
    }

    private static void sistem(String teks) {
        try {
            if (narrator == null) narrator = Narrator.getNarrator();
            if (narrator.active()) {
                narrator.say(teks, true, Math.max(0F, Math.min(1F, JarvisMod.config.volumeSuara)));
            } else {
                System.err.println("[Yuki] Text-to-speech sistem tidak tersedia.");
            }
        } catch (Throwable e) {
            System.err.println("[Yuki] suara: " + e);
        }
    }
}
