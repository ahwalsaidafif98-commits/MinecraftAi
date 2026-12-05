package id.izumi.mod;

import java.util.ArrayList;
import java.util.List;

/** Satu ucapan Izumi: teks (tampil di island + chat), ekspresi, dan daftar klip suara berurutan. */
public record Reply(String text, int emotion, List<String> clips) {
    public static final int NORMAL = 0;
    public static final int SHY = 1;
    public static final int SULK = 2;

    public static Reply of(String text, int emotion, String... clips) {
        return new Reply(text, emotion, new ArrayList<>(List.of(clips)));
    }
}
