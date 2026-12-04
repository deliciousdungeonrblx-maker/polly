package com.polly;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(Polly.MOD_ID)
public class Polly {
    public static final String MOD_ID = "polly";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Polly(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, PollyConfig.SPEC);
        NeoForge.EVENT_BUS.register(new PollyEvents());
    }
}
