package id.jarvis;

import net.minecraft.server.level.ServerPlayer;

/** Sesuatu yang diberikan setelah syarat terpenuhi. */
public interface Hadiah {
    String nama();

    /** Alasan belum bisa diberikan, atau null kalau bisa. Dicek sebelum syarat diambil. */
    default String halangan(ServerPlayer player) {
        return null;
    }

    void beri(ServerPlayer player);
}
