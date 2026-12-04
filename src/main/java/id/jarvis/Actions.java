package id.jarvis;

import com.mojang.datafixers.util.Pair;
import java.util.List;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.Difficulty;
import net.minecraft.core.Direction;
import java.util.ArrayList;
import java.util.HashMap;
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
        Hadiah hadiah;
        Prices.Syarat syarat;
        /** Mob syarat yang sedang hidup */
        final List<Entity> mob = new ArrayList<>();
        boolean diterima;
        int progres;
    }

    private static final Map<UUID, Tawaran> TAWARAN = new ConcurrentHashMap<>();
    private static final Random RANDOM = new Random();
    /** Saran nama yang menunggu jawaban "ya" */
    private static final Map<UUID, Intent> SARAN = new ConcurrentHashMap<>();

    /** Dipakai juga oleh sisi pemain untuk mengenali balasan Jarvis */
    public static final String AWALAN_YUKI = "[Yuki Ai] ";
    public static final String AWALAN_JARVIS = "[Jarvis Ai] ";

    /** Sisi pemain mengenali dua kalimat ini untuk mematikan atau menyalakan suara */
    public static final String SUARA_MATI = "Suara balasan dimatikan.";
    public static final String SUARA_NYALA = "Suara balasan dinyalakan.";

    private Actions() {
    }

    public static void say(ServerPlayer player, String text) {
        player.sendSystemMessage(Component.literal((JarvisMod.config.jarvis() ? AWALAN_JARVIS : AWALAN_YUKI) + text));
    }

    public static void run(ServerPlayer player, Intent intent) {
        if (intent.aksi().equals("ya")) {
            Intent saran = SARAN.remove(player.getUUID());
            if (saran == null) say(player, "Tidak ada saran yang sedang menunggu.");
            else run(player, saran);
            return;
        }
        SARAN.remove(player.getUUID());
        switch (intent.aksi()) {
            case "biome" -> biome(player, intent.target());
            case "structure" -> structure(player, intent.target());
            case "item" -> offer(player, intent.target(), intent.jumlah());
            case "rumah" -> offerRumah(player, intent.target(), intent.jumlah());
            case "farm" -> offerFarm(player, intent.target());
            case "resep" -> resep(player, intent.target());
            case "setuju" -> accept(player);
            case "selesai" -> finish(player);
            case "batal" -> cancel(player);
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

    /** id lengkap dari nama persis (termasuk item dari mod lain), atau null */
    private static String idItem(String target) {
        String t = clean(target);
        String id = t.contains(":") ? t : "minecraft:" + t;
        if (item(id) != null && !id.equals("minecraft:air")) return id;
        return BuiltInRegistries.ITEM.keySet().stream()
            .filter(k -> k.getPath().equals(t) && !t.equals("air"))
            .map(Identifier::toString).findFirst().orElse(null);
    }

    public static boolean adaItem(String target) {
        return idItem(target) != null;
    }

    /** Menawarkan nama yang mirip. false kalau tidak ada yang mirip. */
    public static boolean sarankan(ServerPlayer player, Intent intent) {
        Map<String, String> nama = new HashMap<>(Parser.alias());
        BuiltInRegistries.ITEM.keySet().forEach(k -> nama.put(k.getPath(), k.getPath()));
        nama.remove("air");
        String mirip = Saran.terdekat(clean(intent.target()), nama.keySet());
        if (mirip == null) return false;
        String benar = nama.get(mirip);
        SARAN.put(player.getUUID(), new Intent(intent.aksi(), benar, intent.jumlah(), ""));
        String ketik = intent.aksi().equals("resep") ? "resep " + benar
            : "minta " + Math.max(1, intent.jumlah()) + " " + benar;
        say(player, "Mungkin item yang kamu inginkan: " + benar.replace('_', ' ') + ". Yang benar diketik: "
            + JarvisMod.config.namaAi + " " + ketik + ". Atau bilang \"" + JarvisMod.config.namaAi + " ya\".");
        return true;
    }

    private static void offer(ServerPlayer player, String target, int amount) {
        String id = idItem(target);
        if (id == null) {
            if (!sarankan(player, new Intent("item", target, amount, ""))) {
                say(player, "Aku tidak menemukan item bernama \"" + clean(target) + "\" atau yang mirip.");
            }
            return;
        }
        int n = Math.max(1, Math.min(amount, JarvisMod.config.maksJumlahItem));
        if (amount > n) say(player, "Sekali minta paling banyak " + n + ".");
        // nilai dibatasi supaya syaratnya tetap ringan untuk item semahal apa pun
        int total = (int) Math.min(Prices.MAKS_NILAI,
            (long) Prices.nilai(id, JarvisMod.config.harga) * n);
        Item item = item(id);
        tawarkan(player, id, total, new Hadiah() {
            @Override
            public String nama() {
                return n + "x " + clean(id).replace("minecraft:", "");
            }

            @Override
            public void beri(ServerPlayer p) {
                give(p, item, n);
            }
        });
    }

    private static void offerRumah(ServerPlayer player, String gaya, int ukuran) {
        Rumah rumah = Rumah.buat(gaya, ukuran);
        if (rumah == null) {
            say(player, "Gaya rumah yang bisa kubuat: " + Rumah.daftarGaya() + ".");
            return;
        }
        tawarkan(player, "", rumah.nilai(), rumah);
    }

    private static void offerFarm(ServerPlayer player, String jenis) {
        Farm farm = Farm.buat(jenis);
        if (farm == null) {
            say(player, "Farm yang bisa kubuat: " + Farm.daftar() + ".");
            return;
        }
        tawarkan(player, "", farm.nilai(), farm);
    }

    private static void resep(ServerPlayer player, String target) {
        String id = idItem(target);
        if (id == null) {
            if (!sarankan(player, new Intent("resep", target, 0, ""))) {
                say(player, "Aku tidak kenal item \"" + clean(target) + "\".");
            }
            return;
        }
        Item item = item(id);
        List<String> baris = Resep.cari(player, item);
        if (baris.isEmpty()) {
            say(player, clean(target) + " tidak punya resep meja kerja.");
            return;
        }
        say(player, "Resep " + clean(target) + ":");
        baris.forEach(b -> player.sendSystemMessage(Component.literal("  " + b)));
    }

    private static void tawarkan(ServerPlayer player, String itemId, int nilai, Hadiah hadiah) {
        if (player.level().getServer().isDedicatedServer() && !JarvisMod.config.itemDiServer) {
            say(player, "Di server ini aku tidak memberi item, rumah, atau farm.");
            return;
        }
        Tawaran old = TAWARAN.get(player.getUUID());
        if (old != null && old.diterima) {
            say(player, "Selesaikan dulu syarat yang lama (" + describe(old) + "), atau bilang batal.");
            return;
        }
        Tawaran t = new Tawaran();
        t.hadiah = hadiah;
        t.syarat = Prices.buat(itemId, nilai, RANDOM);
        // di mode damai monster tidak bisa muncul
        while (t.syarat.jenis() == Prices.Jenis.BUNUH && player.level().getDifficulty() == Difficulty.PEACEFUL) {
            t.syarat = Prices.buat(itemId, nilai, RANDOM);
        }
        TAWARAN.put(player.getUUID(), t);
        say(player, "Boleh, " + hadiah.nama() + ". Syaratnya: " + describe(t)
            + ". Bilang \"" + JarvisMod.config.namaAi + " setuju\" atau \"" + JarvisMod.config.namaAi + " batal\".");
    }

    private static void cancel(ServerPlayer player) {
        Tawaran t = TAWARAN.remove(player.getUUID());
        if (t != null) buang(t);
        say(player, t != null ? "Oke, dibatalkan." : "Tidak ada permintaan yang aktif.");
    }

    private static void buang(Tawaran t) {
        t.mob.forEach(Entity::discard);
        t.mob.clear();
    }

    /** Munculkan mob di sekitar pemain, paling banyak 5 sekaligus. */
    private static void gelombang(ServerPlayer player, Tawaran t) {
        buang(t);
        ServerLevel level = player.level();
        EntityType<?> jenis = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(t.syarat.target()));
        int mau = Math.min(5, t.syarat.jumlah() - t.progres);
        for (int coba = 0; coba < 200 && t.mob.size() < mau; coba++) {
            double sudut = RANDOM.nextDouble() * Math.PI * 2;
            int jauh = 5 + RANDOM.nextInt(6);
            BlockPos dasar = player.blockPosition().offset(
                (int) Math.round(Math.cos(sudut) * jauh), 0, (int) Math.round(Math.sin(sudut) * jauh));
            for (int dy = 4; dy >= -4; dy--) {
                BlockPos p = dasar.above(dy);
                if (!level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)
                    || !kosong(level, p) || !kosong(level, p.above())) continue;
                Entity e = jenis.spawn(level, p, EntitySpawnReason.COMMAND);
                if (e instanceof Mob mob) {
                    mob.setPersistenceRequired();
                    // helm supaya zombie dan skeleton tidak terbakar matahari
                    mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    mob.setDropChance(EquipmentSlot.HEAD, 0F);
                    t.mob.add(mob);
                }
                break;
            }
        }
        say(player, t.mob.isEmpty()
            ? "Tidak ada tempat untuk memunculkan monster. Pindah ke area lapang lalu bilang setuju lagi."
            : t.mob.size() + " " + t.syarat.target().replace("minecraft:", "") + " muncul. Hati-hati!");
    }

    private static boolean kosong(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getFluidState(p).isEmpty();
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
            say(player, "Belum ada tawaran. Minta sesuatu dulu.");
            return;
        }
        t.diterima = true;
        say(player, "Sepakat: " + describe(t) + ". Kalau sudah siap, bilang \""
            + JarvisMod.config.namaAi + " selesai\".");
        // bilang setuju lagi = munculkan ulang mob yang hilang
        if (t.syarat.jenis() == Prices.Jenis.BUNUH && t.progres < t.syarat.jumlah()) gelombang(player, t);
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
        String halangan = t.hadiah.halangan(player);
        if (halangan != null) {
            say(player, halangan);
            return;
        }
        if (s.jenis() == Prices.Jenis.XP) player.giveExperienceLevels(-s.jumlah());
        if (s.jenis() == Prices.Jenis.ITEM) take(player.getInventory(), item(s.target()), s.jumlah());
        TAWARAN.remove(player.getUUID());
        buang(t);
        t.hadiah.beri(player);
        say(player, "Syarat terpenuhi. " + t.hadiah.nama() + " sudah kuberikan.");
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

    /** Hanya mob yang dimunculkan Jarvis yang dihitung. */
    public static void onDeath(LivingEntity korban, Entity pembunuh) {
        TAWARAN.forEach((id, t) -> {
            if (!t.mob.remove(korban)) return;
            ServerPlayer player = ((ServerLevel) korban.level()).getServer().getPlayerList().getPlayer(id);
            if (player == null) return;
            if (pembunuh == player) {
                t.progres++;
                say(player, "Progres: " + describe(t));
            }
            if (t.mob.isEmpty() && t.progres < t.syarat.jumlah()) gelombang(player, t);
        });
    }

    /** Buang mob syarat sebelum world disimpan */
    public static void bersihkanMob() {
        TAWARAN.values().forEach(Actions::buang);
    }

    /** Dipanggil saat server berhenti, supaya tawaran tidak terbawa ke world lain. */
    public static void reset() {
        TAWARAN.clear();
        SARAN.clear();
    }
}
