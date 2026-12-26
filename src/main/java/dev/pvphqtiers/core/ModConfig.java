package dev.pvphqtiers.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Everything saved to config/pvphqtiers/config.json. */
public class ModConfig {
    public static final String UNRANKED = "UNRANKED";

    public enum Position { BEFORE, AFTER, ABOVE }

    public static class Tier {
        public String id;
        public String label;
        public String color;
        public String icon;

        public Tier() {}

        public Tier(String id, String label, String color, String icon) {
            this.id = id;
            this.label = label;
            this.color = color;
            this.icon = icon;
        }

        public int rgb() {
            return parseColor(color, 0xAAAAAA);
        }
    }

    public static class Gamemode {
        public String id;
        public String name;

        public Gamemode() {}

        public Gamemode(String id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    /** Optional web source. Off by default: no PvPHQ endpoint is documented, so none is built in. */
    public static class Source {
        public boolean enabled = false;
        /** https URL containing {name} or {uuid}. */
        public String url = "";
        /** Dot path to an object {"gamemode": "tier"} or to an array of objects. */
        public String tiersPath = "tiers";
        /** Used when tiersPath is an array. */
        public String gamemodeKey = "gamemode";
        public String tierKey = "tier";
        public String regionPath = "region";
        public int cacheMinutes = 30;
    }

    public boolean enabled = true;
    public boolean nametags = true;
    public boolean tabList = true;
    public boolean chat = true;
    public boolean icons = true;
    public boolean showUnranked = false;
    public Position position = Position.BEFORE;
    public String gamemode = "overall";
    /** Order matters: the first tier is the best. */
    public List<Tier> tiers = defaultTiers();
    public List<Gamemode> gamemodes = defaultGamemodes();
    public Source source = new Source();

    public static List<Tier> defaultTiers() {
        String[][] rows = {
            {"HT1", "#FFB830"}, {"LT1", "#D99A3D"}, {"HT2", "#C9D4E8"}, {"LT2", "#98A3B8"},
            {"HT3", "#F0925A"}, {"LT3", "#C46A3C"}, {"HT4", "#63C9B0"}, {"LT4", "#4A9684"},
            {"HT5", "#8C86C9"}, {"LT5", "#69658F"}, {UNRANKED, "#8A8A8A"}
        };
        List<Tier> list = new ArrayList<>();
        for (int i = 0; i < rows.length; i++) {
            String label = rows[i][0].equals(UNRANKED) ? "Unranked" : rows[i][0];
            list.add(new Tier(rows[i][0], label, rows[i][1], String.valueOf((char) (0xE7A0 + i))));
        }
        return list;
    }

    public static List<Gamemode> defaultGamemodes() {
        List<Gamemode> list = new ArrayList<>();
        list.add(new Gamemode("overall", "Overall"));
        list.add(new Gamemode("sword", "Sword"));
        list.add(new Gamemode("axe", "Axe"));
        list.add(new Gamemode("mace", "Mace"));
        list.add(new Gamemode("smp", "SMP"));
        return list;
    }

    public static int parseColor(String text, int fallback) {
        if (text == null) return fallback;
        String hex = text.startsWith("#") ? text.substring(1) : text;
        if (!hex.matches("[0-9a-fA-F]{6}")) return fallback;
        return Integer.parseInt(hex, 16);
    }

    /** Repairs anything missing or broken after hand-editing the file. */
    public ModConfig sanitize() {
        if (tiers == null) tiers = defaultTiers();
        tiers.removeIf(t -> t == null || t.id == null || t.id.isBlank());
        for (Tier t : tiers) {
            if (t.label == null) t.label = t.id;
            if (t.color == null) t.color = "#AAAAAA";
            if (t.icon == null) t.icon = "";
        }
        if (tier(UNRANKED) == null) tiers.add(new Tier(UNRANKED, "Unranked", "#8A8A8A", ""));
        if (gamemodes == null) gamemodes = defaultGamemodes();
        gamemodes.removeIf(g -> g == null || g.id == null || g.id.isBlank());
        if (gamemodes.isEmpty()) gamemodes = defaultGamemodes();
        for (Gamemode g : gamemodes) {
            g.id = g.id.toLowerCase(Locale.ROOT);
            if (g.name == null) g.name = g.id;
        }
        if (position == null) position = Position.BEFORE;
        if (gamemode == null || gamemode(gamemode) == null) gamemode = gamemodes.get(0).id;
        if (source == null) source = new Source();
        source.cacheMinutes = Math.max(5, source.cacheMinutes);
        return this;
    }

    public Tier tier(String id) {
        if (id == null) return null;
        for (Tier t : tiers) {
            if (t.id.equalsIgnoreCase(id) || (t.label != null && t.label.equalsIgnoreCase(id))) return t;
        }
        return null;
    }

    public Gamemode gamemode(String id) {
        for (Gamemode g : gamemodes) {
            if (g.id.equalsIgnoreCase(id)) return g;
        }
        return null;
    }

    public void cycleGamemode() {
        int i = gamemodes.indexOf(gamemode(gamemode));
        gamemode = gamemodes.get((i + 1) % gamemodes.size()).id;
    }
}
