package id.izumi.mod;

import com.mojang.brigadier.arguments.StringArgumentType;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.Commands;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public class IzumiMod implements ModInitializer {
    public static final String MOD_ID = "izumi";

    @Override
    public void onInitialize() {
        IzumiSounds.init();
        IzumiNet.register();

        // Cara 1: tulis "izumi ..." di chat biasa (mis. "izumi cari village").
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            String text = message.signedContent();
            if (text == null || !text.toLowerCase(java.util.Locale.ROOT).contains("izumi")) {
                return;
            }
            MinecraftServer server = sender.level().getServer();
            if (server != null) {
                server.execute(() -> IzumiBrain.handle(sender, text));
            }
        });

        // Cara 2: /izumi <pesan>
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("izumi")
                        .executes(ctx -> {
                            IzumiBrain.handle(ctx.getSource().getPlayerOrException(), "halo");
                            return 1;
                        })
                        .then(Commands.argument("pesan", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    IzumiBrain.handle(p, StringArgumentType.getString(ctx, "pesan"));
                                    return 1;
                                }))));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> server.execute(() ->
                IzumiNet.speak(handler.getPlayer(), Reply.of(
                        "Halo, aku Izumi! Panggil aku dengan /izumi <pesan> atau tulis 'izumi ...' di chat. B-bukan berarti aku nungguin kamu ya!",
                        Reply.NORMAL, "greet"))));

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> IzumiBrain.forget(handler.getPlayer().getUUID()));
    }
}
