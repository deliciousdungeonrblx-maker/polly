package com.polly;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

import java.util.UUID;

public final class PollyEvents {

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent e) {
        PollyStore.load(e.getServer());
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent e) {
        PollyStore.save();
        PollyAudio.clear();
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        PollyAudio.drop(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent e) {
        PollyCommands.register(e.getDispatcher());
    }

    // chat still shows up normally, tts is on top of it
    @SubscribeEvent
    public void onChat(ServerChatEvent e) {
        ServerPlayer player = e.getPlayer();
        PollyStore.Entry settings = PollyStore.get(player.getUUID());
        if (!settings.enabled) return;

        String text = TextCleaner.clean(e.getRawText(), PollyConfig.maxChars());
        if (text.isEmpty()) return;

        speak(player.getServer(), player.getUUID(), text, settings);
    }

    /** synth off-thread, then hop back to the server thread to play it */
    public static void speak(MinecraftServer server, UUID id, String text, PollyStore.Entry settings) {
        if (server == null) return;
        TtsEngine.speak(text, Voice.byId(settings.voice), settings.pitch).whenComplete((audio, err) -> {
            if (err != null) {
                Polly.LOGGER.warn("polly: tts failed for '{}': {}", text, err.toString());
                return;
            }
            server.execute(() -> PollyAudio.enqueue(server, id, audio));
        });
    }
}
