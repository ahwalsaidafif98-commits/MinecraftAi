package id.jarvis;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public class JarvisMod implements ModInitializer {
    public static volatile Config config = new Config();
    private static volatile MinecraftServer server;
    private static final ExecutorService WORKERS = Executors.newFixedThreadPool(3, r -> {
        Thread t = new Thread(r, "jarvis-ai");
        t.setDaemon(true);
        return t;
    });
    private static final Map<UUID, Long> LAST_CALL = new ConcurrentHashMap<>();
    /** Pemain yang mengizinkan suaranya didengar */
    static final Set<UUID> VOICE_ON = ConcurrentHashMap.newKeySet();
    /** Untuk "jarvis status" */
    static final Map<UUID, Integer> PAKET_SUARA = new ConcurrentHashMap<>();
    private static final Map<UUID, String> TERAKHIR = new ConcurrentHashMap<>();
    /** Tanya jawab terakhir tiap pemain, supaya pertanyaan lanjutan nyambung */
    private static final Map<UUID, List<String[]>> RIWAYAT = new ConcurrentHashMap<>();

    @Override
    public void onInitialize() {
        config = Config.load(FabricLoader.getInstance().getConfigDir().resolve("jarvis.json"));
        loadVoice();
        ServerLifecycleEvents.SERVER_STARTED.register(s -> server = s);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            server = null;
            PAKET_SUARA.clear();
            TERAKHIR.clear();
            RIWAYAT.clear();
            Actions.reset();
            Guide.reset();
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(s -> Actions.bersihkanMob());
        ServerTickEvents.END_SERVER_TICK.register(Guide::tick);

        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            String awal = Parser.stripName(message.signedContent(), config.namaAi);
            String command = awal != null ? awal
                : Parser.namaDiBelakang(message.signedContent(), config.namaAi, false);
            if (command != null) {
                UUID id = sender.getUUID();
                // dijalankan setelah pesan chat pemain tampil
                sender.level().getServer().execute(() -> handle(id, command));
            }
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            Actions.onDeath(entity, source.getEntity());
        });
    }

    /** Harus di thread server */
    private static void handle(UUID id, String command) {
        MinecraftServer s = server;
        ServerPlayer player = s == null ? null : s.getPlayerList().getPlayer(id);
        if (player == null) return;

        String lower = command.toLowerCase().trim();
        if (lower.equals("voice on")) {
            VOICE_ON.add(id);
            saveVoice();
            Actions.say(player, config.key().isEmpty()
                ? "Voice butuh apiKey di config/jarvis.json."
                : "Aku mendengarkan. Ucapanmu dikirim ke layanan AI untuk diubah jadi teks. "
                    + "Mulai tiap perintah dengan \"" + config.namaAi + "\".");
            return;
        }
        if (lower.equals("voice off")) {
            VOICE_ON.remove(id);
            saveVoice();
            Actions.say(player, "Voice dimatikan.");
            return;
        }
        if (lower.matches("(suara (off|mati)|diam|matikan suara)[.!?]?")) {
            Actions.say(player, Actions.SUARA_MATI);
            return;
        }
        if (lower.matches("(suara (on|nyala)|nyalakan suara)[.!?]?")) {
            Actions.say(player, Actions.SUARA_NYALA);
            return;
        }
        if (lower.matches("status[.!?]?")) {
            Actions.say(player, "API key: " + (config.key().isEmpty() ? "BELUM diisi" : "terisi")
                + ". Simple Voice Chat: " + (FabricLoader.getInstance().isModLoaded("voicechat") ? "ada" : "TIDAK ada")
                + ". Mode voice: " + (VOICE_ON.contains(id) ? "aktif" : "MATI (ketik jarvis voice on)")
                + ". Paket mikrofon diterima: " + PAKET_SUARA.getOrDefault(id, 0)
                + ". Terakhir: " + TERAKHIR.getOrDefault(id, "belum ada ucapan"));
            return;
        }
        if (command.isEmpty()) {
            Actions.say(player, "Ya? Contoh: " + config.namaAi + " cari structure desa");
            return;
        }

        if (Parser.terimaKasih(command)) {
            Actions.say(player, config.jarvis()
                ? "Sama-sama. Senang bisa membantu. Panggil saya kapan saja."
                : "Sama-sama! Yuki senang bisa bantu kamu. Panggil Yuki lagi ya!");
            return;
        }

        Intent local = Parser.parse(command);
        // perintah pendek dan jelas tidak perlu AI
        boolean soalItem = local != null && (local.aksi().equals("item") || local.aksi().equals("resep"));
        if (local != null && (local.target().isEmpty() || config.key().isEmpty()
                || (soalItem && Actions.adaItem(local.target())))) {
            Actions.run(player, local);
            return;
        }
        // salah ketik ditawarkan dulu, jangan ditebak diam-diam oleh AI
        if (soalItem && Actions.sarankan(player, local)) return;
        if (config.key().isEmpty()) {
            Actions.say(player, "Tanpa apiKey aku cuma paham: cari biome/structure <nama>, "
                + "minta <jumlah> <item>, buatkan rumah <gaya>, buatkan farm <jenis>, resep <item>, setuju, selesai, batal.");
            return;
        }

        long now = System.currentTimeMillis();
        if (now - LAST_CALL.getOrDefault(id, 0L) < 3000) {
            Actions.say(player, "Pelan-pelan, tunggu sebentar.");
            return;
        }
        LAST_CALL.put(id, now);
        String dimension = player.level().dimension().identifier().toString();
        Config c = config;
        List<String[]> riwayat = List.copyOf(RIWAYAT.getOrDefault(id, List.of()));
        WORKERS.execute(() -> {
            Intent result;
            try {
                result = Ai.ask(c, command, dimension, riwayat);
            } catch (Exception e) {
                System.err.println("[Jarvis] " + e);
                result = local != null ? local
                    : new Intent("ngobrol", "", 0, "AI sedang tidak bisa dihubungi. Cek log.");
            }
            Intent intent = Parser.koreksi(command, result);
            s.execute(() -> {
                ServerPlayer p = s.getPlayerList().getPlayer(id);
                if (p == null) return;
                if (intent.aksi().equals("ngobrol")) ingat(id, command, intent.jawaban());
                Actions.run(p, intent);
            });
        });
    }

    /** Hanya di thread server. Simpan 4 tanya jawab terakhir. */
    private static void ingat(UUID id, String tanya, String jawab) {
        List<String[]> list = new ArrayList<>(RIWAYAT.getOrDefault(id, List.of()));
        list.add(new String[] {tanya, jawab});
        if (list.size() > 4) list.remove(0);
        RIWAYAT.put(id, list);
    }

    /** Dipanggil dari Voice setelah satu kalimat selesai direkam */
    static void onSpeech(UUID id, byte[] wav) {
        MinecraftServer s = server;
        Config c = config;
        if (s == null) return;
        if (c.key().isEmpty()) {
            tell(s, id, "Aku dengar suaramu, tapi apiKey di config/jarvis.json belum diisi.", false);
            return;
        }
        WORKERS.execute(() -> {
            try {
                String heard = Ai.transcribe(c, wav).trim();
                TERAKHIR.put(id, "terdengar \"" + heard + "\"");
                String awal = Parser.stripNameSuara(heard, c.namaAi);
                String command = awal != null ? awal : Parser.namaDiBelakang(heard, c.namaAi, true);
                if (command == null) {
                    // di atas hotbar saja, supaya obrolan biasa tidak memenuhi chat
                    tell(s, id, "Terdengar: \"" + heard + "\" (awali dengan " + c.namaAi + ")", true);
                    return;
                }
                s.execute(() -> {
                    ServerPlayer p = s.getPlayerList().getPlayer(id);
                    if (p == null) return;
                    Actions.say(p, "Kudengar: " + command);
                    handle(id, command);
                });
            } catch (Exception e) {
                System.err.println("[Jarvis] voice: " + e);
                TERAKHIR.put(id, "gagal: " + e.getMessage());
                tell(s, id, "Gagal mengubah suara jadi teks: " + e.getMessage(), false);
            }
        });
    }

    private static void tell(MinecraftServer s, UUID id, String text, boolean overlay) {
        s.execute(() -> {
            ServerPlayer p = s.getPlayerList().getPlayer(id);
            if (p == null) return;
            if (overlay) p.displayClientMessage(Component.literal(text), true);
            else Actions.say(p, text);
        });
    }

    /** Pilihan voice on disimpan supaya tidak perlu diketik ulang setelah restart */
    private static Path voiceFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("jarvis-voice.txt");
    }

    private static void loadVoice() {
        try {
            if (!Files.exists(voiceFile())) return;
            for (String line : Files.readAllLines(voiceFile())) {
                if (!line.isBlank()) VOICE_ON.add(UUID.fromString(line.trim()));
            }
        } catch (Exception e) {
            System.err.println("[Jarvis] " + e);
        }
    }

    private static void saveVoice() {
        try {
            Files.createDirectories(voiceFile().getParent());
            Files.write(voiceFile(), VOICE_ON.stream().map(UUID::toString).toList());
        } catch (Exception e) {
            System.err.println("[Jarvis] " + e);
        }
    }
}
