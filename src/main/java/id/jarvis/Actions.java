package id.jarvis;

import com.mojang.datafixers.util.Pair;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** Semua method di sini harus dipanggil di thread server. */
public final class Actions {
    private static final class Tawaran {
        String itemId;
        int jumlah;
        Prices.Syarat syarat;
        boolean diterima;
        int progres;
    }

    private static final Map<UUID, Tawaran> TAWARAN = new ConcurrentHashMap<>();
    private static final Random RANDOM = new Random();

    /** Dipakai juga oleh sisi pemain untuk mengenali balasan Jarvis */
    public static final String AWALAN = "[Jarvis Ai] ";

    private Actions() {
    }

    public static void say(ServerPlayer player, String text) {
        player.sendSystemMessage(Component.literal(AWALAN + text));
    }

    public static void run(ServerPlayer player, Intent intent) {
        switch (intent.aksi()) {
            case "biome" -> biome(player, intent.target());
            case "structure" -> structure(player, intent.target());
            case "item" -> offer(player, intent.target(), intent.jumlah());
            case "setuju" -> accept(player);
            case "selesai" -> finish(player);
            case "batal" -> say(player, TAWARAN.remove(player.getUUID()) != null
                ? "Oke, dibatalkan." : "Tidak ada permintaan yang aktif.");
            case "stop" -> say(player, Guide.stop(player.getUUID())
                ? "Penunjuk jalan dimatikan." : "Tidak ada penunjuk jalan yang aktif.");
            default -> say(player, intent.jawaban().isBlank() ? "Maaf, aku belum paham." : intent.jawaban());
        }
    }

    private static String clean(String target) {
        String t = target.toLowerCase().trim().replace(' ', '_');
        return t.startsWith("minecraft:") ? t.substring(10) : t;
    }

    /** 2 = sama persis, 1 = varian (village -> village_plains, forest -> dark_forest), 0 = beda */
    private static int match(Identifier id, String query) {
        String path = id.getPath();
        if (path.equals(query) || id.toString().equals(query)) return 2;
        return path.startsWith(query + "_") || path.endsWith("_" + query) ? 1 : 0;
    }

    private static void biome(ServerPlayer player, String target) {
        String q = clean(target);
        ServerLevel level = player.level();
        var all = level.registryAccess().lookupOrThrow(Registries.BIOME).listElements().toList();
        boolean exact = all.stream().anyMatch(h -> match(h.key().identifier(), q) == 2);
        List<Holder<Biome>> wanted = all.stream()
            .filter(h -> match(h.key().identifier(), q) >= (exact ? 2 : 1))
            .<Holder<Biome>>map(h -> h).toList();
        if (wanted.isEmpty()) {
            say(player, "Aku tidak kenal biome \"" + q + "\".");
            return;
        }
        Pair<BlockPos, Holder<Biome>> found = level.findClosestBiome3d(
            h -> wanted.stream().anyMatch(w -> w.value() == h.value()), player.blockPosition(), 6400, 32, 64);
        report(player, "Biome " + q, found == null ? null : found.getFirst(), true);
    }

    private static void structure(ServerPlayer player, String target) {
        String q = clean(target);
        ServerLevel level = player.level();
        var all = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).listElements().toList();
        boolean exact = all.stream().anyMatch(h -> match(h.key().identifier(), q) == 2);
        List<Holder<Structure>> wanted = all.stream()
            .filter(h -> match(h.key().identifier(), q) >= (exact ? 2 : 1))
            .<Holder<Structure>>map(h -> h).toList();
        if (wanted.isEmpty()) {
            say(player, "Aku tidak kenal structure \"" + q + "\".");
            return;
        }
        Pair<BlockPos, Holder<Structure>> found = level.getChunkSource().getGenerator()
            .findNearestMapStructure(level, HolderSet.direct(wanted), player.blockPosition(), 100, false);
        if (found == null) {
            report(player, "Structure " + q, null, false);
            return;
        }
        // Hasil pencarian hanya menunjuk chunk awal. Ambil posisi bangunan aslinya, termasuk Y.
        BlockPos pos = found.getFirst();
        StructureStart start = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.STRUCTURE_STARTS)
            .getStartForStructure(found.getSecond().value());
        if (start != null && start.isValid() && !start.getPieces().isEmpty()) {
            // potongan pertama = pusat bangunan (alun-alun desa, pusat ancient city, dll.)
            report(player, "Structure " + q, start.getPieces().get(0).getBoundingBox().getCenter(), true);
        } else {
            report(player, "Structure " + q, pos, false);
        }
    }

    private static void report(ServerPlayer player, String what, BlockPos pos, boolean tahuY) {
        if (pos == null) {
            say(player, what + " tidak ketemu di sekitar sini. Mungkin ada di dimensi lain.");
            return;
        }
        int dx = pos.getX() - player.blockPosition().getX();
        int dz = pos.getZ() - player.blockPosition().getZ();
        say(player, what + " terdekat: X=" + pos.getX() + (tahuY ? " Y=" + pos.getY() : "") + " Z=" + pos.getZ()
            + " (sekitar " + (int) Math.sqrt((double) dx * dx + (double) dz * dz) + " blok). "
            + "Ikuti penunjuknya, atau bilang \"" + JarvisMod.config.namaAi + " stop\".");
        Guide.start(player, what, pos, tahuY);
    }

    private static Item item(String id) {
        Identifier key = Identifier.tryParse(id);
        return key == null ? null : BuiltInRegistries.ITEM.getOptional(key).orElse(null);
    }

    private static void offer(ServerPlayer player, String target, int amount) {
        if (player.level().getServer().isDedicatedServer() && !JarvisMod.config.itemDiServer) {
            say(player, "Di server ini aku tidak memberi item. Aku masih bisa mencarikan biome dan structure.");
            return;
        }
        Tawaran old = TAWARAN.get(player.getUUID());
        if (old != null && old.diterima) {
            say(player, "Selesaikan dulu syarat yang lama (" + describe(old) + "), atau bilang batal.");
            return;
        }
        String id = "minecraft:" + clean(target);
        if (item(id) == null || Prices.dilarang(id)) {
            say(player, "Item \"" + clean(target) + "\" tidak ada atau tidak boleh kuberikan.");
            return;
        }
        int n = Math.max(1, Math.min(amount, JarvisMod.config.maksJumlahItem));
        long total = (long) Prices.nilai(id, JarvisMod.config.harga) * n;
        if (total > Prices.MAKS_NILAI) {
            say(player, "Itu terlalu banyak atau terlalu mahal. Coba jumlah lebih sedikit.");
            return;
        }
        Tawaran t = new Tawaran();
        t.itemId = id;
        t.jumlah = n;
        t.syarat = Prices.buat(id, (int) total, RANDOM);
        TAWARAN.put(player.getUUID(), t);
        say(player, "Boleh, " + n + "x " + clean(id) + ". Syaratnya: " + describe(t)
            + ". Bilang \"" + JarvisMod.config.namaAi + " setuju\" atau \"" + JarvisMod.config.namaAi + " batal\".");
    }

    private static String describe(Tawaran t) {
        Prices.Syarat s = t.syarat;
        String name = s.target().replace("minecraft:", "");
        return switch (s.jenis()) {
            case ITEM -> "serahkan " + s.jumlah() + "x " + name;
            case XP -> "bayar " + s.jumlah() + " level XP";
            case BUNUH -> "bunuh " + s.jumlah() + " " + name + " (" + t.progres + "/" + s.jumlah() + ")";
        };
    }

    private static void accept(ServerPlayer player) {
        Tawaran t = TAWARAN.get(player.getUUID());
        if (t == null) {
            say(player, "Belum ada tawaran. Minta item dulu.");
            return;
        }
        t.diterima = true;
        say(player, "Sepakat: " + describe(t) + ". Kalau sudah siap, bilang \""
            + JarvisMod.config.namaAi + " selesai\".");
    }

    private static void finish(ServerPlayer player) {
        Tawaran t = TAWARAN.get(player.getUUID());
        if (t == null || !t.diterima) {
            say(player, t == null ? "Tidak ada syarat yang aktif." : "Bilang setuju dulu ya.");
            return;
        }
        Prices.Syarat s = t.syarat;
        boolean ok = switch (s.jenis()) {
            case XP -> player.experienceLevel >= s.jumlah();
            case BUNUH -> t.progres >= s.jumlah();
            case ITEM -> count(player.getInventory(), item(s.target())) >= s.jumlah();
        };
        if (!ok) {
            say(player, "Syaratnya belum terpenuhi: " + describe(t) + ".");
            return;
        }
        if (s.jenis() == Prices.Jenis.XP) player.giveExperienceLevels(-s.jumlah());
        if (s.jenis() == Prices.Jenis.ITEM) take(player.getInventory(), item(s.target()), s.jumlah());
        TAWARAN.remove(player.getUUID());
        give(player, item(t.itemId), t.jumlah);
        say(player, "Syarat terpenuhi. " + t.jumlah + "x " + t.itemId.replace("minecraft:", "")
            + " sudah kuberikan.");
    }

    private static int count(Inventory inv, Item item) {
        int total = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.is(item)) total += stack.getCount();
        }
        return total;
    }

    private static void take(Inventory inv, Item item, int amount) {
        for (int i = 0; i < inv.getContainerSize() && amount > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.is(item)) {
                int n = Math.min(amount, stack.getCount());
                stack.shrink(n);
                amount -= n;
            }
        }
    }

    private static void give(ServerPlayer player, Item item, int amount) {
        while (amount > 0) {
            int n = Math.min(amount, item.getDefaultMaxStackSize());
            ItemStack stack = new ItemStack(item, n);
            player.getInventory().add(stack);
            if (!stack.isEmpty()) player.drop(stack, false); // inventory penuh: jatuhkan di kaki
            amount -= n;
        }
    }

    public static void onKill(ServerPlayer player, LivingEntity victim) {
        Tawaran t = TAWARAN.get(player.getUUID());
        if (t == null || !t.diterima || t.syarat.jenis() != Prices.Jenis.BUNUH) return;
        if (!BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString().equals(t.syarat.target())) return;
        if (t.progres < t.syarat.jumlah()) {
            t.progres++;
            say(player, "Progres: " + describe(t));
        }
    }

    /** Dipanggil saat server berhenti, supaya tawaran tidak terbawa ke world lain. */
    public static void reset() {
        TAWARAN.clear();
    }
}
