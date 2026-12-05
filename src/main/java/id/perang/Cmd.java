package id.perang;

import net.minecraft.server.MinecraftServer;

/** Menjalankan perintah vanilla dari server (tanpa pesan di chat). */
final class Cmd {
    static boolean verbose;   // dipakai tes otomatis supaya pesan error perintah terlihat

    static void run(MinecraftServer server, String command) {
        var source = server.createCommandSourceStack();
        if (verbose) System.out.println("PERINTAH " + command);
        server.getCommands().performPrefixedCommand(verbose ? source : source.withSuppressedOutput(), command);
    }
}
