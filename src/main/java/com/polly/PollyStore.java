package com.polly;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** per-player tts settings, saved as polly.json in the world folder */
public final class PollyStore {
    public static final class Entry {
        public boolean enabled = false;
        public String voice = "neutral";
        public int pitch = 0;
        // uuids of players this player muted. read from the voicechat thread so its copy-on-write
        public List<String> muted = new CopyOnWriteArrayList<>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<Map<String, Entry>>() {}.getType();
    private static final Map<String, Entry> DATA = new ConcurrentHashMap<>();
    private static Path file;

    private PollyStore() {}

    public static synchronized void load(MinecraftServer server) {
        DATA.clear();
        file = server.getWorldPath(LevelResource.ROOT).resolve("polly.json");
        if (!Files.exists(file)) return;
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Map<String, Entry> loaded = GSON.fromJson(r, MAP_TYPE);
            if (loaded != null) {
                for (Map.Entry<String, Entry> e : loaded.entrySet()) {
                    Entry en = e.getValue();
                    if (en == null) continue;
                    en.muted = new CopyOnWriteArrayList<>(en.muted == null ? new ArrayList<>() : en.muted);
                    if (en.voice == null) en.voice = "neutral";
                    DATA.put(e.getKey(), en);
                }
            }
        } catch (Exception ex) {
            Polly.LOGGER.error("polly: couldnt read {}, starting empty", file, ex);
        }
    }

    public static synchronized void save() {
        if (file == null) return;
        try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            GSON.toJson(DATA, MAP_TYPE, w);
        } catch (IOException ex) {
            Polly.LOGGER.error("polly: couldnt save {}", file, ex);
        }
    }

    public static Entry get(UUID id) {
        return DATA.computeIfAbsent(id.toString(), k -> new Entry());
    }

    /** true if listener muted speaker. called from the voicechat thread */
    public static boolean isMuting(UUID listener, UUID speaker) {
        Entry e = DATA.get(listener.toString());
        return e != null && e.muted.contains(speaker.toString());
    }
}
