package com.polly;

import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;

@ForgeVoicechatPlugin
public class PollyPlugin implements VoicechatPlugin {
    private static volatile VoicechatServerApi api;

    /** null until simple voice chat's server is up */
    public static VoicechatServerApi api() {
        return api;
    }

    @Override
    public String getPluginId() {
        return Polly.MOD_ID;
    }

    @Override
    public void initialize(VoicechatApi voicechatApi) {
        Polly.LOGGER.info("polly voicechat plugin loaded");
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(VoicechatServerStartedEvent.class, e -> api = e.getVoicechat());
    }
}
