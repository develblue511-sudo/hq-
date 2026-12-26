package dev.pvphqtiers.mixin;

import dev.pvphqtiers.PvpHqTiers;
import dev.pvphqtiers.Tags;
import dev.pvphqtiers.core.ModConfig;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nametag text for the BEFORE and AFTER positions. Vanilla still decides range and visibility. */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/entity/Entity;Lnet/minecraft/client/render/entity/state/EntityRenderState;F)V",
            at = @At("TAIL"))
    private void pvphq$tagName(Entity entity, EntityRenderState state, float tickProgress, CallbackInfo ci) {
        if (!(entity instanceof PlayerEntity player) || state.displayName == null) return;
        ModConfig config = PvpHqTiers.config();
        if (!config.nametags || config.position == ModConfig.Position.ABOVE) return;
        // Server NPCs are not in the player list.
        if (!PvpHqTiers.isOnline(player.getUuid())) return;
        Text badge = Tags.forPlayer(player.getName().getString(), player.getUuid());
        if (badge != null) {
            state.displayName = Tags.join(badge, state.displayName, config.position == ModConfig.Position.AFTER);
        }
    }
}
