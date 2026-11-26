package com.klober.klobertrims.trim;

import java.util.EnumMap;
import java.util.Map;

/**
 * One player's cosmetic trim settings. Mirrored on the server for mod-to-mod relay only; it is
 * never attached to an ItemStack or sent to vanilla clients.
 */
public final class KloberConfig {
	public static final int SCHEMA_VERSION = 1;

	private int schema = SCHEMA_VERSION;
	private boolean globalEnabled = true;
	private boolean shareWithOthers = true;
	private Map<ArmorSlot, TrimSelection> pieces = defaults();

	public KloberConfig() {
	}

	public static KloberConfig createDefault() {
		return new KloberConfig();
	}

	private static Map<ArmorSlot, TrimSelection> defaults() {
		Map<ArmorSlot, TrimSelection> map = new EnumMap<>(ArmorSlot.class);
		for (ArmorSlot slot : ArmorSlot.values()) {
			map.put(slot, TrimSelection.none());
		}
		return map;
	}

	public int schema() {
		return schema;
	}

	public boolean globalEnabled() {
		return globalEnabled;
	}

	public void setGlobalEnabled(boolean globalEnabled) {
		this.globalEnabled = globalEnabled;
	}

	public boolean shareWithOthers() {
		return shareWithOthers;
	}

	public void setShareWithOthers(boolean shareWithOthers) {
		this.shareWithOthers = shareWithOthers;
	}

	public TrimSelection get(ArmorSlot slot) {
		TrimSelection selection = pieces == null ? null : pieces.get(slot);
		return selection == null ? TrimSelection.none() : selection;
	}

	public void set(ArmorSlot slot, TrimSelection selection) {
		if (pieces == null) {
			pieces = defaults();
		}
		pieces.put(slot, selection == null ? TrimSelection.none() : selection);
	}

	/** Copies the same selection to every slot (the "apply to all" action). */
	public void applyToAll(TrimSelection selection) {
		for (ArmorSlot slot : ArmorSlot.values()) {
			set(slot, selection);
		}
	}

	public Map<ArmorSlot, TrimSelection> pieces() {
		if (pieces == null) {
			pieces = defaults();
		}
		return pieces;
	}

	public KloberConfig copy() {
		KloberConfig copy = new KloberConfig();
		copy.schema = schema;
		copy.globalEnabled = globalEnabled;
		copy.shareWithOthers = shareWithOthers;
		copy.pieces = new EnumMap<>(ArmorSlot.class);
		for (ArmorSlot slot : ArmorSlot.values()) {
			copy.pieces.put(slot, get(slot));
		}
		return copy;
	}

	/** Repairs fields that may be missing in hand-edited or older JSON files. */
	public void sanitize() {
		if (schema <= 0 || schema > SCHEMA_VERSION) {
			schema = SCHEMA_VERSION;
		}
		if (pieces == null) {
			pieces = defaults();
		}
		for (ArmorSlot slot : ArmorSlot.values()) {
			TrimSelection selection = pieces.get(slot);
			if (selection == null) {
				pieces.put(slot, TrimSelection.none());
			} else {
				pieces.put(slot, new TrimSelection(
						selection.enabled(),
						selection.patternId(),
						selection.materialId(),
						selection.rgb(),
						selection.customColor()
				));
			}
		}
	}
}
