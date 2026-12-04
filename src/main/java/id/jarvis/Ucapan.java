package id.jarvis;

/** Mengubah pesan chat menjadi kalimat yang enak dibacakan. */
public final class Ucapan {
    private Ucapan() {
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
