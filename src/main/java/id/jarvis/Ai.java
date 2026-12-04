package id.jarvis;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

/** Koneksi ke API yang kompatibel OpenAI (bawaan: Groq). Dipanggil di luar thread server. */
public final class Ai {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private static final String PROMPT = """
        Kamu asisten bernama %s di dalam Minecraft Java 1.21.11. %s Jawab dalam Bahasa Indonesia.
        Balas HANYA JSON: {"aksi":"...","target":"...","jumlah":0,"jawaban":"..."}
        aksi:
        - "biome": pemain minta dicarikan biome. target = id vanilla, mis. cherry_grove.
        - "structure": minta dicarikan structure. target = id vanilla, mis. village, ancient_city, fortress.
        - "item": minta item. target = id item vanilla, mis. diamond. jumlah = banyaknya.
        - "rumah": minta dibuatkan rumah. target = salah satu: kayu, batu, modern, sakura, gurun
          (pilih yang paling mirip permintaan). jumlah = 1 kecil, 2 sedang, 3 besar.
        - "farm": minta dibuatkan farm, ladang, atau kandang. target = salah satu: gandum, wortel, kentang,
          bit, semangka, labu, tebu, kaktus, netherwart, sapi, domba, babi, ayam, daging (farm daging). Kalau yang diminta
          tidak ada di daftar (mis. iron farm), isi target dengan nama itu apa adanya, jangan diganti.
        - "resep": tanya cara crafting satu item. target = id item vanilla.
        - "ya": pemain membenarkan saran nama item.
        - "setuju", "selesai", "batal": menanggapi syarat yang sedang ditawarkan.
        - "stop": minta penunjuk jalan dimatikan.
        - "ngobrol": selain itu. Isi jawaban.
        Kamu menjawab semua pertanyaan tentang Minecraft: resep crafting, mob, enchant, potion, redstone,
        farming, bertahan hidup, boss, dan lainnya. Cara crafting satu item memakai "resep". Pertanyaan lain
        "ngobrol", walaupun menyebut item, biome, atau structure.
        Jawaban 1 sampai 4 kalimat, teks biasa tanpa markdown. Untuk resep, sebutkan bahan dan susunannya.
        Kalau tidak yakin, terutama soal hal yang berbeda antar versi, katakan terus terang. Jangan mengarang.
        Kamu tidak bisa memberi item sendiri dan tidak bisa mengubah syarat; game yang mengaturnya.
        Jangan mengarang koordinat. Dimensi pemain sekarang: %s.
        """;

    private Ai() {
    }

    public static Intent ask(Config c, String text, String dimension, List<String[]> riwayat) throws IOException, InterruptedException {
        JsonObject body = new JsonObject();
        body.addProperty("model", c.modelChat);
        JsonArray messages = new JsonArray();
        messages.add(message("system", PROMPT.formatted(c.namaAi, c.jarvis()
            ? "Kamu asisten yang tenang, sopan, dan rapi."
            : "Kamu gadis anime yang ceria, manis, dan sopan.", dimension)));
        for (String[] lama : riwayat) {
            messages.add(message("user", lama[0]));
            JsonObject jawaban = new JsonObject();
            jawaban.addProperty("aksi", "ngobrol");
            jawaban.addProperty("jawaban", lama[1]);
            messages.add(message("assistant", jawaban.toString()));
        }
        messages.add(message("user", text));
        body.add("messages", messages);
        JsonObject format = new JsonObject();
        format.addProperty("type", "json_object");
        body.add("response_format", format);

        HttpRequest request = request(c, "/chat/completions")
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
        String content = send(request).getAsJsonArray("choices").get(0).getAsJsonObject()
            .getAsJsonObject("message").get("content").getAsString();
        JsonObject o = JsonParser.parseString(content).getAsJsonObject();
        return new Intent(str(o, "aksi"), str(o, "target"), num(o, "jumlah"), str(o, "jawaban"));
    }

    public static String transcribe(Config c, byte[] wav) throws IOException, InterruptedException {
        String boundary = "----jarvis" + System.nanoTime();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        field(out, boundary, "model", c.modelSuara);
        field(out, boundary, "language", c.bahasaSuara);
        field(out, boundary, "prompt", c.namaAi);
        out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"a.wav\"\r\n"
            + "Content-Type: audio/wav\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        out.write(wav);
        out.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

        HttpRequest request = request(c, "/audio/transcriptions")
            .header("Content-Type", "multipart/form-data; boundary=" + boundary)
            .POST(HttpRequest.BodyPublishers.ofByteArray(out.toByteArray())).build();
        return str(send(request), "text");
    }

    private static void field(ByteArrayOutputStream out, String boundary, String name, String value) throws IOException {
        out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + name + "\"\r\n\r\n"
            + value + "\r\n").getBytes(StandardCharsets.UTF_8));
    }

    private static HttpRequest.Builder request(Config c, String path) {
        return HttpRequest.newBuilder(URI.create(c.baseUrl + path))
            .timeout(Duration.ofSeconds(30))
            .header("Authorization", "Bearer " + c.key());
    }

    private static JsonObject send(HttpRequest request) throws IOException, InterruptedException {
        HttpResponse<String> r = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() != 200) {
            System.err.println("[Jarvis] API " + r.statusCode() + ": " + r.body());
            throw new IOException("API menjawab " + r.statusCode());
        }
        return JsonParser.parseString(r.body()).getAsJsonObject();
    }

    private static JsonObject message(String role, String content) {
        JsonObject o = new JsonObject();
        o.addProperty("role", role);
        o.addProperty("content", content);
        return o;
    }

    private static String str(JsonObject o, String key) {
        return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : "";
    }

    private static int num(JsonObject o, String key) {
        try {
            return o.has(key) ? o.get(key).getAsInt() : 0;
        } catch (RuntimeException e) {
            return 0;
        }
    }
}
