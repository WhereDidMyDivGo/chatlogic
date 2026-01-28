package com.github.wheredidmydivgo.chatlogic;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class ChatLogicClient implements ClientModInitializer {

    private static final Random RNG = new Random();
    private static long lastFire = 0;

    @Override
    public void onInitializeClient() {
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
        if (!ConfigStore.CONFIG.enabled) return;

        String msg = message.getString();
        List<Rule> rules = compileRules(ConfigStore.CONFIG.rules);

        for (Rule r : rules) {
            if (!msg.contains(r.match)) continue;

            long now = System.currentTimeMillis();
            if (now - lastFire < 250) return; // global spam guard
            lastFire = now;

            int delay = r.delayMin + RNG.nextInt((r.delayMax - r.delayMin) + 1);
            String response = r.responses.get(RNG.nextInt(r.responses.size()));

            new Thread(() -> {
                try { Thread.sleep(delay); } catch (InterruptedException ignored) {}

                MinecraftClient client = MinecraftClient.getInstance();
                if (client.player == null || client.getNetworkHandler() == null) return;

                client.execute(() -> {
                    String out = response.trim();
                    if (out.startsWith("/")) {
                        client.player.networkHandler.sendChatCommand(out.substring(1));
                    } else {
                        client.player.networkHandler.sendChatMessage(out);
                    }
                });
            }, "chatlogic-delay").start();

            return;
        }
    }

    private static List<Rule> compileRules(List<String> lines) {
        List<Rule> out = new ArrayList<>();
        for (String line : lines) {
            Rule r = Rule.parse(line);
            if (r != null) out.add(r);
        }
        return out;
    }
}
