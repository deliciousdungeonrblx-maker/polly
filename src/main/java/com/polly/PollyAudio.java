package com.polly;

import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.audiochannel.AudioPlayer;
import de.maxhenkel.voicechat.api.audiochannel.EntityAudioChannel;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** plays tts through simple voice chat. one line per speaker so messages dont talk over each other */
public final class PollyAudio {
    private static final class Lane {
        final ArrayDeque<short[]> queue = new ArrayDeque<>();
        boolean busy;
        long busyUntil;
    }

    // server thread only
    private static final Map<UUID, Lane> LANES = new HashMap<>();

    private PollyAudio() {}

    /** call on the server thread */
    public static void enqueue(MinecraftServer server, UUID id, short[] audio) {
        if (PollyPlugin.api() == null || audio.length == 0) return;

        int cap = PollyConfig.maxSeconds() * AudioConvert.OUT_RATE;
        if (audio.length > cap) audio = Arrays.copyOf(audio, cap - cap % AudioConvert.FRAME);

        Lane lane = LANES.computeIfAbsent(id, k -> new Lane());
        // if a stop callback never came, dont stay stuck forever
        if (lane.busy && System.currentTimeMillis() > lane.busyUntil) lane.busy = false;
        if (lane.queue.size() >= PollyConfig.maxQueue()) return;

        lane.queue.add(audio);
        if (!lane.busy) playNext(server, id, lane);
    }

    public static void drop(UUID id) {
        LANES.remove(id);
    }

    public static void clear() {
        LANES.clear();
    }

    private static void playNext(MinecraftServer server, UUID id, Lane lane) {
        short[] audio = lane.queue.poll();
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        VoicechatServerApi api = PollyPlugin.api();

        if (audio == null || player == null || api == null) {
            lane.busy = false;
            lane.queue.clear();
            return;
        }

        try {
            EntityAudioChannel channel = api.createEntityAudioChannel(UUID.randomUUID(), api.fromEntity(player));
            if (channel == null) {
                lane.busy = false;
                lane.queue.clear();
                return;
            }
            channel.setDistance((float) PollyConfig.radius());
            // anyone who muted this speaker just doesnt get the audio
            channel.setFilter(p -> !PollyStore.isMuting(p.getUuid(), id));

            OpusEncoder encoder = api.createEncoder();
            AudioPlayer ap = api.createAudioPlayer(channel, encoder, audio);

            lane.busy = true;
            lane.busyUntil = System.currentTimeMillis() + (long) audio.length * 1000L / AudioConvert.OUT_RATE + 4000L;

            ap.setOnStopped(() -> {
                try {
                    encoder.close();
                } catch (Exception ignored) {
                }
                server.execute(() -> playNext(server, id, lane));
            });
            ap.startPlaying();
        } catch (Throwable t) {
            Polly.LOGGER.error("polly: couldnt play tts audio", t);
            lane.busy = false;
            lane.queue.clear();
        }
    }
}
