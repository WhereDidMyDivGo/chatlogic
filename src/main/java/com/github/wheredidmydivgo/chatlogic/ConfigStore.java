package com.github.wheredidmydivgo.chatlogic;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ConfigStore {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("chatlogic.json");

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .registerTypeAdapter(ChatLogicConfig.class, new ChatLogicConfig.Adapter())
            .create();

    public static ChatLogicConfig CONFIG = new ChatLogicConfig();

    private ConfigStore() {}

    public static Path getFilePath() {
        return FILE;
    }

    public static void load() {
        if (!Files.exists(FILE)) {
            save();
            return;
        }
        try {
            String json = Files.readString(FILE, StandardCharsets.UTF_8);
            JsonElement source = JsonParser.parseString(json);
            boolean migrated = source.isJsonObject()
                    && !source.getAsJsonObject().has("triggers")
                    && source.getAsJsonObject().has("rules");
            ChatLogicConfig loaded = GSON.fromJson(json, ChatLogicConfig.class);
            if (loaded != null) {
                CONFIG = loaded;
                if (migrated) save();
            }
        } catch (Exception e) {
            CONFIG = new ChatLogicConfig();
            save();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            String json = GSON.toJson(CONFIG, ChatLogicConfig.class);
            Files.writeString(FILE, json, StandardCharsets.UTF_8);
        } catch (IOException ignored) {}
    }
}
