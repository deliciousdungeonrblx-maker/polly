package com.polly;

/** sam gives unsigned 8-bit @ 22050hz, voicechat wants signed 16-bit @ 48000hz */
public final class AudioConvert {
    public static final int OUT_RATE = 48000;
    public static final int FRAME = 960; // 20ms @ 48k

    private AudioConvert() {}

    public static short[] toVoicechat(byte[] in, int inRate) {
        if (in.length == 0) return new short[0];

        int outLen = (int) ((long) in.length * OUT_RATE / inRate);
        int tail = OUT_RATE / 5; // 200ms of silence at the end so it doesnt get clipped
        int total = outLen + tail;
        total += (FRAME - total % FRAME) % FRAME; // pad to whole frames

        short[] out = new short[total];
        double step = (double) inRate / OUT_RATE;
        int fade = OUT_RATE / 200; // 5ms fade in/out, kills clicks

        for (int i = 0; i < outLen; i++) {
            double pos = i * step;
            int a = (int) pos;
            int b = Math.min(a + 1, in.length - 1);
            double frac = pos - a;
            double sa = (in[a] & 0xFF) - 128;
            double sb = (in[b] & 0xFF) - 128;
            double v = (sa + (sb - sa) * frac) * 256.0 * 0.85; // 0.85 = headroom

            if (i < fade) v *= (double) i / fade;
            else if (i > outLen - fade) v *= (double) (outLen - i) / fade;

            out[i] = (short) Math.max(-32768, Math.min(32767, Math.round(v)));
        }
        return out;
    }
}
