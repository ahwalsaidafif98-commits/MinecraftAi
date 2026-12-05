package id.jarvis;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Isi file config/jarvis.json */
public class Config {
    public String namaAi = "yuki";
    /** "yuki" atau "jarvis"; dipilih di menu Karakter AI & Suara */
    public String karakter = "";
    /** API key Gemini untuk suara; kosong = pakai suara sistem */
    public String geminiKey = "";
    public String modelTts = "gemini-3.8-flash-lite-tts";
    public String suaraNama = "Achernar";
    public String gayaSuara = GAYA_LEMBUT;
    private static final String GAYA_LEMBUT = "soft, sleepy, gentle and sweet anime-style young adult woman; "
        + "slow and quiet, slightly high-pitched, breathy, warm, with a light Japanese accent";
    public String suaraJarvis = "Charon";
    public String gayaJarvis = "calm, polite, composed male assistant";
    public String apiKey = "";
    public String baseUrl = "https://api.groq.com/openai/v1";
    public String modelChat = "openai/gpt-oss-20b";
    public String modelSuara = "whisper-large-v3-turbo";
    public String bahasaSuara = "id";
    public int maksJumlahItem = 64;
    /** Jarvis membacakan jawabannya (text-to-speech sistem) */
    public boolean balasSuara = true;
    public boolean bacaArahan = true;
    public boolean dynamicIsland = true;
    public boolean hudKoordinat = true;
    public boolean hudBiome = true;
    public int warnaKaca = 0;
    public boolean particleHit = true;
    public int jenisParticle = 0;
    public int jumlahParticle = 15;
    /** 0.0 sampai 1.0 */
    public float volumeSuara = 0.6F;
    /** Pemberian item di server khusus (dedicated). Singleplayer selalu boleh. */
    public boolean itemDiServer = false;
    /** Harga khusus per item, contoh: {"minecraft:diamond": 150} */
    public Map<String, Integer> harga = new HashMap<>();

    public static Config load(Path file) {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try {
            if (Files.exists(file)) {
                Config c = gson.fromJson(Files.readString(file), Config.class);
                if (c != null) {
                    // suara bawaan lama diganti yang lembut; pilihan buatan sendiri dibiarkan
                    if ("Leda".equals(c.suaraNama)
                        && "cute, cheerful, bright and playful young woman".equals(c.gayaSuara)) {
                        c.suaraNama = "Achernar";
                        c.gayaSuara = GAYA_LEMBUT;
                        c.save(file);
                    }
                    // config lama belum punya pilihan karakter
                    if (c.karakter == null || c.karakter.isBlank()) {
                        c.pilihKarakter("yuki");
                        c.save(file);
                    }
                    return c;
                }
            } else {
                Files.createDirectories(file.getParent());
                Config baru = new Config();
                baru.karakter = "yuki";
                Files.writeString(file, gson.toJson(baru));
            }
        } catch (Exception e) {
            System.err.println("[Jarvis] Config rusak, pakai bawaan: " + e.getMessage());
        }
        Config bawaan = new Config();
        bawaan.karakter = "yuki";
        return bawaan;
    }

    public void pilihKarakter(String k) {
        karakter = k;
        namaAi = k; // nama karakter sekaligus kata panggil
    }

    public boolean jarvis() {
        return "jarvis".equals(karakter);
    }

    /** Nama untuk ditampilkan */
    public String tampil() {
        return jarvis() ? "Jarvis" : "Yuki";
    }

    public String keySuara() {
        if (geminiKey != null && !geminiKey.isBlank()) return geminiKey.trim();
        String env = System.getenv("GEMINI_API_KEY");
        return env == null ? "" : env.trim();
    }

    public void save(Path file) {
        try {
            Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(this));
        } catch (Exception e) {
            System.err.println("[Jarvis] Config tidak tersimpan: " + e.getMessage());
        }
    }

    public String key() {
        if (apiKey != null && !apiKey.isBlank()) return apiKey.trim();
        String env = System.getenv("GROQ_API_KEY");
        return env == null ? "" : env.trim();
    }
}
