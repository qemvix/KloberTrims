package com.klober.klobertrims.mixin.client;

import com.klober.klobertrims.client.render.CustomPalettes;
import net.minecraft.client.resources.palette.Palette;
import net.minecraft.client.resources.palette.PaletteMapping;
import net.minecraft.client.resources.palette.PalettedTextureManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.function.BiFunction;

/**
 * Teaches the paletted texture manager about {@code klobertrims:custom/<hex>} palette ids. The
 * vanilla reload method installs a palette-mapping function; we wrap it once so custom colours are
 * resolved lazily while every vanilla palette still goes through the original cache.
 */
@Mixin(PalettedTextureManager.class)
public abstract class PalettedTextureManagerMixin {
	@Shadow
	private BiFunction<Identifier, Identifier, PaletteMapping> paletteMappings;

	@Inject(method = "lambda$reload$0", at = @At("RETURN"))
	private void klobertrims$wrapPaletteMappings(Map<Identifier, Palette> palettes, CallbackInfo ci) {
		BiFunction<Identifier, Identifier, PaletteMapping> vanilla = this.paletteMappings;
		if (vanilla == null) {
			return;
		}
		this.paletteMappings = (basePalette, palette) -> {
			if (CustomPalettes.isCustom(palette)) {
				PaletteMapping mapping = CustomPalettes.mapping(basePalette, palette, palettes);
				if (mapping != null) {
					return mapping;
				}
			}
			return vanilla.apply(basePalette, palette);
		};
	}
}
