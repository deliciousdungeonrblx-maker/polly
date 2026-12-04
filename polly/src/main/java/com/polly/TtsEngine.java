package com.polly;

import com.github.thething.zam.synthesizer.SpeechSynthesizer;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** runs sam on its own thread so the server tick never waits on it */
public final class TtsEngine {
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "polly-tts");
        t.setDaemon(true);
        return t;
    });

    // only ever touched from the polly-tts thread
    private static SpeechSynthesizer synth;

    private TtsEngine() {}

    /** completes with 48k/16-bit audio, or fails if sam choked on the text */
    public static CompletableFuture<short[]> speak(String text, Voice voice, int pitchOffset) {
        return CompletableFuture.supplyAsync(() -> {
            if (synth == null) synth = SpeechSynthesizer.newInstance();
            byte[] raw = synth.generateAudio(text, voice.speed, voice.samPitch(pitchOffset), voice.mouth, voice.throat, false);
            return AudioConvert.toVoicechat(raw, SpeechSynthesizer.SAMPLE_RATE);
        }, EXEC);
    }
}
