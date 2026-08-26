package com.github.wheredidmydivgo.chatlogic;

import java.util.ArrayList;
import java.util.List;

public final class TriggerConfig {
    public boolean enabled = true;
    public boolean randomize = true;
    public String match = "";
    public int delayMin = 0;
    public int delayMax = 5000;
    public List<String> responses = new ArrayList<>();

    public TriggerConfig() {}

    public TriggerConfig(String match, List<String> responses, int delayMin, int delayMax) {
        this.match = match == null ? "" : match;
        this.responses.clear();
        if (responses != null) {
            for (String s : responses) {
                if (s == null) continue;
                String t = s.trim();
                if (!t.isEmpty()) this.responses.add(t);
            }
        }
        this.delayMin = delayMin;
        this.delayMax = delayMax;
    }
}
