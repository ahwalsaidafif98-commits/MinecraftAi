package id.perang;

import net.minecraft.server.MinecraftServer;

/** Menjalankan perintah vanilla dari server (tanpa pesan di chat). */
final class Cmd {
    static void run(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(
            server.createCommandSourceStack().withSuppressedOutput(), command);
    }
}
