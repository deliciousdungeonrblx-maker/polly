package com.polly;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class PollyConfig {
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.IntValue RADIUS;
    private static final ModConfigSpec.IntValue MAX_CHARS;
    private static final ModConfigSpec.IntValue MAX_SECONDS;
    private static final ModConfigSpec.IntValue MAX_QUEUE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        RADIUS = b.comment("how far (in blocks) other players can hear someone's tts")
                .defineInRange("radius", 64, 8, 512);
        MAX_CHARS = b.comment("longest message that gets spoken, the rest is cut off")
                .defineInRange("maxChars", 150, 10, 400);
        MAX_SECONDS = b.comment("longest a single spoken message can be, in seconds")
                .defineInRange("maxSeconds", 15, 2, 60);
        MAX_QUEUE = b.comment("how many messages per player can wait their turn, extra ones are dropped")
                .defineInRange("maxQueue", 3, 1, 20);
        SPEC = b.build();
    }

    private PollyConfig() {}

    // config might not be loaded yet very early, so fall back to defaults
    public static int radius() { return safe(RADIUS, 64); }
    public static int maxChars() { return safe(MAX_CHARS, 150); }
    public static int maxSeconds() { return safe(MAX_SECONDS, 15); }
    public static int maxQueue() { return safe(MAX_QUEUE, 3); }

    private static int safe(ModConfigSpec.IntValue v, int def) {
        try {
            return v.get();
        } catch (IllegalStateException e) {
            return def;
        }
    }
}
