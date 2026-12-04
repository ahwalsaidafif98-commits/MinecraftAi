package id.jarvis;

import java.io.File;
import java.io.IOException;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;

/** Membaca file WAV menjadi PCM 48 kHz mono untuk Simple Voice Chat. */
public final class Audio {
    private static final int RATE = 48000;
    private static final int MAKS_DETIK = 360;

    private Audio() {
    }

    public static short[] baca(File file) throws IOException, UnsupportedAudioFileException {
        try (AudioInputStream asli = AudioSystem.getAudioInputStream(file)) {
            AudioFormat f = asli.getFormat();
            int kanal = f.getChannels();
            AudioFormat pcm = new AudioFormat(f.getSampleRate(), 16, kanal, true, false);
            try (AudioInputStream in = AudioSystem.getAudioInputStream(pcm, asli)) {
                byte[] data = in.readNBytes((int) f.getSampleRate() * MAKS_DETIK * kanal * 2);
                int frame = data.length / (kanal * 2);
                short[] mono = new short[frame];
                for (int i = 0; i < frame; i++) {
                    int jumlah = 0;
                    for (int k = 0; k < kanal; k++) {
                        int o = (i * kanal + k) * 2;
                        jumlah += (short) ((data[o] & 0xFF) | (data[o + 1] << 8));
                    }
                    mono[i] = (short) (jumlah / kanal);
                }
                return ubahRate(mono, f.getSampleRate());
            }
        }
    }

    private static short[] ubahRate(short[] in, float dari) {
        if (dari == RATE || in.length == 0) return in;
        short[] out = new short[(int) (in.length * (double) RATE / dari)];
        for (int i = 0; i < out.length; i++) {
            double p = i * (double) dari / RATE;
            int a = Math.min((int) p, in.length - 1);
            int b = Math.min(a + 1, in.length - 1);
            out[i] = (short) (in[a] + (in[b] - in[a]) * (p - a));
        }
        return out;
    }
}
