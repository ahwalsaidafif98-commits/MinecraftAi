package id.jarvis;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

public final class Wav {
    private Wav() {
    }

    /** PCM 16-bit mono menjadi file WAV */
    public static byte[] encode(short[] pcm, int length, int rate) {
        ByteBuffer b = ByteBuffer.allocate(44 + length * 2).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + length * 2);
        b.put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16);
        b.putShort((short) 1).putShort((short) 1).putInt(rate).putInt(rate * 2);
        b.putShort((short) 2).putShort((short) 16);
        b.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(length * 2);
        for (int i = 0; i < length; i++) b.putShort(pcm[i]);
        return b.array();
    }
}
