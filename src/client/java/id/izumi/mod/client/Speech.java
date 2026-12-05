package id.izumi.mod.client;

import java.util.ArrayDeque;

import id.izumi.mod.IzumiNet;
import id.izumi.mod.IzumiSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;

/** Antrean bicara Izumi di sisi client: memutar klip suara berurutan dan menyimpan state animasi island. */
final class Speech {
    static String text = "";
    static int emotion = 0;
    /** Sisa tick island tetap tampil. */
    static int hold = 0;
    /** Sisa tick klip yang sedang diputar (>0 = sedang bicara -> gelombang aktif). */
    static int voiceLeft = 0;

    private static final ArrayDeque<String> QUEUE = new ArrayDeque<>();
    private static int gap = 0;

    private Speech() {}

    static boolean speaking() {
        return voiceLeft > 0;
    }

    static void onServer(IzumiNet.SpeakPayload p) {
        say(p.text(), p.emotion(), p.clips().toArray(new String[0]), true);
    }

    static void say(String message, int emo, String[] clips, boolean toChat) {
        text = message;
        emotion = emo;
        QUEUE.clear();
        int total = 0;
        for (String c : clips) {
            QUEUE.add(c);
            SoundEvent e = IzumiSounds.byName(c);
            total += (e == null ? 0 : IzumiSounds.ticksOf(e)) + 2;
        }
        gap = 0;
        hold = Math.max(total, 50 + message.length() * 3) + 40;
        Minecraft mc = Minecraft.getInstance();
        if (toChat && mc.gui != null) {
            mc.gui.getChat().addMessage(Component.literal("<Izumi> " + message).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    static void tick(Minecraft mc) {
        if (hold > 0) {
            hold--;
        }
        if (voiceLeft > 0) {
            voiceLeft--;
        }
        if (gap > 0) {
            gap--;
            return;
        }
        String next = QUEUE.poll();
        if (next == null) {
            return;
        }
        SoundEvent e = IzumiSounds.byName(next);
        if (e == null) {
            return;
        }
        mc.getSoundManager().play(SimpleSoundInstance.forUI(e, 1.0F));
        voiceLeft = IzumiSounds.ticksOf(e);
        gap = voiceLeft + 2;
    }
}
