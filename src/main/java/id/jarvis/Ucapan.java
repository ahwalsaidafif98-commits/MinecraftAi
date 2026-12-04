package id.jarvis;

/** Mengubah pesan chat menjadi kalimat yang enak dibacakan. */
public final class Ucapan {
    private Ucapan() {
    }

    /** Teks penunjuk di atas hotbar menjadi teks island; null kalau bukan pesan penunjuk. */
    public static String arah(String teks) {
        if (teks.startsWith("Turun ") || teks.startsWith("Naik ")) {
            return teks.matches("(Turun|Naik) \\d+ blok \\(ke Y=-?\\d+\\)") ? teks : null;
        }
        if (teks.length() < 2 || "↑↗→↘↓↙←↖".indexOf(teks.charAt(0)) < 0 || !teks.endsWith(" blok")) return null;
        String kata = switch (teks.charAt(0)) {
            case '→', '↘' -> "Kanan";
            case '←', '↙' -> "Kiri";
            case '↓' -> "Putar balik";
            default -> "Lurus";
        };
        int pisah = teks.lastIndexOf(" - ");
        return pisah < 0 ? null : teks.charAt(0) + " " + kata + "  " + teks.substring(pisah + 3);
    }

    /** null berarti tidak perlu dibacakan */
    public static String rapikan(String teks) {
        if (teks.startsWith("Kudengar")) return null;
        return teks.replaceFirst("^Dari arah kamu sekarang: (.*) \\((\\d+) blok lagi\\)\\.$", "$1, $2 blok lagi.")
            .replaceAll("([XYZ])=-", "$1 minus ")
            .replaceAll("([XYZ])=", "$1 ")
            .replaceAll("minecraft:", "")
            .replace('_', ' ')
            .replace("\"", "");
    }
}
