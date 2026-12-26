package dev.pvphqtiers;

import com.mojang.brigadier.arguments.StringArgumentType;
import dev.pvphqtiers.core.ModConfig;
import dev.pvphqtiers.core.PlayerRecord;
import dev.pvphqtiers.core.RemoteSource;
import dev.pvphqtiers.core.Store;
import dev.pvphqtiers.screen.ConfigScreen;
import dev.pvphqtiers.screen.LookupScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class PvpHqTiers implements ClientModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("PvPHQ Tier Tagger");

    public static Store store;
    public static final RemoteSource REMOTE = new RemoteSource();
    private static Screen pendingScreen;

    @Override
    public void onInitializeClient() {
        store = new Store(FabricLoader.getInstance().getConfigDir().resolve("pvphqtiers"), LOG::warn);
        store.load();

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) -> dispatcher.register(literal("pvphq")
                .executes(c -> open(new ConfigScreen(null)))
                .then(literal("config").executes(c -> open(new ConfigScreen(null))))
                .then(literal("clear").executes(c -> {
                    clearCache();
                    c.getSource().sendFeedback(Text.literal("PvPHQ player cache cleared. Manually added players are kept."));
                    return 1;
                }))
                .then(argument("player", StringArgumentType.word()).executes(c -> {
                    String name = StringArgumentType.getString(c, "player");
                    if (!name.matches("[A-Za-z0-9_]{1,16}")) {
                        c.getSource().sendError(Text.literal("That is not a valid Minecraft username."));
                        return 0;
                    }
                    return open(new LookupScreen(null, name));
                }))));

        KeyBinding config = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.pvphqtiers.config", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, KeyBinding.Category.MISC));
        KeyBinding cycle = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.pvphqtiers.cycle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, KeyBinding.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Opened on the next tick so the closing chat screen does not replace it.
            if (pendingScreen != null) {
                client.setScreen(pendingScreen);
                pendingScreen = null;
            }
            while (config.wasPressed()) client.setScreen(new ConfigScreen(client.currentScreen));
            while (cycle.wasPressed()) {
                store.config.cycleGamemode();
                store.saveConfig();
                if (client.player != null) {
                    String mode = store.config.gamemode(store.config.gamemode).name;
                    client.player.sendMessage(Text.literal("PvPHQ gamemode: " + mode), true);
                }
            }
        });
    }

    private static int open(Screen screen) {
        pendingScreen = screen;
        return 1;
    }

    public static void clearCache() {
        REMOTE.clear();
        Tags.clearSkins();
    }

    /** Manual entries win over the web source. Returns null when nothing is known. */
    public static PlayerRecord record(String name, UUID uuid) {
        PlayerRecord manual = store.player(name);
        return manual != null ? manual : REMOTE.get(name, uuid, store.config.source);
    }

    public static boolean isOnline(UUID uuid) {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.getNetworkHandler() != null && client.getNetworkHandler().getPlayerListEntry(uuid) != null;
    }

    public static ModConfig config() {
        return store.config;
    }
}
