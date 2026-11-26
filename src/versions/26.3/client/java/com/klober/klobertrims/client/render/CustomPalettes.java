package com.klober.klobertrims.client.render;

import com.klober.klobertrims.KloberTrims;
import net.minecraft.client.resources.palette.Palette;
import net.minecraft.client.resources.palette.PaletteMapping;
import net.minecraft.resources.Identifier;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Builds a palette mapping for an arbitrary RGB colour. Vanilla trim textures are greyscale and
 * are recoloured at atlas-build time by {@code PalettedTextureManager}. The synthetic palette id
 * {@code klobertrims:custom/<hex>} is recognised by {@code PalettedTextureManagerMixin}, which
 * delegates the actual mapping to this class.
 */
public final class CustomPalettes {
	private static final String PREFIX = "custom/";
	private static final Map<String, PaletteMapping> CACHE = new ConcurrentHashMap<>();

	public static Identifier idFor(int rgb) {
		return KloberTrims.id(PREFIX + String.format("%06x", rgb & 0xFFFFFF));
	}

	public static boolean isCustom(Identifier palette) {
		return palette != null
				&& KloberTrims.MOD_ID.equals(palette.getNamespace())
				&& palette.getPath().startsWith(PREFIX);
	}

	/**
	 * @return a mapping, or {@code null} when the id is not a valid custom palette or the base
	 *         palette is not available (in which case the caller should fall back to vanilla).
	 */
	public static PaletteMapping mapping(Identifier basePalette, Identifier palette, Map<Identifier, Palette> palettes) {
		int rgb = parseRgb(palette);
		if (rgb < 0 || palettes == null) {
			return null;
		}
		Palette base = palettes.get(basePalette);
		if (base == null || base.isEmpty()) {
			return null;
		}
		String key = basePalette + "|" + rgb;
		return CACHE.computeIfAbsent(key, ignored -> build(base, rgb));
	}

	private static PaletteMapping build(Palette base, int rgb) {
		int red = (rgb >> 16) & 0xFF;
		int green = (rgb >> 8) & 0xFF;
		int blue = rgb & 0xFF;
		int[] colors = new int[base.size()];
		for (int i = 0; i < colors.length; i++) {
			int source = base.get(i);
			int alpha = (source >>> 24) & 0xFF;
			double luminance = (0.2126 * ((source >> 16) & 0xFF)
					+ 0.7152 * ((source >> 8) & 0xFF)
					+ 0.0722 * (source & 0xFF)) / 255.0;
			// Keep a little of the base colour so the darkest pixels do not become pure black.
			double factor = 0.28 + 0.72 * luminance;
			int r = clamp((int) Math.round(red * factor));
			int g = clamp((int) Math.round(green * factor));
			int b = clamp((int) Math.round(blue * factor));
			colors[i] = (alpha << 24) | (r << 16) | (g << 8) | b;
		}
		return PaletteMapping.create(base, Palette.of(colors));
	}

	private static int clamp(int value) {
		return Math.max(0, Math.min(255, value));
	}

	private static int parseRgb(Identifier palette) {
		if (!isCustom(palette)) {
			return -1;
		}
		String hex = palette.getPath().substring(PREFIX.length());
		if (hex.length() != 6) {
			return -1;
		}
		try {
			return Integer.parseInt(hex, 16) & 0xFFFFFF;
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	private CustomPalettes() {
	}
}
