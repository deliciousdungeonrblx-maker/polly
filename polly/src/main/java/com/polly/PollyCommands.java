package com.polly;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class PollyCommands {
    private PollyCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        // no permission check on purpose, everyone can use /tts
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("tts");

        LiteralArgumentBuilder<CommandSourceStack> enable = Commands.literal("enable")
                .executes(c -> enable(c.getSource(), null));
        for (Voice v : Voice.values()) {
            enable.then(Commands.literal(v.id()).executes(c -> enable(c.getSource(), v)));
        }
        root.then(enable);

        root.then(Commands.literal("disable").executes(c -> disable(c.getSource())));

        root.then(Commands.literal("pitch")
                .then(Commands.argument("value", IntegerArgumentType.integer(-30, 30))
                        .executes(c -> pitch(c.getSource(), IntegerArgumentType.getInteger(c, "value")))));

        root.then(Commands.literal("mute")
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(c -> mute(c.getSource(), EntityArgument.getPlayer(c, "player"), true))));
        root.then(Commands.literal("unmute")
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(c -> mute(c.getSource(), EntityArgument.getPlayer(c, "player"), false))));

        root.then(Commands.literal("test").executes(c -> test(c.getSource())));
        root.then(Commands.literal("status").executes(c -> status(c.getSource())));

        d.register(root);
    }

    private static int enable(CommandSourceStack src, Voice voice) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        PollyStore.Entry e = PollyStore.get(p.getUUID());
        if (voice != null) e.voice = voice.id();
        e.enabled = true;
        PollyStore.save();
        reply(src, "tts on, voice: " + e.voice + ", pitch: " + e.pitch);
        return 1;
    }

    private static int disable(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        PollyStore.get(p.getUUID()).enabled = false;
        PollyStore.save();
        reply(src, "tts off");
        return 1;
    }

    private static int pitch(CommandSourceStack src, int value) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        PollyStore.get(p.getUUID()).pitch = value;
        PollyStore.save();
        reply(src, "pitch set to " + value + " (higher = higher voice, 0 = normal)");
        return 1;
    }

    private static int mute(CommandSourceStack src, ServerPlayer target, boolean mute) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        if (target.getUUID().equals(p.getUUID())) {
            src.sendFailure(Component.literal("you cant mute yourself, use /tts disable"));
            return 0;
        }
        PollyStore.Entry e = PollyStore.get(p.getUUID());
        String id = target.getUUID().toString();
        String name = target.getGameProfile().getName();
        if (mute) {
            if (!e.muted.contains(id)) e.muted.add(id);
            reply(src, "you wont hear " + name + "'s tts anymore");
        } else {
            e.muted.remove(id);
            reply(src, "you can hear " + name + "'s tts again");
        }
        PollyStore.save();
        return 1;
    }

    // speaks a sample line, works even when tts is off. good for checking audio without chatting
    private static int test(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        PollyStore.Entry e = PollyStore.get(p.getUUID());
        reply(src, "testing...");
        PollyEvents.speak(src.getServer(), p.getUUID(), "Hello. This is Polly. Testing one two three.", e);
        return 1;
    }

    private static int status(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        PollyStore.Entry e = PollyStore.get(p.getUUID());
        reply(src, "tts " + (e.enabled ? "on" : "off") + ", voice: " + e.voice + ", pitch: " + e.pitch
                + ", muted players: " + e.muted.size());
        return 1;
    }

    private static void reply(CommandSourceStack src, String msg) {
        src.sendSuccess(() -> Component.literal("[polly] " + msg), false);
    }
}
