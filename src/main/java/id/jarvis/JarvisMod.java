package id.jarvis;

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

    @Override
    public void onInitialize() {
        config = Config.load(FabricLoader.getInstance().getConfigDir().resolve("jarvis.json"));
        ServerLifecycleEvents.SERVER_STARTED.register(s -> server = s);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            server = null;
            VOICE_ON.clear();
            Actions.reset();
            Guide.reset();
        });

        ServerTickEvents.END_SERVER_TICK.register(Guide::tick);

        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            String command = Parser.stripName(message.signedContent(), config.namaAi);
            if (command != null) {
                UUID id = sender.getUUID();
                // dijalankan setelah pesan chat pemain tampil
                sender.level().getServer().execute(() -> handle(id, command));
            }
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (source.getEntity() instanceof ServerPlayer player) Actions.onKill(player, entity);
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
            Actions.say(player, config.key().isEmpty()
                ? "Voice butuh apiKey di config/jarvis.json."
                : "Aku mendengarkan. Ucapanmu dikirim ke layanan AI untuk diubah jadi teks. "
                    + "Mulai tiap perintah dengan \"" + config.namaAi + "\".");
            return;
        }
        if (lower.equals("voice off")) {
            VOICE_ON.remove(id);
            Actions.say(player, "Voice dimatikan.");
            return;
        }
        if (command.isEmpty()) {
            Actions.say(player, "Ya? Contoh: " + config.namaAi + " cari structure desa");
            return;
        }

        Intent local = Parser.parse(command);
        // perintah pendek dan jelas tidak perlu AI
        if (local != null && (local.target().isEmpty() || config.key().isEmpty())) {
            Actions.run(player, local);
            return;
        }
        if (config.key().isEmpty()) {
            Actions.say(player, "Tanpa apiKey aku cuma paham: cari biome/structure <nama>, "
                + "minta <jumlah> <item>, setuju, selesai, batal.");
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
        WORKERS.execute(() -> {
            Intent result;
            try {
                result = Ai.ask(c, command, dimension);
            } catch (Exception e) {
                System.err.println("[Jarvis] " + e);
                result = local != null ? local
                    : new Intent("ngobrol", "", 0, "AI sedang tidak bisa dihubungi. Cek log.");
            }
            Intent intent = Parser.koreksi(command, result);
            s.execute(() -> {
                ServerPlayer p = s.getPlayerList().getPlayer(id);
                if (p != null) Actions.run(p, intent);
            });
        });
    }

    /** Dipanggil dari Voice setelah satu kalimat selesai direkam */
    static void onSpeech(UUID id, byte[] wav) {
        MinecraftServer s = server;
        Config c = config;
        if (s == null || c.key().isEmpty()) return;
        WORKERS.execute(() -> {
            try {
                String command = Parser.stripName(Ai.transcribe(c, wav), c.namaAi);
                if (command == null) return; // tidak memanggil nama AI
                s.execute(() -> {
                    ServerPlayer p = s.getPlayerList().getPlayer(id);
                    if (p == null) return;
                    Actions.say(p, "Kudengar: " + command);
                    handle(id, command);
                });
            } catch (Exception e) {
                System.err.println("[Jarvis] voice: " + e);
            }
        });
    }
}
