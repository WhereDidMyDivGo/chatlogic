package com.github.wheredidmydivgo.chatlogic;

import java.util.ArrayList;
import java.util.List;

public final class Rule {
    public final String match;
    public final List<String> responses;
    public final int delayMin;
    public final int delayMax;

    public Rule(String match, List<String> responses, int delayMin, int delayMax) {
        this.match = match;
        this.responses = responses;
        this.delayMin = delayMin;
        this.delayMax = delayMax;
    }

    public static Rule parse(String line) {
        String s = line.trim();
        if (s.isEmpty()) return null;

        String[] parts = s.split("->", 2);
        if (parts.length != 2) return null;

        String match = parts[0].trim();
        String right = parts[1].trim();

        int at = right.lastIndexOf('@');
        if (at < 0) return null;

        String respPart = right.substring(0, at).trim();
        String delayPart = right.substring(at + 1).trim();

        String[] mm = delayPart.split("-", 2);
        if (mm.length != 2) return null;

        int min = clampInt(mm[0].trim(), 0, 60_000);
        int max = clampInt(mm[1].trim(), 0, 60_000);
        if (max < min) {
            int t = min;
            min = max;
            max = t;
        }

        List<String> responses = new ArrayList<>();
        for (String r : respPart.split("\\|")) {
            String rr = r.trim();
            if (!rr.isEmpty()) responses.add(rr);
        }
        if (match.isEmpty() || responses.isEmpty()) return null;

        return new Rule(match, responses, min, max);
    }

    private static int clampInt(String s, int min, int max) {
        try {
            int v = Integer.parseInt(s);
            if (v < min) return min;
            if (v > max) return max;
            return v;
        } catch (Exception e) {
            return min;
        }
    }
}
