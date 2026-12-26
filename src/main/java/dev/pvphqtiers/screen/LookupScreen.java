package dev.pvphqtiers.screen;

import dev.pvphqtiers.PvpHqTiers;
import dev.pvphqtiers.Skins;
import dev.pvphqtiers.Tags;
import dev.pvphqtiers.core.ModConfig;
import dev.pvphqtiers.core.PlayerRecord;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class LookupScreen extends BaseScreen {
    private static final int SCALE = 4;
    private final String player;

    public LookupScreen(Screen parent, String player) {
        super(parent, "PvPHQ player lookup");
        this.player = player;
    }

    @Override
    protected void init() {
        button("Edit tiers", width / 2 - 155, height - 26, 150,
                b -> client.setScreen(new PlayerEditScreen(this, player)));
        button("Done", width / 2 + 5, height - 26, 150, b -> close());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int left = width / 2 - 150;
        int top = 30;
        context.fill(left - 6, top - 6, left + 306, top + 162, 0x90000000);

        Skins.Skin skin = Skins.get(player);
        if (skin.texture != null) body(context, skin, left + 8, top + 18);
        else context.drawTextWithShadow(textRenderer, Text.literal(skin.status), left, top + 80, 0xFFAAAAAA);

        int x = left + 104;
        String shown = skin.name != null ? skin.name : player;
        context.drawTextWithShadow(textRenderer, Text.literal(shown), x, top, 0xFFFFFFFF);

        ModConfig config = PvpHqTiers.config();
        PlayerRecord record = PvpHqTiers.record(player, skin.uuid);
        int y = top + 16;
        for (ModConfig.Gamemode mode : config.gamemodes) {
            if (y > top + 100) break;
            ModConfig.Tier tier = record == null ? null : record.tierFor(mode.id, config);
            if (tier == null) tier = config.tier(ModConfig.UNRANKED);
            boolean selected = mode.id.equals(config.gamemode);
            context.drawTextWithShadow(textRenderer, Text.literal((selected ? "> " : "  ") + mode.name), x, y,
                    selected ? 0xFFFFFFFF : 0xFFAAAAAA);
            context.drawTextWithShadow(textRenderer, Tags.badge(tier), x + 80, y, 0xFFFFFFFF);
            y += 11;
        }
        y += 6;
        String region = record == null || record.region.isEmpty() ? "Unknown" : record.region;
        context.drawTextWithShadow(textRenderer, Text.literal("Region: " + region), x, y, 0xFFCCCCCC);
        String from = PvpHqTiers.store.player(player) != null ? "Added manually"
                : record != null ? "Web source"
                : config.source.enabled && !PvpHqTiers.REMOTE.lastError.isEmpty() ? PvpHqTiers.REMOTE.lastError
                : "No data for this player";
        context.drawTextWithShadow(textRenderer, Text.literal("Data: " + from), x, y + 11, 0xFF888888);
        if (record != null && !record.notes.isEmpty()) {
            context.drawTextWithShadow(textRenderer,
                    Text.literal(textRenderer.trimToWidth(record.notes, 196)), x, y + 22, 0xFFCCCCCC);
        }
    }

    /** Front view of the player, drawn from the skin sheet. */
    private void body(DrawContext context, Skins.Skin skin, int x, int y) {
        int arm = skin.slim ? 3 : 4;
        boolean modern = skin.height >= 64;
        part(context, skin, x + 4 * SCALE, y, 8, 8, 8, 8);
        part(context, skin, x + 4 * SCALE, y, 40, 8, 8, 8);
        part(context, skin, x + 4 * SCALE, y + 8 * SCALE, 20, 20, 8, 12);
        part(context, skin, x + (4 - arm) * SCALE, y + 8 * SCALE, 44, 20, arm, 12);
        part(context, skin, x + 12 * SCALE, y + 8 * SCALE, modern ? 36 : 44, modern ? 52 : 20, arm, 12);
        part(context, skin, x + 4 * SCALE, y + 20 * SCALE, 4, 20, 4, 12);
        part(context, skin, x + 8 * SCALE, y + 20 * SCALE, modern ? 20 : 4, modern ? 52 : 20, 4, 12);
    }

    private void part(DrawContext context, Skins.Skin skin, int x, int y, int u, int v, int w, int h) {
        context.drawTexture(RenderPipelines.GUI_TEXTURED, skin.texture, x, y, u, v,
                w * SCALE, h * SCALE, w, h, 64, skin.height);
    }
}
