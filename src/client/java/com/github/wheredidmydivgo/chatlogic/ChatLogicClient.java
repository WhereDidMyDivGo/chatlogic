package com.github.wheredidmydivgo.chatlogic;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

import java.util.List;
import java.util.Random;
import java.util.ArrayList;

public class ChatLogicClient implements ClientModInitializer {

    private static final Random RNG = new Random();
    private static long lastFire = 0;

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher,registryAccess) -> dispatcher.register(
            literal("chatlogic").executes(context -> {
                MinecraftClient client = context.getSource().getClient();
                Screen parent = client.currentScreen;
                client.execute(() -> client.setScreen(ChatLogicConfigScreen.create(parent)));
                return 1;
            })
            .then(literal("reload").executes(context -> {
                ConfigStore.load();
                context.getSource().sendFeedback(Text.literal("ChatLogic config reloaded."));
                return 1;
            }))
        ));

        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signedMessage, sender, params, receptionTimestamp) -> {
            handleIncoming(message);
            return true;
        });

        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            handleIncoming(message);
            return true;
        });
    }

    private static void handleIncoming(Text message) {
        ChatLogicConfig cfg = ConfigStore.CONFIG;
        if (cfg == null || !cfg.enabled) return;

        String msg = message.getString();
        List<TriggerConfig> triggers = cfg.triggers;
        if (triggers == null || triggers.isEmpty()) return;

        TriggerConfig selected = null;
        String selectedMatch = "";
        for (TriggerConfig t : triggers) {
            if (t == null || !t.enabled) continue;

            String match = t.match == null ? "" : t.match;
            if (match.isEmpty() || !msg.contains(match)) continue;
            if (match.length() > selectedMatch.length()) {
                selected = t;
                selectedMatch = match;
            }
        }

        if (selected == null) return;

        long now = System.currentTimeMillis();
        if (now - lastFire < 250) return;
        lastFire = now;

        int min = clamp(selected.delayMin, 0, 5000);
        int max = clamp(selected.delayMax, 0, 5000);
        if (max < min) {
            int x = min;
            min = max;
            max = x;
        }

        int delay = min + RNG.nextInt((max - min) + 1);

        if (selected.responses == null || selected.responses.isEmpty()) return;
        List<String> responses = new ArrayList<>();
        if (selected.randomize) {
            responses.add(selected.responses.get(RNG.nextInt(selected.responses.size())));
        } else {
            responses.addAll(selected.responses);
        }

        new Thread(() -> {
                try { Thread.sleep(delay); } catch (InterruptedException ignored) {}

                MinecraftClient client = MinecraftClient.getInstance();
                if (client.player == null || client.getNetworkHandler() == null) return;

                client.execute(() -> {
                    for (String response : responses) {
                        if (response == null) continue;
                        String out = response.trim();
                        if (out.isEmpty()) continue;

                        if (out.startsWith("/")) {
                            client.player.networkHandler.sendChatCommand(out.substring(1));
                        } else {
                            client.player.networkHandler.sendChatMessage(out);
                        }
                    }
                });
            }, "chatlogic-delay").start();
    }

    private static int clamp(int v, int min, int max) {
        if (v < min) return min;
        if (v > max) return max;
        return v;
    }
}
