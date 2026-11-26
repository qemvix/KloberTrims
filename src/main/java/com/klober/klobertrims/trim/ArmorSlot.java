package com.klober.klobertrims.trim;

import java.util.Locale;

/**
 * The four armor slots that can carry a cosmetic trim.
 */
public enum ArmorSlot {
	HELMET,
	CHESTPLATE,
	LEGGINGS,
	BOOTS;

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static ArmorSlot byId(String id) {
		if (id == null) {
			return null;
		}
		for (ArmorSlot slot : values()) {
			if (slot.id().equals(id)) {
				return slot;
			}
		}
		return null;
	}
}
