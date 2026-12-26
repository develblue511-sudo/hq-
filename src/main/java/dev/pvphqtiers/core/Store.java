package dev.pvphqtiers.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/** Loads and saves config.json and players.json. */
public class Store {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Type PLAYERS = new TypeToken<LinkedHashMap<String, PlayerRecord>>() {}.getType();

    private final Path dir;
    private final Consumer<String> warn;
    public ModConfig config = new ModConfig();
    /** lower-case name -> record */
    private final Map<String, PlayerRecord> players = new LinkedHashMap<>();

    public Store(Path dir, Consumer<String> warn) {
        this.dir = dir;
        this.warn = warn;
    }

    public void load() {
        ModConfig loaded = read("config.json", ModConfig.class);
        config = (loaded == null ? new ModConfig() : loaded).sanitize();
        players.clear();
        Map<String, PlayerRecord> saved = read("players.json", PLAYERS);
        if (saved != null) {
            saved.forEach((key, record) -> {
                if (key == null || record == null) return;
                if (record.name == null) record.name = key;
                if (record.tiers == null) record.tiers = new LinkedHashMap<>();
                if (record.region == null) record.region = "";
                if (record.notes == null) record.notes = "";
                players.put(key.toLowerCase(Locale.ROOT), record);
            });
        }
        saveConfig();
    }

    private <T> T read(String file, Type type) {
        Path path = dir.resolve(file);
        if (!Files.exists(path)) return null;
        try {
            return GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), type);
        } catch (IOException | RuntimeException e) {
            warn.accept("Could not read " + file + ", keeping a .broken copy: " + e.getMessage());
            try {
                Files.copy(path, dir.resolve(file + ".broken"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
                // nothing more we can do
            }
            return null;
        }
    }

    private void write(String file, Object value) {
        try {
            Files.createDirectories(dir);
            Path temp = dir.resolve(file + ".tmp");
            Files.writeString(temp, GSON.toJson(value), StandardCharsets.UTF_8);
            Files.move(temp, dir.resolve(file), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            warn.accept("Could not save " + file + ": " + e.getMessage());
        }
    }

    public void saveConfig() {
        write("config.json", config);
    }

    public void savePlayers() {
        write("players.json", players);
    }

    public void resetConfig() {
        config = new ModConfig().sanitize();
        saveConfig();
    }

    public PlayerRecord player(String name) {
        return name == null ? null : players.get(name.toLowerCase(Locale.ROOT));
    }

    public Map<String, PlayerRecord> players() {
        return players;
    }

    public void put(PlayerRecord record) {
        players.put(record.name.toLowerCase(Locale.ROOT), record);
        savePlayers();
    }

    public void remove(String name) {
        players.remove(name.toLowerCase(Locale.ROOT));
        savePlayers();
    }
}
