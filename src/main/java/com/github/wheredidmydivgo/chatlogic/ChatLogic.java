package com.github.wheredidmydivgo.chatlogic;

import net.fabricmc.api.ModInitializer;

public class ChatLogic implements ModInitializer {
    @Override
    public void onInitialize() {
        ConfigStore.load();
    }
}
