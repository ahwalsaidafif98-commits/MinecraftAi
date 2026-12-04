package id.jarvis;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Isi file config/jarvis.json */
public class Config {
    public String namaAi = "jarvis";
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
    public boolean cosKepala;
    public boolean cosMuka;
    public boolean cosBadan;
    public boolean cosTangan;
    public boolean cosKaki;
    public boolean cosSepatu;
    public boolean cosSayap;
    public int warnaCosmetic = 0;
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
                if (c != null) return c;
            } else {
                Files.createDirectories(file.getParent());
                Files.writeString(file, gson.toJson(new Config()));
            }
        } catch (Exception e) {
            System.err.println("[Jarvis] Config rusak, pakai bawaan: " + e.getMessage());
        }
        return new Config();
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
