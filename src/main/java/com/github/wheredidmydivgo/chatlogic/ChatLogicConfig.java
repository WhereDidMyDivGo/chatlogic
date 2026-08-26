package com.github.wheredidmydivgo.chatlogic;

import com.google.gson.*;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public final class ChatLogicConfig {
    public boolean enabled = true;
    public List<TriggerConfig> trigger = new ArrayList<>();

    public ChatLogicConfig() {
        if (trigger.isEmpty()) {
            TriggerConfig t = new TriggerConfig();
            t.enabled = true;
            t.match = "joined the game";
            if (t.responses == null) t.responses = new ArrayList<>();
            t.responses.add("welcome");
            t.responses.add("hey");
            t.responses.add("hello fellow organism");
            t.delayMin = 100;
            t.delayMax = 1500;
            trigger.add(t);
        }
    }

    public static final class Adapter implements JsonSerializer<ChatLogicConfig>, JsonDeserializer<ChatLogicConfig> {
        @Override
        public ChatLogicConfig deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext ctx) throws JsonParseException {
            ChatLogicConfig cfg = new ChatLogicConfig();
            cfg.trigger.clear();

            if (json == null || !json.isJsonObject()) {
                return cfg;
            }

            JsonObject obj = json.getAsJsonObject();

            JsonElement enabledEl = obj.get("enabled");
            if (enabledEl != null && enabledEl.isJsonPrimitive() && enabledEl.getAsJsonPrimitive().isBoolean()) {
                cfg.enabled = enabledEl.getAsBoolean();
            } else {
                cfg.enabled = true;
            }

            JsonElement arrEl = obj.get("trigger");
            if (arrEl == null || !arrEl.isJsonArray()) {
                return cfg;
            }

            JsonArray arr = arrEl.getAsJsonArray();
            for (JsonElement e : arr) {
                if (e == null || !e.isJsonObject()) continue;

                JsonObject to = e.getAsJsonObject();
                TriggerConfig t = new TriggerConfig();

                JsonElement te = to.get("enabled");
                if (te != null && te.isJsonPrimitive() && te.getAsJsonPrimitive().isBoolean()) {
                    t.enabled = te.getAsBoolean();
                } else {
                    t.enabled = true;
                }

                JsonElement tm = to.get("match");
                if (tm != null && tm.isJsonPrimitive() && tm.getAsJsonPrimitive().isString()) {
                    t.match = tm.getAsString();
                } else {
                    t.match = "";
                }

                JsonElement tmin = to.get("delayMin");
                JsonElement tmax = to.get("delayMax");

                t.delayMin = clampInt(getIntSafe(tmin, 100), 0, 5000);
                t.delayMax = clampInt(getIntSafe(tmax, 1500), 0, 5000);
                if (t.delayMax < t.delayMin) {
                    int x = t.delayMin;
                    t.delayMin = t.delayMax;
                    t.delayMax = x;
                }

                if (t.responses == null) t.responses = new ArrayList<>();
                t.responses.clear();
                JsonElement tr = to.get("responses");
                if (tr != null && tr.isJsonArray()) {
                    for (JsonElement rx : tr.getAsJsonArray()) {
                        if (rx != null && rx.isJsonPrimitive() && rx.getAsJsonPrimitive().isString()) {
                            String s = rx.getAsString().trim();
                            if (!s.isEmpty()) t.responses.add(s);
                        }
                    }
                }

                if (t.match.trim().isEmpty()) continue;

                cfg.trigger.add(t);
            }

            return cfg;
        }

        @Override
        public JsonElement serialize(ChatLogicConfig src, Type typeOfSrc, JsonSerializationContext ctx) {
            JsonObject obj = new JsonObject();
            obj.addProperty("enabled", src != null && src.enabled);

            JsonArray arr = new JsonArray();
            if (src != null && src.trigger != null) {
                for (TriggerConfig t : src.trigger) {
                    if (t == null) continue;

                    JsonObject to = new JsonObject();
                    to.addProperty("enabled", t.enabled);
                    to.addProperty("match", t.match == null ? "" : t.match);
                    to.addProperty("delayMin", clampInt(t.delayMin, 0, 5000));
                    to.addProperty("delayMax", clampInt(t.delayMax, 0, 5000));

                    JsonArray resp = new JsonArray();
                    if (t.responses != null) {
                        for (String s : t.responses) {
                            String z = safe(s).trim();
                            if (!z.isEmpty()) resp.add(z);
                        }
                    }
                    to.add("responses", resp);

                    arr.add(to);
                }
            }

            obj.add("trigger", arr);
            return obj;
        }

        private static int getIntSafe(JsonElement e, int fallback) {
            try {
                if (e == null) return fallback;
                if (!e.isJsonPrimitive()) return fallback;
                JsonPrimitive p = e.getAsJsonPrimitive();
                if (!p.isNumber()) return fallback;
                return p.getAsInt();
            } catch (Exception ex) {
                return fallback;
            }
        }

        private static int clampInt(int v, int min, int max) {
            if (v < min) return min;
            if (v > max) return max;
            return v;
        }

        private static String safe(String s) {
            return s == null ? "" : s;
        }
    }
}
