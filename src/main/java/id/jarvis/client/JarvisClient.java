package id.jarvis.client;

import com.mojang.text2speech.Narrator;
import id.jarvis.Actions;
import id.jarvis.JarvisMod;
import id.jarvis.Ucapan;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;

/** Sisi pemain: balasan suara dan dynamic island. */
public class JarvisClient implements ClientModInitializer {
    private static Narrator narrator;

    @Override
    public void onInitializeClient() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("jarvis", "island"), Island::render);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            String text = message.getString();
            if (overlay || !text.startsWith(Actions.AWALAN)) return;
            String isi = text.substring(Actions.AWALAN.length());
            Island.show(isi);
            String ucapan = Ucapan.rapikan(isi);
            if (ucapan != null && JarvisMod.config.balasSuara) speak(ucapan);
        });
    }

    /** Suara dari text-to-speech bawaan sistem operasi (yang dipakai Narator Minecraft) */
    private static void speak(String text) {
        try {
            if (narrator == null) narrator = Narrator.getNarrator();
            if (narrator.active()) narrator.say(text, true, 1.0F);
            else System.err.println("[Jarvis] Text-to-speech sistem tidak tersedia.");
        } catch (Throwable e) {
            System.err.println("[Jarvis] suara: " + e);
        }
    }
}
