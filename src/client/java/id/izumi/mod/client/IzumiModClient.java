package id.izumi.mod.client;

import id.izumi.mod.IzumiMod;
import id.izumi.mod.IzumiNet;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;

public class IzumiModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(IzumiNet.SpeakPayload.TYPE,
                (payload, context) -> context.client().execute(() -> Speech.onServer(payload)));
        ClientPlayNetworking.registerGlobalReceiver(IzumiNet.GuidePayload.TYPE,
                (payload, context) -> context.client().execute(
                        () -> Guide.set(payload.active(), payload.x(), payload.z(), payload.label())));
        ClientPlayNetworking.registerGlobalReceiver(IzumiNet.MarkPayload.TYPE,
                (payload, context) -> context.client().execute(() -> Guide.mark(payload.positions())));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Speech.tick(client);
            Guide.tick(client);
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(IzumiMod.MOD_ID, "island"), IzumiIsland::render);
    }
}
