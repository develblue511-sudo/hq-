package dev.pvphqtiers.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Optional, cached, non-blocking lookups against a user-configured JSON endpoint. */
public class RemoteSource {
    private static final int MAX_IN_FLIGHT = 3;
    private static final long RETRY_AFTER_FAILURE_MS = 60_000;

    /** record is null when the player has no data or the request failed. */
    private record Cached(PlayerRecord record, long expires) {}

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();
    private final Map<String, Boolean> pending = new ConcurrentHashMap<>();
    private final AtomicInteger inFlight = new AtomicInteger();
    private volatile long pausedUntil;
    private volatile int generation;
    public volatile String lastError = "";

    public void clear() {
        generation++;
        cache.clear();
        pausedUntil = 0;
        lastError = "";
    }

    public int size() {
        return cache.size();
    }

    /** Returns what is cached now and starts a background request if it is stale. Never blocks. */
    public PlayerRecord get(String name, UUID uuid, ModConfig.Source source) {
        if (!source.enabled || name == null || !name.matches("[A-Za-z0-9_]{1,16}")) return null;
        String key = name.toLowerCase(Locale.ROOT);
        Cached cached = cache.get(key);
        long now = System.currentTimeMillis();
        if ((cached == null || cached.expires < now) && now >= pausedUntil) request(key, name, uuid, source);
        return cached == null ? null : cached.record;
    }

    private void request(String key, String name, UUID uuid, ModConfig.Source source) {
        if (source.url == null || !source.url.startsWith("https://")) {
            lastError = "Source URL must start with https://";
            return;
        }
        if (source.url.contains("{uuid}") && uuid == null) return;
        if (inFlight.get() >= MAX_IN_FLIGHT || pending.putIfAbsent(key, true) != null) return;
        inFlight.incrementAndGet();
        int started = generation;
        long ttl = source.cacheMinutes * 60_000L;
        try {
            String url = source.url.replace("{name}", URLEncoder.encode(name, StandardCharsets.UTF_8))
                    .replace("{uuid}", uuid == null ? "" : uuid.toString());
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(8))
                    .header("User-Agent", "PvPHQ-Tier-Tagger/1.0 (unofficial Minecraft mod)")
                    .header("Accept", "application/json")
                    .build();
            http.sendAsync(request, HttpResponse.BodyHandlers.ofString()).whenComplete((response, error) -> {
                try {
                    if (started != generation) return;
                    if (error != null) {
                        fail(key, "Connection failed", RETRY_AFTER_FAILURE_MS);
                    } else if (response.statusCode() == 404) {
                        cache.put(key, new Cached(null, System.currentTimeMillis() + ttl));
                    } else if (response.statusCode() != 200) {
                        fail(key, "HTTP " + response.statusCode(), RETRY_AFTER_FAILURE_MS);
                        if (response.statusCode() == 429) pausedUntil = System.currentTimeMillis() + 5 * RETRY_AFTER_FAILURE_MS;
                    } else {
                        cache.put(key, new Cached(parse(name, response.body(), source), System.currentTimeMillis() + ttl));
                        lastError = "";
                    }
                } catch (RuntimeException e) {
                    fail(key, "Unexpected response format", ttl);
                } finally {
                    pending.remove(key);
                    inFlight.decrementAndGet();
                }
            });
        } catch (RuntimeException e) {
            pending.remove(key);
            inFlight.decrementAndGet();
            fail(key, "Invalid source URL", RETRY_AFTER_FAILURE_MS);
        }
    }

    private void fail(String key, String message, long retryAfter) {
        lastError = message;
        Cached old = cache.get(key);
        cache.put(key, new Cached(old == null ? null : old.record, System.currentTimeMillis() + retryAfter));
    }

    static PlayerRecord parse(String name, String body, ModConfig.Source source) {
        JsonElement root = JsonParser.parseString(body);
        PlayerRecord record = new PlayerRecord(name);
        JsonElement region = path(root, source.regionPath);
        if (region != null && region.isJsonPrimitive()) record.region = region.getAsString();
        JsonElement tiers = path(root, source.tiersPath);
        if (tiers != null && tiers.isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : tiers.getAsJsonObject().entrySet()) {
                if (e.getValue().isJsonPrimitive()) put(record, e.getKey(), e.getValue().getAsString());
            }
        } else if (tiers != null && tiers.isJsonArray()) {
            for (JsonElement item : tiers.getAsJsonArray()) {
                if (!item.isJsonObject()) continue;
                JsonObject o = item.getAsJsonObject();
                JsonElement mode = o.get(source.gamemodeKey);
                JsonElement tier = o.get(source.tierKey);
                if (mode != null && tier != null && mode.isJsonPrimitive() && tier.isJsonPrimitive()) {
                    put(record, mode.getAsString(), tier.getAsString());
                }
            }
        }
        return record.tiers.isEmpty() ? null : record;
    }

    private static void put(PlayerRecord record, String mode, String tier) {
        record.tiers.put(mode.toLowerCase(Locale.ROOT), tier);
    }

    private static JsonElement path(JsonElement element, String path) {
        if (path == null || path.isEmpty()) return element;
        for (String part : path.split("\\.")) {
            if (element == null || !element.isJsonObject()) return null;
            element = element.getAsJsonObject().get(part);
        }
        return element;
    }
}
