package id.izumi.mod;

import java.util.List;
import java.util.Locale;

/** Pengetahuan Minecraft Izumi (Java Edition 1.21.x). Tambahkan entri baru di sini. */
public final class MinecraftFaq {
    private record Entry(String[] keys, String answer) {}

    private static String[] k(String... s) {
        return s;
    }

    private static final List<Entry> ENTRIES = List.of(
            new Entry(k("nether portal", "portal nether", "masuk nether", "ke nether"),
                    "Portal Nether: bangun bingkai obsidian 4 lebar x 5 tinggi (minimal 10 obsidian, sudut boleh kosong), lalu nyalakan bagian dalamnya pakai flint and steel atau fire charge. Bawa makanan dan blok murah, Nether itu berbahaya!"),
            new Entry(k("obsidian"),
                    "Obsidian terbentuk saat air mengenai lava sumber. Hanya bisa ditambang pakai pickaxe diamond atau netherite, dan lumayan lama."),
            new Entry(k("diamond", "berlian"),
                    "Diamond paling banyak di sekitar Y -59 (dekat dasar dunia, bedrock mulai di -64). Gali tunnel atau tangga, bawa pickaxe besi ke atas, dan hati-hati lava di bawah Y -54. Fortune menambah drop-nya."),
            new Entry(k("netherite", "ancient debris"),
                    "Ancient Debris ada di Nether, paling banyak sekitar Y 15. Lebur jadi netherite scrap; 4 scrap + 4 gold ingot = 1 netherite ingot. Upgrade gear diamond di smithing table pakai netherite upgrade template."),
            new Entry(k("enchant", "enchanting table", "meja enchant"),
                    "Enchanting table: 1 buku, 2 diamond, 4 obsidian. Pasang 15 rak buku di sekelilingnya (beri jarak 1 blok) untuk level 30. Bayarannya lapis lazuli dan level XP."),
            new Entry(k("ender dragon", "naga", "end portal", "ke end", "masuk end"),
                    "Buat eye of ender (blaze powder + ender pearl), temukan stronghold (bilang 'izumi cari stronghold'), isi 12 frame portal. Di End, hancurkan end crystal di menara dulu, baru serang naganya. Bawa busur, blok, dan carved pumpkin di kepala supaya Enderman tidak marah."),
            new Entry(k("stronghold"),
                    "Stronghold bisa dilacak pakai eye of ender (lempar dan ikuti arah terbangnya), atau cukup bilang 'izumi cari stronghold' dan aku antar!"),
            new Entry(k("creeper"),
                    "Creeper meledak kalau terlalu dekat. Pukul lalu mundur, atau serang pakai busur. Kucing membuat creeper menjauh, dan shield bisa mengurangi ledakannya."),
            new Entry(k("villager", "trading", "trade", "dagang"),
                    "Villager butuh jobsite block (mis. lectern untuk librarian) dan tempat tidur. Kalau kamu menyembuhkan zombie villager (potion weakness + golden apple), harga trade jadi lebih murah. Librarian bisa menjual buku Mending!"),
            new Entry(k("beacon"),
                    "Beacon: 5 kaca, 3 obsidian, 1 nether star (dari Wither). Taruh di atas piramida blok besi/emas/diamond/emerald/netherite; makin besar piramidanya (sampai 4 lapis) makin banyak efeknya."),
            new Entry(k("elytra"),
                    "Elytra ada di End Ship di dalam End City (di item frame). Perbaiki pakai phantom membrane di anvil. Lompat lalu tekan jump lagi untuk terbang, dan pakai firework rocket untuk dorongan."),
            new Entry(k("wither"),
                    "Wither: susun 4 soul sand atau soul soil berbentuk T, lalu taruh 3 wither skeleton skull di atasnya. Siapkan arena terbuka dan armor kuat. Dropnya nether star."),
            new Entry(k("farm", "tani", "pertanian", "tanam"),
                    "Tanam gandum, wortel, atau kentang di farmland yang berjarak maksimal 4 blok dari air. Bone meal mempercepat pertumbuhannya."),
            new Entry(k("tidur", "bed", "spawn point", "respawn"),
                    "Tidur di bed mengatur titik spawn dan melewatkan malam. Di Nether dan End, bed malah meledak, jadi jangan dicoba."),
            new Entry(k("jinak", "tame", "wolf", "serigala", "kucing", "kuda"),
                    "Serigala dijinakkan dengan tulang. Kucing dengan ikan mentah (cod atau salmon). Kuda: naiki berkali-kali sampai jinak, lalu pasang pelana."),
            new Entry(k("ancient city", "warden", "deep dark"),
                    "Ancient City ada di biome Deep Dark sekitar Y -51. Jalan sambil jongkok, jangan injak sculk sensor, dan pakai wool untuk meredam getaran. Kalau Warden datang, kabur!"),
            new Entry(k("trial chamber", "trial key", "vault"),
                    "Trial Chambers adalah struktur bawah tanah dengan trial spawner. Kalahkan mob-nya untuk dapat trial key, lalu buka vault untuk loot. Ada versi ominous dengan hadiah lebih bagus."),
            new Entry(k("mending"),
                    "Mending bisa didapat dari trade librarian, loot chest, atau memancing. Ia memperbaiki item memakai XP yang kamu ambil."),
            new Entry(k("koordinat", "coordinates", "posisi"),
                    "Tekan F3 (Java Edition) untuk melihat koordinat X, Y, Z kamu."),
            new Entry(k("mulai", "awal", "pemula", "pertama kali"),
                    "Awal bermain: pukul pohon, buat crafting table, lalu wooden pickaxe. Tambang batu untuk stone pickaxe, cari makanan, dan bangun tempat berlindung sebelum malam datang."),
            new Entry(k("fortune", "silk touch"),
                    "Silk Touch mengambil blok utuh (mis. ore atau kaca). Fortune menambah jumlah drop dari ore. Keduanya tidak bisa dipasang bersamaan di satu pickaxe."),
            new Entry(k("piglin", "barter"),
                    "Piglin mau barter pakai gold ingot. Pakai minimal satu bagian armor emas supaya mereka tidak menyerang kamu."),
            new Entry(k("redstone"),
                    "Dasar redstone: sumber sinyal (lever atau tombol), kabel (dust), lalu output (piston, lampu). Repeater menguatkan dan menunda sinyal, comparator membaca isi kontainer. Ore redstone banyak di dekat dasar dunia."),
            new Entry(k("totem"),
                    "Totem of Undying didapat dari Evoker (raid atau mansion). Pegang di tangan supaya kamu selamat dari kematian satu kali."),
            new Entry(k("raid", "bad omen"),
                    "Bunuh kapten pillager (outpost) untuk dapat Bad Omen, lalu masuk desa untuk memicu raid. Menang raid memberi efek Hero of the Village."));

    private MinecraftFaq() {}

    /** Jawaban terbaik (kata kunci terpanjang menang), atau null jika Izumi belum tahu. */
    public static String answer(String text) {
        String t = " " + text.toLowerCase(Locale.ROOT) + " ";
        Entry best = null;
        int bestLen = 0;
        for (Entry e : ENTRIES) {
            for (String key : e.keys()) {
                if (t.contains(key) && key.length() > bestLen) {
                    best = e;
                    bestLen = key.length();
                }
            }
        }
        return best == null ? null : best.answer();
    }
}
