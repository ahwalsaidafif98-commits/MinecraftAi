package id.izumi.mod;

import java.util.ArrayDeque;

/** Suasana hati Izumi terhadap satu pemain (tidak disimpan ke disk). */
final class Session {
    int sulkUntil = -1;
    int teaseCount = 0;
    int lastTease = -100000;
    int unsure = 0;
    private final ArrayDeque<Integer> requests = new ArrayDeque<>();

    boolean sulking(int now) {
        return now < sulkUntil;
    }

    void sulk(int now, int ticks) {
        sulkUntil = now + ticks;
        teaseCount = 0;
    }

    /** Catat permintaan item; true jika terlalu sering (5x dalam 2 menit). */
    boolean greedy(int now) {
        requests.addLast(now);
        while (!requests.isEmpty() && now - requests.peekFirst() > 2400) {
            requests.pollFirst();
        }
        return requests.size() >= 5;
    }
}
