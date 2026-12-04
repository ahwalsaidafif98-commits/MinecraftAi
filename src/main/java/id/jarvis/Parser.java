package id.jarvis;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pemahaman perintah sederhana tanpa internet. Juga dipakai untuk setuju/selesai/batal. */
public final class Parser {
    private static final Map<String, String> ALIAS = new LinkedHashMap<>();
    static {
        // frasa panjang harus di atas frasa pendek
        String[][] a = {
            {"hutan sakura", "cherry_grove"}, {"hutan jamur", "mushroom_fields"}, {"hutan rimba", "jungle"},
            {"kuil gurun", "desert_pyramid"}, {"piramida", "desert_pyramid"}, {"kuil hutan", "jungle_pyramid"},
            {"kuil laut", "monument"}, {"desa", "village"}, {"benteng nether", "fortress"},
            {"kota kuno", "ancient_city"}, {"rumah penyihir", "swamp_hut"}, {"kapal karam", "shipwreck"},
            {"gurun", "desert"}, {"hutan", "forest"}, {"rawa", "swamp"}, {"salju", "snowy_plains"},
            {"padang rumput", "plains"}, {"laut", "ocean"},
            {"berlian", "diamond"}, {"batang besi", "iron_ingot"}, {"besi", "iron_ingot"},
            {"batang emas", "gold_ingot"}, {"emas", "gold_ingot"}, {"roti", "bread"}, {"obor", "torch"},
            {"batu bara", "coal"}, {"kayu", "oak_log"}, {"daging", "cooked_beef"}
        };
        for (String[] p : a) ALIAS.put(p[0], p[1]);
    }

    private static final Set<String> STRUKTUR = Set.of("village", "desert_pyramid", "jungle_pyramid", "monument",
        "fortress", "ancient_city", "swamp_hut", "shipwreck", "stronghold", "mansion", "bastion_remnant",
        "end_city", "igloo", "pillager_outpost", "mineshaft", "trial_chambers", "trail_ruins", "ruined_portal",
        "buried_treasure", "ocean_ruin", "nether_fossil");

    private static final Pattern RUMAH = Pattern.compile(
        "^(?:tolong )?(?:buat|buatkan|bikin|bikinkan|bangun|bangunkan)(?: saya| aku| kita)? (?:sebuah )?rumah(?: (.+))?$");
    private static final Pattern FARM = Pattern.compile(
        "^(?:tolong )?(?:(?:buat|buatkan|bikin|bikinkan)(?: saya| aku| kita)? )?(?:farm|ladang|kebun|kandang|peternakan)(?: (.+))?$");
    private static final Pattern RESEP = Pattern.compile(
        "^(?:resep|cara (?:craft|crafting|buat|membuat|bikin)) (.+)$");

    private static final Pattern CARI = Pattern.compile(
        "^(?:tolong )?(?:cari|carikan|cariin|temukan)(?: kan)?(?: saya| aku)? (?:(biome|bioma|structure|struktur) )?(.+)$");
    private static final Pattern MINTA = Pattern.compile(
        "^(?:tolong )?(?:minta|kasih|beri|berikan)(?! tahu| tau)(?: saya| aku)? (?:(\\d{1,4}) )?(.+)$");

    private static final Pattern JUMLAH_DEPAN = Pattern.compile(
        "^(?:x ?)?(\\d{1,4}) ?(?:x|buah|biji)? (.+)$");
    private static final Pattern JUMLAH_BELAKANG = Pattern.compile(
        "^(.+?) (?:x ?)?(\\d{1,4}) ?(?:x|buah|biji)?$");

    private Parser() {
    }

    /** Mengembalikan teks setelah nama AI, atau null kalau pesan bukan untuk AI. */
    public static String stripName(String message, String name) {
        Matcher m = Pattern.compile("^\\W*(?:(?:hai|halo|hey|hei|ok|oke)\\W+)?" + Pattern.quote(name) + "\\b\\W*(.*)$",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(message.trim());
        return m.matches() ? m.group(1).trim() : null;
    }

    private static final Pattern AWAL_SUARA = Pattern.compile(
        "^\\W*(?:(?:hai|halo|hallo|hey|hei|eh|ok|oke)\\W+)?(\\p{L}+)\\W*(.*)$",
        Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    /** Seperti stripName, tapi memaklumi salah dengar: jarwis, javis, jervis, "jar vis", dll. */
    public static String stripNameSuara(String ucapan, String nama) {
        String n = nama.toLowerCase(Locale.ROOT);
        String t = ucapan.trim();
        if (n.equals("jarvis")) t = t.replaceFirst("(?i)\\b(jar[ -]vis|charvis|djarvis)\\b", "jarvis");
        if (n.equals("yuki")) t = t.replaceFirst("(?i)\\b(yu[ -]ki|yuky|yukki|yukie|juki|yugi)\\b", "yuki");
        String tepat = stripName(t, nama);
        if (tepat != null) return tepat;
        Matcher m = AWAL_SUARA.matcher(t);
        return m.matches() && n.length() >= 5 && mirip(m.group(1).toLowerCase(Locale.ROOT), n)
            ? m.group(2).trim() : null;
    }

    /** Beda paling banyak satu huruf (ganti, tambah, atau hilang) */
    private static boolean mirip(String a, String b) {
        if (Math.abs(a.length() - b.length()) > 1) return false;
        int i = 0;
        while (i < a.length() && i < b.length() && a.charAt(i) == b.charAt(i)) i++;
        int sa = a.length() - i;
        int sb = b.length() - i;
        if (sa == 0 || sb == 0) return true;
        return a.substring(i + (sa >= sb ? 1 : 0)).equals(b.substring(i + (sb >= sa ? 1 : 0)));
    }

    /** Nama panggilan Indonesia ke id item/biome */
    public static Map<String, String> alias() {
        return java.util.Collections.unmodifiableMap(ALIAS);
    }

    public static boolean terimaKasih(String teks) {
        String t = teks.toLowerCase(Locale.ROOT).replaceAll("[^a-z ]+", " ").replaceAll("\\s+", " ").trim();
        return t.matches("((ok|oke|wah|siap|sip) )?(terima ?kasih|makasih|makasi|trims|thanks|thank you|thx)"
            + "( (banyak|banget|ya|yah|bro|bang|atas bantuannya|sudah bantu|sudah bantuin))*");
    }

    /** "terima kasih jarvis": untuk ucapan terima kasih, nama boleh di belakang. */
    public static String namaDiBelakang(String pesan, String nama, boolean suara) {
        String[] kata = pesan.trim().split("[\\s,.!?]+");
        if (kata.length < 2) return null;
        String akhir = kata[kata.length - 1].toLowerCase(Locale.ROOT);
        String n = nama.toLowerCase(Locale.ROOT);
        if (!akhir.equals(n) && !(suara && n.length() >= 5 && mirip(akhir, n))) return null;
        String sisa = String.join(" ", java.util.Arrays.copyOf(kata, kata.length - 1));
        return terimaKasih(sisa) ? sisa : null;
    }

    public static Intent parse(String text) {
        String t = text.toLowerCase(Locale.ROOT).replaceAll("[.!?,]+", " ").replaceAll("\\s+", " ").trim();
        if (t.matches("(ya|iya|yes|benar|betul)( (itu|benar))?")) return new Intent("ya", "", 0, "");
        if (t.matches("(ya |iya )?(setuju|terima|deal)")) return new Intent("setuju", "", 0, "");
        if (t.matches("(sudah )?(selesai|cek|klaim)")) return new Intent("selesai", "", 0, "");
        if (t.matches("(batal|batalkan|tidak jadi|gak jadi|nggak jadi)")) return new Intent("batal", "", 0, "");

        if (t.matches("(stop|berhenti|matikan)( penunjuk( jalan)?)?")) return new Intent("stop", "", 0, "");

        Matcher m = RUMAH.matcher(t);
        if (m.matches()) {
            String sisa = m.group(1) == null ? "" : m.group(1);
            int ukuran = sisa.contains("kecil") ? 1 : sisa.contains("besar") ? 3 : 2;
            String gaya = sisa.replaceAll("\\b(gaya|bergaya|kecil|sedang|besar|yang|dong|ya)\\b", " ").trim();
            return new Intent("rumah", gaya, ukuran, "");
        }
        m = FARM.matcher(t);
        if (m.matches()) {
            String jenis = m.group(1) == null ? "" : m.group(1).replaceAll("\\b(dong|ya|otomatis)\\b", " ").trim();
            return new Intent("farm", jenis, 0, "");
        }
        m = RESEP.matcher(t);
        if (m.matches()) return new Intent("resep", toId(m.group(1)), 0, "");

        m = CARI.matcher(t);
        if (m.matches()) {
            String id = toId(m.group(2));
            // tanpa kata biome/structure: tebak dari nama
            String jenis = m.group(1) != null ? m.group(1) : STRUKTUR.contains(id) ? "structure" : "biome";
            return new Intent(jenis.startsWith("bio") ? "biome" : "structure", id, 0, "");
        }
        m = MINTA.matcher(t);
        if (m.matches()) {
            int n = m.group(1) == null ? 1 : Integer.parseInt(m.group(1));
            String nama = m.group(2).replaceAll("\\b(dong|ya|tolong)\\b", " ").replaceAll("\\s+", " ").trim();
            if (m.group(1) == null) {
                // jumlah di depan atau belakang: "64x diamond", "diamond 64x", "diamond x64", "diamond 64 buah"
                Matcher depan = JUMLAH_DEPAN.matcher(nama);
                Matcher belakang = JUMLAH_BELAKANG.matcher(nama);
                if (depan.matches()) {
                    n = Integer.parseInt(depan.group(1));
                    nama = depan.group(2);
                } else if (belakang.matches()) {
                    n = Integer.parseInt(belakang.group(2));
                    nama = belakang.group(1);
                }
            }
            return new Intent("item", toId(nama), n, "");
        }
        return null;
    }

    /** AI kadang menganggap "ancient city" sebagai biome deep_dark. Nama bangunan selalu berarti structure. */
    public static Intent koreksi(String command, Intent intent) {
        if (!intent.aksi().equals("biome") && !intent.aksi().equals("structure")) return intent;
        String t = command.toLowerCase(Locale.ROOT).replace('_', ' ');
        if (t.matches("(?s).*\\b(biome|bioma)\\b.*")) return intent;
        String[][] bangunan = {{"ancient city", "ancient_city"}, {"kota kuno", "ancient_city"},
            {"stronghold", "stronghold"}, {"mansion", "mansion"}, {"trial chamber", "trial_chambers"}};
        for (String[] b : bangunan) {
            if (t.contains(b[0])) return new Intent("structure", b[1], 0, intent.jawaban());
        }
        return intent;
    }

    static String toId(String words) {
        String w = words.replaceAll("\\b(terdekat|paling dekat|dong|ya|ini|itu|tolong)\\b", " ")
            .replaceAll("\\s+", " ").trim();
        for (Map.Entry<String, String> e : ALIAS.entrySet()) {
            if (w.equals(e.getKey())) return e.getValue();
        }
        return w.replace(' ', '_');
    }
}
