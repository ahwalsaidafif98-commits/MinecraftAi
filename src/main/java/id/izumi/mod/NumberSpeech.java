package id.izumi.mod;

import java.util.ArrayList;
import java.util.List;

/** Mengubah angka menjadi urutan klip suara bahasa Indonesia (mis. 23 -> dua, puluh, tiga). */
public final class NumberSpeech {
    private static final String[] D = {"nol", "satu", "dua", "tiga", "empat", "lima", "enam", "tujuh", "delapan", "sembilan"};

    private NumberSpeech() {}

    public static List<String> clips(int n) {
        List<String> out = new ArrayList<>();
        if (n <= 0) {
            out.add("n_nol");
        } else {
            build(n, out);
        }
        return out;
    }

    private static void build(int n, List<String> o) {
        if (n >= 1000) {
            int k = n / 1000;
            if (k == 1) {
                o.add("n_seribu");
            } else {
                build(k, o);
                o.add("n_ribu");
            }
            n %= 1000;
            if (n == 0) return;
        }
        if (n >= 100) {
            int h = n / 100;
            if (h == 1) {
                o.add("n_seratus");
            } else {
                o.add("n_" + D[h]);
                o.add("n_ratus");
            }
            n %= 100;
            if (n == 0) return;
        }
        if (n >= 20) {
            o.add("n_" + D[n / 10]);
            o.add("n_puluh");
            n %= 10;
            if (n == 0) return;
        } else if (n == 10) {
            o.add("n_sepuluh");
            return;
        } else if (n == 11) {
            o.add("n_sebelas");
            return;
        } else if (n > 11) {
            o.add("n_" + D[n - 10]);
            o.add("n_belas");
            return;
        }
        if (n > 0) {
            o.add("n_" + D[n]);
        }
    }
}
