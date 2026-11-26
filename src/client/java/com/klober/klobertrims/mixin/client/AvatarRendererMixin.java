package com.klober.klobertrims.mixin.client;

import com.klober.klobertrims.client.render.TrimRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies cosmetic trims to the render state only. The entity's real equipment is never modified,
 * so the server, other players and the inventory screen all keep seeing the untouched stack.
 */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
	@Inject(
			method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
			at = @At("TAIL")
	)
	private void klobertrims$applyCosmeticTrim(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
		TrimRenderer.applyToState(entity.getUUID(), state);
	}
}
