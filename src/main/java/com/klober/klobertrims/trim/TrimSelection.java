package com.klober.klobertrims.trim;

import java.util.Objects;

/**
 * A cosmetic trim selection. This is deliberately independent of Minecraft classes so it can be
 * serialized to disk and sent over the network without touching real item components.
 *
 * <p>{@code patternId} is a resource location such as {@code minecraft:sentry}. An empty pattern
 * means "no trim". A selection is either a vanilla material ({@code customColor == false}) or a
 * custom RGB colour ({@code customColor == true}).</p>
 */
public record TrimSelection(boolean enabled, String patternId, String materialId, int rgb, boolean customColor) {
	public static final String NONE = "";

	public TrimSelection {
		patternId = patternId == null ? NONE : patternId;
		materialId = materialId == null ? "" : materialId;
		rgb &= 0xFFFFFF;
	}

	public static TrimSelection none() {
		return new TrimSelection(false, NONE, "", 0xFFFFFF, false);
	}

	public static TrimSelection vanilla(String patternId, String materialId) {
		return new TrimSelection(true, patternId, materialId, 0xFFFFFF, false);
	}

	public static TrimSelection custom(String patternId, int rgb) {
		return new TrimSelection(true, patternId, "", rgb & 0xFFFFFF, true);
	}

	public boolean hasPattern() {
		return !patternId.isBlank();
	}

	public boolean isActive() {
		return enabled && hasPattern();
	}

	/** Returns a copy with the enabled flag changed. */
	public TrimSelection withEnabled(boolean value) {
		return new TrimSelection(value, patternId, materialId, rgb, customColor);
	}

	public TrimSelection withPattern(String pattern) {
		return new TrimSelection(true, pattern, materialId, rgb, customColor);
	}

	public TrimSelection withVanillaMaterial(String material) {
		return new TrimSelection(true, patternId, material, rgb, false);
	}

	public TrimSelection withCustomColor(int color) {
		return new TrimSelection(true, patternId, "", color & 0xFFFFFF, true);
	}

	public String colorHex() {
		return String.format("#%06X", rgb & 0xFFFFFF);
	}

	public static int parseHex(String text) {
		Objects.requireNonNull(text, "text");
		String cleaned = text.trim();
		if (cleaned.startsWith("#")) {
			cleaned = cleaned.substring(1);
		}
		if (!cleaned.matches("(?i)[0-9a-f]{6}")) {
			throw new IllegalArgumentException("HEX colours must contain exactly 6 hexadecimal digits");
		}
		return Integer.parseInt(cleaned, 16) & 0xFFFFFF;
	}

	public static boolean isValidHex(String text) {
		try {
			parseHex(text);
			return true;
		} catch (RuntimeException e) {
			return false;
		}
	}
}
