package id.jarvis;

import java.util.Arrays;
import java.util.Collection;

/** Mencari nama yang paling mirip untuk salah ketik atau nama yang setengah ingat. */
public final class Saran {
    private Saran() {
    }

    /** Kandidat terdekat, atau null kalau tidak ada yang cukup mirip. */
    public static String terdekat(String ketikan, Collection<String> kandidat) {
        String q = polos(ketikan);
        if (q.length() < 3) return null;
        String terbaik = null;
        int skorTerbaik = Integer.MAX_VALUE;
        for (String k : kandidat) {
            String p = polos(k);
            int jarak = jarak(q, p);
            int skor;
            if (jarak <= Math.max(1, q.length() / 4)) {
                skor = jarak * 100; // salah ketik
            } else if (urut(ketikan).equals(urut(k))) {
                skor = 150; // urutan kata terbalik: "sword diamond"
            } else if (q.length() >= 5 && p.startsWith(q)) {
                skor = 200 + p.length() - q.length(); // belum lengkap: "netherite pick"
            } else if (jarak <= q.length() / 3) {
                skor = 300 + jarak;
            } else {
                continue;
            }
            if (skor < skorTerbaik || (skor == skorTerbaik && k.compareTo(terbaik) < 0)) {
                terbaik = k;
                skorTerbaik = skor;
            }
        }
        return terbaik;
    }

    private static String polos(String s) {
        return s.toLowerCase().replaceAll("[_ ]", "");
    }

    private static String urut(String s) {
        String[] kata = s.toLowerCase().split("[_ ]+");
        Arrays.sort(kata);
        return String.join(" ", kata);
    }

    /** Levenshtein, huruf yang tertukar dihitung satu kesalahan */
    private static int jarak(String a, String b) {
        int[][] d = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) d[i][0] = i;
        for (int j = 0; j <= b.length(); j++) d[0][j] = j;
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int beda = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                d[i][j] = Math.min(Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1), d[i - 1][j - 1] + beda);
                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1)) {
                    d[i][j] = Math.min(d[i][j], d[i - 2][j - 2] + 1);
                }
            }
        }
        return d[a.length()][b.length()];
    }
}
