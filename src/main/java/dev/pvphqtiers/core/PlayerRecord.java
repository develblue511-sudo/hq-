package dev.pvphqtiers.core;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class PlayerRecord {
    public String name;
    public String region = "";
    public String notes = "";
    /** gamemode id -> tier id */
    public Map<String, String> tiers = new LinkedHashMap<>();

    public PlayerRecord() {}

    public PlayerRecord(String name) {
        this.name = name;
    }

    /**
     * Tier for a gamemode. "overall" falls back to the best tier in any gamemode,
     * using the order of the configured tier list.
     */
    public ModConfig.Tier tierFor(String gamemode, ModConfig config) {
        ModConfig.Tier direct = config.tier(tiers.get(gamemode.toLowerCase(Locale.ROOT)));
        if (direct != null || !gamemode.equalsIgnoreCase("overall")) return direct;
        ModConfig.Tier best = null;
        for (String id : tiers.values()) {
            ModConfig.Tier t = config.tier(id);
            if (t == null || t.id.equals(ModConfig.UNRANKED)) continue;
            if (best == null || config.tiers.indexOf(t) < config.tiers.indexOf(best)) best = t;
        }
        return best;
    }
}
