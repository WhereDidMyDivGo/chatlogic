package com.github.wheredidmydivgo.chatlogic;

import java.util.ArrayList;
import java.util.List;

public final class ChatLogicConfig {
    public boolean enabled = true;

    public List<String> rules = new ArrayList<>();

    public ChatLogicConfig() {
        rules.add("hello -> hi|hey|hello fellow organism @100-1500");
    }
}
