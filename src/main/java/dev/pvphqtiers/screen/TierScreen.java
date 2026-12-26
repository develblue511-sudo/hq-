package dev.pvphqtiers.screen;

import dev.pvphqtiers.PvpHqTiers;
import dev.pvphqtiers.Tags;
import dev.pvphqtiers.core.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;

import java.util.List;

/** Edit each tier's name, color and icon, and change the ranking order. */
public class TierScreen extends BaseScreen {
    private static final int PER_PAGE = 6;
    private int page;

    public TierScreen(Screen parent) {
        super(parent, "Tier names, colors, icons and order");
    }

    @Override
    protected void init() {
        List<ModConfig.Tier> tiers = PvpHqTiers.config().tiers;
        int pages = Math.max(1, (tiers.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.floorMod(page, pages);
        int left = width / 2 - 155;
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < tiers.size(); i++) {
            int index = page * PER_PAGE + i;
            ModConfig.Tier tier = tiers.get(index);
            int y = 36 + i * 24;
            TextFieldWidget label = field(left + 90, y, 80, tier.label, 24, "Name");
            label.setChangedListener(v -> tier.label = v);
            TextFieldWidget color = field(left + 174, y, 60, tier.color, 7, "#RRGGBB");
            color.setChangedListener(v -> {
                if (ModConfig.parseColor(v, -1) >= 0) tier.color = v.startsWith("#") ? v : "#" + v;
            });
            TextFieldWidget icon = field(left + 238, y, 30, tier.icon, 2, "Icon");
            icon.setChangedListener(v -> tier.icon = v);
            button("\u25B2", left + 272, y - 1, 18, b -> move(index, -1));
            button("\u25BC", left + 292, y - 1, 18, b -> move(index, 1));
        }
        button("Next page (" + (page + 1) + "/" + pages + ")", left, height - 26, 150, b -> {
            page++;
            clearAndInit();
        });
        button("Done", left + 160, height - 26, 150, b -> close());
    }

    private void move(int index, int by) {
        List<ModConfig.Tier> tiers = PvpHqTiers.config().tiers;
        int to = index + by;
        if (to < 0 || to >= tiers.size()) return;
        tiers.add(to, tiers.remove(index));
        clearAndInit();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        List<ModConfig.Tier> tiers = PvpHqTiers.config().tiers;
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < tiers.size(); i++) {
            context.drawTextWithShadow(textRenderer, Tags.badge(tiers.get(page * PER_PAGE + i)),
                    width / 2 - 155, 41 + i * 24, 0xFFFFFFFF);
        }
    }

    @Override
    public void removed() {
        PvpHqTiers.store.saveConfig();
    }
}
