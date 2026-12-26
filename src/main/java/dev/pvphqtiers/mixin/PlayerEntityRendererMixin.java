package dev.pvphqtiers.mixin;

import dev.pvphqtiers.PvpHqTiers;
import dev.pvphqtiers.Tags;
import dev.pvphqtiers.core.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The ABOVE position. Vanilla draws "playerName" (the below-name score line) first and
 * displayName one line higher, so an empty score slot can hold the name under the badge.
 */
@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerEntityRendererMixin {
    @Inject(method = "renderLabelIfPresent(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V",
            at = @At("HEAD"), require = 0)
    private void pvphq$tagAbove(PlayerEntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue,
                                CameraRenderState camera, CallbackInfo ci) {
        ModConfig config = PvpHqTiers.config();
        MinecraftClient client = MinecraftClient.getInstance();
        if (!config.nametags || config.position != ModConfig.Position.ABOVE || state.displayName == null
                || client.world == null || client.getNetworkHandler() == null) return;
        Entity entity = client.world.getEntityById(state.id);
        if (entity == null) return;
        PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(entity.getUuid());
        if (entry == null) return;
        Text badge = Tags.forPlayer(entry.getProfile().name(), entity.getUuid());
        if (badge == null) return;
        if (state.playerName == null) {
            state.playerName = state.displayName;
            state.displayName = badge;
        } else {
            // A score line is already there, so fall back to putting the badge before the name.
            state.displayName = Tags.join(badge, state.displayName, false);
        }
    }
}
