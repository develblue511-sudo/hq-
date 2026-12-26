package dev.pvphqtiers;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Username check and skin download using Mojang's public services, off the game thread. */
public final class Skins {
    public static final class Skin {
        public volatile String status = "Loading skin...";
        public volatile String name;
        public volatile java.util.UUID uuid;
        public Identifier texture;
        public boolean slim;
        public int height = 64;
    }

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    /** Only touched on the game thread. */
    private static final Map<String, Skin> CACHE = new HashMap<>();

    private Skins() {}

    public static void clear() {
        CACHE.clear();
    }

    public static Skin get(String name) {
        return CACHE.computeIfAbsent(name.toLowerCase(Locale.ROOT), key -> {
            Skin skin = new Skin();
            Thread thread = new Thread(() -> load(key, skin), "pvphq-skin");
            thread.setDaemon(true);
            thread.start();
            return skin;
        });
    }

    private static HttpResponse<byte[]> fetch(String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8)).build();
        return HTTP.send(request, HttpResponse.BodyHandlers.ofByteArray());
    }

    private static JsonObject json(HttpResponse<byte[]> response) throws IOException {
        if (response.statusCode() != 200) throw new IOException("HTTP " + response.statusCode());
        return JsonParser.parseString(new String(response.body(), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static void load(String key, Skin skin) {
        try {
            HttpResponse<byte[]> lookup = fetch("https://api.mojang.com/users/profiles/minecraft/" + key);
            if (lookup.statusCode() == 404 || lookup.statusCode() == 204) {
                skin.status = "No Mojang account with this name";
                return;
            }
            JsonObject account = json(lookup);
            skin.name = account.get("name").getAsString();
            skin.uuid = java.util.UUID.fromString(account.get("id").getAsString()
                    .replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5"));
            JsonObject profile = json(fetch("https://sessionserver.mojang.com/session/minecraft/profile/"
                    + account.get("id").getAsString()));
            String encoded = profile.getAsJsonArray("properties").get(0).getAsJsonObject().get("value").getAsString();
            JsonObject textures = JsonParser.parseString(
                    new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonObject("textures");
            if (!textures.has("SKIN")) {
                skin.status = "Default skin";
                return;
            }
            JsonObject entry = textures.getAsJsonObject("SKIN");
            boolean slim = entry.has("metadata")
                    && "slim".equals(entry.getAsJsonObject("metadata").get("model").getAsString());
            URI uri = URI.create(entry.get("url").getAsString());
            if (!"textures.minecraft.net".equals(uri.getHost())) throw new IOException("Unexpected skin host");
            HttpResponse<byte[]> png = fetch("https://textures.minecraft.net" + uri.getPath());
            if (png.statusCode() != 200) throw new IOException("HTTP " + png.statusCode());
            NativeImage image = NativeImage.read(png.body());
            MinecraftClient client = MinecraftClient.getInstance();
            client.execute(() -> {
                Identifier id = Identifier.of("pvphqtiers", "skin/" + key);
                skin.slim = slim;
                skin.height = image.getHeight();
                client.getTextureManager().registerTexture(id, new NativeImageBackedTexture(id::toString, image));
                skin.texture = id;
                skin.status = "";
            });
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            skin.status = "Skin unavailable";
        }
    }
}
