package com.github.wheredidmydivgo.chatlogic;

import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class ChatLogicConfigScreen {

    private ChatLogicConfigScreen() {}

    public static Screen create(Screen parent) {
        ChatLogicConfig cfg = ConfigStore.CONFIG;

        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Text.literal("ChatLogic"))
                .setSavingRunnable(ConfigStore::save);

        ConfigCategory general = builder.getOrCreateCategory(Text.literal("General"));
        ConfigEntryBuilder eb = builder.entryBuilder();

        general.addEntry(
                eb.startBooleanToggle(Text.literal("Enabled"), cfg.enabled)
                        .setSaveConsumer(v -> cfg.enabled = v)
                        .build()
        );

        List<String> rulesCopy = new ArrayList<>(cfg.rules);
        general.addEntry(
                eb.startStrList(Text.literal("Rules"), rulesCopy)
                        .setTooltip(Text.literal("Format: match -> r1|r2 @min-max"))
                        .setSaveConsumer(v -> cfg.rules = new ArrayList<>(v))
                        .build()
        );

        return builder.build();
    }
}
