package dev.pvphqtiers;

import dev.pvphqtiers.core.ModConfig;
import dev.pvphqtiers.core.PlayerRecord;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Builds the coloured tier badges and adds them to names. */
public final class Tags {
    private Tags() {}

    public static MutableText badge(ModConfig.Tier tier) {
        ModConfig config = PvpHqTiers.config();
        MutableText text = Text.literal("[").formatted(Formatting.DARK_GRAY);
        if (config.icons && !tier.icon.isEmpty()) {
            text.append(Text.literal(tier.icon).setStyle(Style.EMPTY.withColor(tier.rgb())));
        }
        text.append(Text.literal(tier.label).setStyle(Style.EMPTY.withColor(tier.rgb())));
        return text.append(Text.literal("]").formatted(Formatting.DARK_GRAY));
    }

    /** The badge for a player, or null when nothing should be shown. */
    public static MutableText forPlayer(String name, UUID uuid) {
        ModConfig config = PvpHqTiers.config();
        if (!config.enabled) return null;
        PlayerRecord record = PvpHqTiers.record(name, uuid);
        ModConfig.Tier tier = record == null ? null : record.tierFor(config.gamemode, config);
        if (tier == null) {
            if (!config.showUnranked) return null;
            tier = config.tier(ModConfig.UNRANKED);
        } else if (tier.id.equals(ModConfig.UNRANKED) && !config.showUnranked) {
            return null;
        }
        return badge(tier);
    }

    public static Text join(Text badge, Text name, boolean after) {
        MutableText out = Text.empty();
        if (after) return out.append(name).append(" ").append(badge);
        return out.append(badge).append(" ").append(name);
    }

    /** Inserts a badge before the first online player name found near the start of a chat line. */
    public static Text decorateChat(Text message) {
        ModConfig config = PvpHqTiers.config();
        MinecraftClient client = MinecraftClient.getInstance();
        if (!config.enabled || !config.chat || client.getNetworkHandler() == null) return message;
        String plain = message.getString();
        int bestIndex = -1;
        Text bestBadge = null;
        for (PlayerListEntry entry : client.getNetworkHandler().getPlayerList()) {
            String name = entry.getProfile().name();
            if (name == null || name.length() < 3) continue;
            int index = findWord(plain, name);
            if (index < 0 || index > 48 || (bestIndex >= 0 && index >= bestIndex)) continue;
            Text badge = forPlayer(name, entry.getProfile().id());
            if (badge != null) {
                bestIndex = index;
                bestBadge = badge;
            }
        }
        return bestBadge == null ? message : insert(message, bestIndex, bestBadge);
    }

    private static int findWord(String text, String word) {
        for (int i = text.indexOf(word); i >= 0; i = text.indexOf(word, i + 1)) {
            int end = i + word.length();
            boolean startOk = i == 0 || !isNameChar(text.charAt(i - 1))
                    || (i >= 2 && text.charAt(i - 2) == '\u00a7');
            if (startOk && (end == text.length() || !isNameChar(text.charAt(end)))) return i;
        }
        return -1;
    }

    private static boolean isNameChar(char c) {
        return c == '_' || Character.isLetterOrDigit(c);
    }

    /** Splits the styled text at a character position so colours, hovers and clicks survive. */
    private static Text insert(Text message, int position, Text badge) {
        List<String> strings = new ArrayList<>();
        List<Style> styles = new ArrayList<>();
        message.visit((style, string) -> {
            styles.add(style);
            strings.add(string);
            return Optional.empty();
        }, Style.EMPTY);
        MutableText out = Text.empty();
        int seen = 0;
        boolean done = false;
        for (int i = 0; i < strings.size(); i++) {
            String s = strings.get(i);
            if (!done && position < seen + s.length()) {
                int cut = position - seen;
                out.append(Text.literal(s.substring(0, cut)).setStyle(styles.get(i)));
                out.append(badge).append(" ");
                out.append(Text.literal(s.substring(cut)).setStyle(styles.get(i)));
                done = true;
            } else {
                out.append(Text.literal(s).setStyle(styles.get(i)));
            }
            seen += s.length();
        }
        return out;
    }

    public static void clearSkins() {
        Skins.clear();
    }
}
