package id.jarvis.client;

import com.mojang.text2speech.Narrator;
import id.jarvis.Actions;
import id.jarvis.JarvisMod;
import id.jarvis.Ucapan;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

/** Sisi pemain: balasan suara dan dynamic island. */
public class JarvisClient implements ClientModInitializer {
    private static Narrator narrator;

    @Override
    public void onInitializeClient() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("jarvis", "island"), Island::render);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("jarvis", "info"), Hud::render);
        ClientTickEvents.END_CLIENT_TICK.register(Efek::tick);
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> pemain) helper.register(new Cosmetic(pemain));
        });
        // pesan penunjuk di atas hotbar dipindahkan ke dynamic island
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            String arah = overlay ? Ucapan.arah(message.getString()) : null;
            if (arah == null || !JarvisMod.config.dynamicIsland) return true;
            Island.navigasi(arah);
            return false;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            String text = message.getString();
            if (overlay || !text.startsWith(Actions.AWALAN)) return;
            String isi = text.substring(Actions.AWALAN.length());
            // pesan penunjuk jalan dan progres cukup di chat: tanpa suara, tanpa island
            if (isi.startsWith("Progres:")) return;
            boolean arahan = isi.startsWith("Dari arah kamu") || isi.startsWith("Kamu sudah di titik");
            // arahan selalu tampil di island; dibacakan hanya kalau diizinkan
            boolean bisu = arahan && !JarvisMod.config.bacaArahan;
            if (isi.equals(Actions.SUARA_MATI) || isi.equals(Actions.SUARA_NYALA)) {
                JarvisMod.config.balasSuara = isi.equals(Actions.SUARA_NYALA);
                JarvisMod.config.save(FabricLoader.getInstance().getConfigDir().resolve("jarvis.json"));
                if (narrator != null && !JarvisMod.config.balasSuara) narrator.clear();
            }
            Island.show(isi);
            String ucapan = Ucapan.rapikan(isi);
            if (ucapan != null && !bisu && JarvisMod.config.balasSuara) speak(ucapan);
        });
    }

    /** Suara dari text-to-speech bawaan sistem operasi (yang dipakai Narator Minecraft) */
    private static void speak(String text) {
        try {
            if (narrator == null) narrator = Narrator.getNarrator();
            if (narrator.active()) narrator.say(text, true, Math.max(0F, Math.min(1F, JarvisMod.config.volumeSuara)));
            else System.err.println("[Jarvis] Text-to-speech sistem tidak tersedia.");
        } catch (Throwable e) {
            System.err.println("[Jarvis] suara: " + e);
        }
    }
}
