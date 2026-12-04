package com.polly;

import java.util.Locale;

/** the 3 voice presets. numbers are sam params (speed, pitch, mouth, throat). tune by ear */
public enum Voice {
    FEM(74, 42, 140, 150),
    MASC(74, 86, 105, 100),
    NEUTRAL(72, 64, 128, 128);

    public final int speed, pitch, mouth, throat;

    Voice(int speed, int pitch, int mouth, int throat) {
        this.speed = speed;
        this.pitch = pitch;
        this.mouth = mouth;
        this.throat = throat;
    }

    /** sam pitch is a period, so smaller number = higher voice. offset flips that: +30 = higher */
    public int samPitch(int offset) {
        return Math.max(8, Math.min(160, pitch - offset));
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Voice byId(String id) {
        if (id != null) {
            for (Voice v : values()) {
                if (v.id().equals(id.toLowerCase(Locale.ROOT))) return v;
            }
        }
        return NEUTRAL;
    }
}
