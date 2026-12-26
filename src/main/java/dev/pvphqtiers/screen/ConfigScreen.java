package dev.pvphqtiers.screen;

import dev.pvphqtiers.PvpHqTiers;
import dev.pvphqtiers.core.ModConfig;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class ConfigScreen extends BaseScreen {
    private int row;
    private int column;

    public ConfigScreen(Screen parent) {
        super(parent, "PvPHQ Tier Tagger");
    }

    @Override
    protected void init() {
        row = 0;
        column = 0;
        ModConfig c = PvpHqTiers.config();
        toggle("Mod", () -> c.enabled, v -> c.enabled = v);
        toggle("Nametag tags", () -> c.nametags, v -> c.nametags = v);
        toggle("Tab list tags", () -> c.tabList, v -> c.tabList = v);
        toggle("Chat tags", () -> c.chat, v -> c.chat = v);
        toggle("Icons", () -> c.icons, v -> c.icons = v);
        toggle("Unranked tags", () -> c.showUnranked, v -> c.showUnranked = v);
        cycle(() -> "Tag position: " + switch (c.position) {
            case BEFORE -> "Before name";
            case AFTER -> "After name";
            case ABOVE -> "Above name";
        }, () -> c.position = ModConfig.Position.values()[(c.position.ordinal() + 1) % 3]);
        cycle(() -> "Gamemode: " + c.gamemode(c.gamemode).name, c::cycleGamemode);
        cycle(() -> "Web source: " + (c.source.enabled ? "ON" : "OFF"), () -> {
            c.source.enabled = !c.source.enabled && c.source.url.startsWith("https://");
        });
        link("Tier names & colors...", () -> client.setScreen(new TierScreen(this)));
        link("Edit player tiers...", () -> client.setScreen(new PlayerEditScreen(this, "")));
        link("Clear player cache", PvpHqTiers::clearCache);
        link("Reset settings...", () -> client.setScreen(new ConfirmScreen(yes -> {
            if (yes) PvpHqTiers.store.resetConfig();
            client.setScreen(this);
        }, Text.literal("Reset all settings?"),
                Text.literal("Tier names, colors, gamemodes and options return to defaults. Saved players are kept."))));
        link("Done", this::close);
    }

    private int[] next() {
        int[] position = {width / 2 - 155 + column * 160, 24 + row * 22};
        column ^= 1;
        if (column == 0) row++;
        return position;
    }

    private void toggle(String name, BooleanSupplier get, Consumer<Boolean> set) {
        cycle(() -> name + ": " + (get.getAsBoolean() ? "ON" : "OFF"), () -> set.accept(!get.getAsBoolean()));
    }

    private void cycle(Supplier<String> label, Runnable action) {
        int[] p = next();
        button(label.get(), p[0], p[1], 150, b -> {
            action.run();
            PvpHqTiers.store.saveConfig();
            b.setMessage(Text.literal(label.get()));
        });
    }

    private void link(String label, Runnable action) {
        int[] p = next();
        button(label, p[0], p[1], 150, b -> action.run());
    }
}
