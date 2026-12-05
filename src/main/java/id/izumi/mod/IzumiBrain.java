package id.izumi.mod;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Otak Izumi: memahami pesan pemain lalu memilih aksi + balasan (tsundere, bisa ngambek). */
public final class IzumiBrain {
    private static final Random RNG = new Random();
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private IzumiBrain() {}

    public static void forget(UUID id) {
        SESSIONS.remove(id);
    }

    private static boolean any(String h, String... needles) {
        for (String n : needles) {
            if (h.contains(n)) return true;
        }
        return false;
    }

    private static <T> T pick(List<T> l) {
        return l.get(RNG.nextInt(l.size()));
    }

    private static boolean isGift(ItemStack s) {
        return s.is(Items.COOKIE) || s.is(Items.CAKE) || s.is(Items.SWEET_BERRIES) || s.is(Items.GOLDEN_APPLE)
                || s.is(Items.PUMPKIN_PIE) || s.is(Items.HONEY_BOTTLE) || s.is(Items.POPPY) || s.is(Items.PINK_TULIP)
                || s.is(Items.RED_TULIP) || s.is(Items.ROSE_BUSH) || s.is(Items.PEONY);
    }

    public static void handle(ServerPlayer player, String raw) {
        Session s = SESSIONS.computeIfAbsent(player.getUUID(), id -> new Session());
        int now = player.level().getServer().getTickCount();
        String lower = " " + raw.toLowerCase(Locale.ROOT).replace("izumi", " ").replaceAll("[,.!]", " ") + " ";
        IzumiNet.speak(player, think(player, s, now, raw, lower));
    }

    private static Reply think(ServerPlayer player, Session s, int now, String raw, String lower) {
        boolean offeredGift = any(lower, "hadiah", " nih ", "buat kamu", "untukmu", "kue", "cookie", "cake", "bunga", "permen", "ambil")
                && isGift(player.getMainHandItem());

        // ---------- sedang ngambek ----------
        if (s.sulking(now)) {
            if (offeredGift) {
                player.getMainHandItem().shrink(1);
                s.sulkUntil = -1;
                return Reply.of("E-eh?! Buat aku...? Hmph... y-yaudah, kali ini aku maafin. Tapi bukan berarti aku senang ya!",
                        Reply.SHY, "forgive", "tsun");
            }
            if (any(lower, "maaf", "sorry", "gomen", "ampun", "forgive")) {
                if (s.sulkUntil - now < 1200) {
                    s.sulkUntil = -1;
                    return Reply.of("Hmph... yaudah deh, aku maafin. Jangan diulang lagi ya, baka!", Reply.SHY, "forgive");
                }
                return Reply.of("Hmph! Belum! Bawain aku yang manis dulu (cookie, cake, atau bunga), baru aku pertimbangkan.",
                        Reply.SULK, "sulk");
            }
            return pick(List.of(
                    Reply.of("Hmph! Aku lagi ngambek, jangan ngomong sama aku!", Reply.SULK, "sulk"),
                    Reply.of("Nggak mau! Minta maaf dulu, baka!", Reply.SULK, "sulk", "baka"),
                    Reply.of("...(Izumi membuang muka)", Reply.SULK, "sulk")));
        }

        // ---------- hadiah ----------
        if (offeredGift) {
            player.getMainHandItem().shrink(1);
            return Reply.of("E-eh?! Buat aku? B-bukan berarti aku senang ya! ...Makasih.", Reply.SHY, "thanks", "tsun");
        }

        // ---------- dihina ----------
        if (any(lower, "bodoh", "jelek", "benci", "goblok", "tolol", "diam kamu", "payah")) {
            s.sulk(now, 2400);
            return Reply.of("Jahat! Hmph! Aku ngambek! Minta maaf dulu kalau mau aku bantu lagi!", Reply.SULK, "sulk", "baka");
        }

        boolean question = any(lower, "?", "cara ", "gimana", "bagaimana", " apa ", "apakah", "kenapa", "kapan", "berapa",
                "dimana", "di mana", " how ", " what ", "kok ", "jelaskan", "jelasin", "kasih tau", "info ");
        ServerLevel level = (ServerLevel) player.level();

        // ---------- berhenti menuntun ----------
        if (any(lower, " stop", "berhenti", "batal", "cukup ", "nggak usah", "gak usah")) {
            IzumiNet.guide(player, false, 0, 0, "");
            return Reply.of("Oke, aku berhenti nuntun. Panggil aku lagi kalau butuh ya~", Reply.NORMAL, "unya");
        }

        // ---------- cari item di chest ----------
        if (any(lower, "chest", "peti", "kotak", "barrel", "storage", "gudang", "shulker")) {
            Optional<Item> item = ItemResolver.find(lower);
            if (item.isEmpty()) {
                return Reply.of("Mau aku cariin item apa di chest? Sebutin namanya ya, misalnya 'cari diamond di chest'.",
                        Reply.NORMAL, "think");
            }
            return searchChests(player, level, item.get());
        }

        // ---------- cari struktur ----------
        StructureFinder.Kind kind = StructureFinder.match(lower);
        if (kind != null && any(lower, "cari", "carikan", "dimana", "di mana", "tunjuk", "antar", "arah", "locate",
                "where", "temukan", "nuntun", "tuntun", "ke mana", "kemana")) {
            return locate(player, level, kind);
        }

        // ---------- minta item ----------
        if (!question && any(lower, "kasih", "kasi ", "beri", "berikan", "minta", "give", "ambilkan", "bagi ")) {
            Optional<Item> item = ItemResolver.find(lower);
            if (item.isPresent()) {
                return give(player, s, now, raw, item.get());
            }
        }

        // ---------- digoda ----------
        if (any(lower, "cantik", "imut", "manis", "kawaii", "lucu", "sayang", "cinta", "love", "cium", "peluk", "pacar",
                "kangen", "suka kamu", "goda", "cute", "pretty", "waifu", "istri", "nikah")) {
            if (now - s.lastTease > 1200) {
                s.teaseCount = 0;
            }
            s.lastTease = now;
            s.teaseCount++;
            if (s.teaseCount >= 6) {
                s.sulk(now, 2400);
                return Reply.of("Hmph! Kamu keterlaluan! Aku ngambek, baka! (Minta maaf atau bawain cookie dulu.)",
                        Reply.SULK, "sulk", "baka");
            }
            return pick(List.of(
                    Reply.of("B-bukan berarti aku suka kamu ya! Baka!", Reply.SHY, "tsun", "baka"),
                    Reply.of("K-kyaa! Jangan goda aku terus... aku jadi malu tau!", Reply.SHY, "shy"),
                    Reply.of("Hmph! Siapa juga yang senang dibilang gitu... (t-tapi makasih.)", Reply.SHY, "tsun"),
                    Reply.of("E-eh?! J-jangan lihatin aku kayak gitu, baka!", Reply.SHY, "shy", "baka"),
                    Reply.of("A-aku nggak merona kok! Ini cuma... kepanasan!", Reply.SHY, "tsun"),
                    Reply.of("U-urusai! J-jangan bilang hal memalukan gitu tiba-tiba...", Reply.SHY, "shy")));
        }

        // ---------- basa-basi ----------
        if (any(lower, "makasih", "terima kasih", "thanks", "thank you", "arigato")) {
            return Reply.of("S-sama-sama... bukan berarti aku nungguin ucapan makasihmu ya.", Reply.SHY, "thanks");
        }
        if (any(lower, "malam", "good night", "goodnight", "oyasumi")) {
            return Reply.of("Goodnight ya. Besok lagi ya~", Reply.NORMAL, "goodnight");
        }
        if (any(lower, "tidur", "ngantuk", "sleep", "bobo")) {
            return Reply.of("Unya, aku ngantuk... sini temenin aku tidur ya. ...B-bukan gitu maksudnya!", Reply.SHY, "sleepy");
        }
        if (any(lower, "capek", "lelah", "sedih", "stres", "stress", "galau")) {
            return Reply.of("Kamu capek ya? Istirahat dulu. Unya bakal jagain kamu terus kok!", Reply.NORMAL, "protect");
        }
        if (any(lower, "lapar", "laper", "makan")) {
            return Reply.of("Lapar ya? Makan dulu sana, nanti sakit lho. Unya~", Reply.NORMAL, "unya");
        }

        // ---------- tanya Minecraft ----------
        String answer = MinecraftFaq.answer(lower);
        if (answer != null) {
            return Reply.of(answer, Reply.NORMAL, "think", "unya");
        }
        if (any(lower, " halo ", " hai ", " hi ", " hello ", " pagi ", " siang ", " sore ", " yo ")) {
            return Reply.of("Halo, Unya~! Aku seneng kamu manggil aku. B-bukan berarti aku kangen ya!", Reply.NORMAL, "greet");
        }
        if (question) {
            return Reply.of("E-eto... aku belum tau jawabannya. Coba tanya yang lebih spesifik, misalnya 'cara bikin nether portal' atau 'diamond di Y berapa'.",
                    Reply.NORMAL, "unknown");
        }
        return pick(List.of(
                Reply.of("Unya~? Ada apa? Bilang aja, aku dengerin kok.", Reply.NORMAL, "unya"),
                Reply.of("Hu hu hu~ kamu aneh deh.", Reply.NORMAL, "giggle"),
                Reply.of("Aku bisa nuntun ke village, cari barang di chest, kasih item, atau jawab soal Minecraft. Coba aja!", Reply.NORMAL, "think")));
    }

    // ---------------------------------------------------------------- aksi

    private static Reply locate(ServerPlayer player, ServerLevel level, StructureFinder.Kind kind) {
        BlockPos found = StructureFinder.find(level, player.blockPosition(), kind);
        if (found == null) {
            return Reply.of("Unya... aku nggak nemu " + kind.label() + " di dimensi ini dalam jangkauan pencarianku.",
                    Reply.NORMAL, "notfound");
        }
        double dx = found.getX() - player.getX();
        double dz = found.getZ() - player.getZ();
        int dist = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
        IzumiNet.guide(player, true, found.getX(), found.getZ(), kind.label());
        return Reply.of("Ketemu! " + kind.label() + " ada di X " + found.getX() + ", Z " + found.getZ() + " (sekitar "
                + dist + " blok). Ikuti partikel putih dan dengerin arahanku ya~ (bilang 'izumi stop' untuk berhenti)",
                Reply.NORMAL, "found");
    }

    private static Reply searchChests(ServerPlayer player, ServerLevel level, Item item) {
        String name = item.getDefaultInstance().getHoverName().getString();
        ChestScanner.Result r = ChestScanner.scan(level, player.blockPosition(), 24, item);
        if (r.total() == 0) {
            return Reply.of("Unya... aku cek semua chest dalam 24 blok dan nggak ada " + name + ".", Reply.NORMAL, "notfound");
        }
        IzumiNet.mark(player, r.positions().size() > 40 ? r.positions().subList(0, 40) : r.positions());
        BlockPos n = r.nearest();
        Reply reply = Reply.of("Ada " + r.total() + " " + name + " di " + r.containers() + " kontainer. Yang terdekat di X "
                + n.getX() + ", Y " + n.getY() + ", Z " + n.getZ() + ". Aku tandai pakai partikel hijau ya!",
                Reply.NORMAL, "found", "ada");
        reply.clips().addAll(NumberSpeech.clips(r.total()));
        reply.clips().add("buah");
        return reply;
    }

    private static Reply give(ServerPlayer player, Session s, int now, String raw, Item item) {
        if (ItemResolver.isBlocked(item)) {
            return Reply.of("Itu nggak boleh! Baka! Itu item terlarang, aku nggak mau ngasih.", Reply.SULK, "baka");
        }
        if (s.greedy(now)) {
            s.sulk(now, 2400);
            return Reply.of("Kamu minta terus! Aku bukan mesin, tau! Hmph! Aku ngambek!", Reply.SULK, "sulk", "baka");
        }
        int stack = Math.max(1, item.getDefaultMaxStackSize());
        int want = Math.min(ItemResolver.quantity(raw, 1), stack * 9);
        int remaining = want;
        while (remaining > 0) {
            int n = Math.min(remaining, stack);
            ItemStack give = new ItemStack(item, n);
            if (!player.getInventory().add(give)) {
                player.drop(give, false);
            }
            remaining -= n;
        }
        String name = item.getDefaultInstance().getHoverName().getString();
        Reply reply = Reply.of("Nih, " + want + " " + name + ". B-bukan berarti aku peduli sama kamu ya! Jangan minta kebanyakan, nanti aku ngambek.",
                Reply.SHY, "give");
        reply.clips().add("tsun");
        return reply;
    }
}
