package dev.pvphqtiers.mixin;

import dev.pvphqtiers.PvpHqTiers;
import dev.pvphqtiers.Tags;
import dev.pvphqtiers.core.ModConfig;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Vanilla measures this text for the column width, so alignment stays correct. */
@Mixin(PlayerListHud.class)
public abstract class PlayerListHudMixin {
    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true)
    private void pvphq$tagEntry(PlayerListEntry entry, CallbackInfoReturnable<Text> cir) {
        ModConfig config = PvpHqTiers.config();
        if (!config.tabList) return;
        Text badge = Tags.forPlayer(entry.getProfile().name(), entry.getProfile().id());
        if (badge != null) {
            cir.setReturnValue(Tags.join(badge, cir.getReturnValue(), config.position == ModConfig.Position.AFTER));
        }
    }
}
