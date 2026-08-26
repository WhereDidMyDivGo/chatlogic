package com.github.wheredidmydivgo.chatlogic;

import com.google.gson.*;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public final class ChatLogicConfig {
    public boolean enabled = true;
    public List<TriggerConfig> triggers = new ArrayList<>();

    public ChatLogicConfig() {
        if (triggers.isEmpty()) {
            TriggerConfig t = new TriggerConfig();
            t.enabled = true;
            t.match = "joined the game";
            if (t.responses == null) t.responses = new ArrayList<>();
            t.responses.add("welcome");
            t.responses.add("hey");
            t.responses.add("hello fellow organism");
            t.delayMin = 100;
            t.delayMax = 1500;
            triggers.add(t);
        }
    }

    public static final class Adapter implements JsonSerializer<ChatLogicConfig>, JsonDeserializer<ChatLogicConfig> {
        @Override
        public ChatLogicConfig deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext ctx) throws JsonParseException {
            ChatLogicConfig cfg = new ChatLogicConfig();
            cfg.triggers.clear();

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

            JsonElement arrEl = obj.get("triggers");
            if (arrEl == null || !arrEl.isJsonArray()) {
                JsonElement legacyRules = obj.get("rules");
                if (legacyRules != null && legacyRules.isJsonArray()) {
                    for (JsonElement rule : legacyRules.getAsJsonArray()) {
                        if (rule == null || !rule.isJsonPrimitive() || !rule.getAsJsonPrimitive().isString()) continue;
                        TriggerConfig migrated = parseLegacyRule(rule.getAsString());
                        if (migrated != null) cfg.triggers.add(migrated);
                    }
                }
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

                JsonElement randomizeEl = to.get("randomize");
                if (randomizeEl != null && randomizeEl.isJsonPrimitive() && randomizeEl.getAsJsonPrimitive().isBoolean()) {
                    t.randomize = randomizeEl.getAsBoolean();
                } else {
                    t.randomize = true;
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

                cfg.triggers.add(t);
            }

            return cfg;
        }

        @Override
        public JsonElement serialize(ChatLogicConfig src, Type typeOfSrc, JsonSerializationContext ctx) {
            JsonObject obj = new JsonObject();
            obj.addProperty("enabled", src != null && src.enabled);

            JsonArray arr = new JsonArray();
            if (src != null && src.triggers != null) {
                for (TriggerConfig t : src.triggers) {
                    if (t == null) continue;

                    JsonObject to = new JsonObject();
                    to.addProperty("enabled", t.enabled);
                    to.addProperty("randomize", t.randomize);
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

            obj.add("triggers", arr);
            return obj;
        }

        private static TriggerConfig parseLegacyRule(String line) {
            String value = line == null ? "" : line.trim();
            if (value.isEmpty()) return null;

            String[] parts = value.split("->", 2);
            if (parts.length != 2) return null;

            String match = parts[0].trim();
            String right = parts[1].trim();
            int at = right.lastIndexOf('@');
            if (at < 0) return null;

            String responsePart = right.substring(0, at).trim();
            String[] delays = right.substring(at + 1).trim().split("-", 2);
            if (delays.length != 2) return null;

            int min = clampInt(parseLegacyInt(delays[0].trim(), 0), 0, 5000);
            int max = clampInt(parseLegacyInt(delays[1].trim(), 0), 0, 5000);
            if (max < min) {
                int swap = min;
                min = max;
                max = swap;
            }

            List<String> responses = new ArrayList<>();
            for (String response : responsePart.split("\\|")) {
                String trimmed = response.trim();
                if (!trimmed.isEmpty()) responses.add(trimmed);
            }
            if (match.isEmpty() || responses.isEmpty()) return null;

            return new TriggerConfig(match, responses, min, max);
        }

        private static int parseLegacyInt(String value, int fallback) {
            try {
                return Integer.parseInt(value);
            } catch (Exception ignored) {
                return fallback;
            }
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
