package dev.pvphqtiers.screen;

import dev.pvphqtiers.PvpHqTiers;
import dev.pvphqtiers.core.ModConfig;
import dev.pvphqtiers.core.PlayerRecord;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Add, edit and remove manually ranked players. */
public class PlayerEditScreen extends BaseScreen {
    private String name;
    private String region = "";
    private String notes = "";
    private Map<String, String> tiers = new LinkedHashMap<>();
    private int modeIndex;
    private int page;
    private String status = "";
    private ButtonWidget tierButton;

    public PlayerEditScreen(Screen parent, String name) {
        super(parent, "Edit player tiers");
        this.name = name;
        loadRecord();
    }

    private boolean loadRecord() {
        PlayerRecord record = PvpHqTiers.store.player(name);
        if (record == null) return false;
        name = record.name;
        region = record.region;
        notes = record.notes;
        tiers = new LinkedHashMap<>(record.tiers);
        return true;
    }

    private String mode() {
        List<ModConfig.Gamemode> modes = PvpHqTiers.config().gamemodes;
        return modes.get(modeIndex % modes.size()).id;
    }

    private String tierLabel() {
        ModConfig.Tier tier = PvpHqTiers.config().tier(tiers.get(mode()));
        return "Tier: " + (tier == null ? "Not set" : tier.label);
    }

    @Override
    protected void init() {
        int left = width / 2 - 155;
        TextFieldWidget nameField = field(left, 26, 150, name, 16, "Username");
        nameField.setChangedListener(v -> name = v.trim());
        button("Load saved", left + 160, 25, 150, b -> {
            status = loadRecord() ? "Loaded " + name : "No saved entry for that name";
            clearAndInit();
        });
        TextFieldWidget regionField = field(left, 50, 150, region, 24, "Region");
        regionField.setChangedListener(v -> region = v);
        TextFieldWidget notesField = field(left + 160, 50, 150, notes, 120, "Ranking notes");
        notesField.setChangedListener(v -> notes = v);

        ModConfig.Gamemode gamemode = PvpHqTiers.config().gamemode(mode());
        button("Gamemode: " + gamemode.name, left, 74, 150, b -> {
            modeIndex = (modeIndex + 1) % PvpHqTiers.config().gamemodes.size();
            clearAndInit();
        });
        tierButton = button(tierLabel(), left + 160, 74, 150, b -> cycleTier());

        button("Save", left, 98, 150, b -> save());
        button("Delete", left + 160, 98, 150, b -> {
            if (PvpHqTiers.store.player(name) == null) {
                status = "No saved entry for that name";
                return;
            }
            PvpHqTiers.store.remove(name);
            status = "Deleted " + name;
            tiers = new LinkedHashMap<>();
            clearAndInit();
        });

        List<PlayerRecord> saved = new ArrayList<>(PvpHqTiers.store.players().values());
        int perPage = Math.max(1, (height - 170) / 22) * 3;
        int pages = Math.max(1, (saved.size() + perPage - 1) / perPage);
        page = Math.floorMod(page, pages);
        for (int i = 0; i < perPage && page * perPage + i < saved.size(); i++) {
            PlayerRecord record = saved.get(page * perPage + i);
            button(record.name, left + (i % 3) * 105, 134 + (i / 3) * 22, 100, b -> {
                name = record.name;
                loadRecord();
                clearAndInit();
            });
        }
        button("Next page (" + (page + 1) + "/" + pages + ")", left, height - 26, 150, b -> {
            page++;
            clearAndInit();
        });
        button("Done", left + 160, height - 26, 150, b -> close());
    }

    private void cycleTier() {
        List<ModConfig.Tier> all = PvpHqTiers.config().tiers;
        ModConfig.Tier current = PvpHqTiers.config().tier(tiers.get(mode()));
        int next = current == null ? 0 : all.indexOf(current) + 1;
        if (next >= all.size()) tiers.remove(mode());
        else tiers.put(mode(), all.get(next).id);
        tierButton.setMessage(Text.literal(tierLabel()));
    }

    private void save() {
        if (!name.matches("[A-Za-z0-9_]{1,16}")) {
            status = "Enter a valid username first";
            return;
        }
        PlayerRecord record = new PlayerRecord(name);
        record.region = region;
        record.notes = notes;
        record.tiers = new LinkedHashMap<>(tiers);
        PvpHqTiers.store.put(record);
        status = "Saved " + name;
        clearAndInit();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal(status.isEmpty()
                ? "Saved players: " + PvpHqTiers.store.players().size() : status), width / 2, 122, 0xFFAAAAAA);
    }
}
