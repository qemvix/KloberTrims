package com.klober.klobertrims.client.trim;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * The vanilla trim patterns and materials offered by the editor. Keeping this list explicit means
 * the client never renders an arbitrary, server-supplied pattern or material id.
 */
public final class TrimCatalog {
	public record Pattern(String id, Item icon) {
		public String translationKey() {
			int colon = id.indexOf(':');
			return "trim_pattern." + (colon >= 0 ? id.substring(0, colon) : "minecraft") + "." + (colon >= 0 ? id.substring(colon + 1) : id);
		}
	}

	public record Material(String id, Item icon) {
		public String translationKey() {
			int colon = id.indexOf(':');
			return "trim_material." + (colon >= 0 ? id.substring(0, colon) : "minecraft") + "." + (colon >= 0 ? id.substring(colon + 1) : id);
		}
	}

	public static final List<Pattern> PATTERNS = List.of(
			new Pattern("minecraft:sentry", Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE),
			new Pattern("minecraft:dune", Items.DUNE_ARMOR_TRIM_SMITHING_TEMPLATE),
			new Pattern("minecraft:coast", Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE),
			new Pattern("minecraft:wild", Items.WILD_ARMOR_TRIM_SMITHING_TEMPLATE),
			new Pattern("minecraft:ward", Items.WARD_ARMOR_TRIM_SMITHING_TEMPLATE),
			new Pattern("minecraft:eye", Items.EYE_ARMOR_TRIM_SMITHING_TEMPLATE),
			new Pattern("minecraft:vex", Items.VEX_ARMOR_TRIM_SMITHING_TEMPLATE),
			new Pattern("minecraft:tide", Items.TIDE_ARMOR_TRIM_SMITHING_TEMPLATE),
			new Pattern("minecraft:snout", Items.SNOUT_ARMOR_TRIM_SMITHING_TEMPLATE),
			new Pattern("minecraft:rib", Items.RIB_ARMOR_TRIM_SMITHING_TEMPLATE),
			new Pattern("minecraft:spire", Items.SPIRE_ARMOR_TRIM_SMITHING_TEMPLATE),
			new Pattern("minecraft:wayfinder", Items.WAYFINDER_ARMOR_TRIM_SMITHING_TEMPLATE),
			new Pattern("minecraft:shaper", Items.SHAPER_ARMOR_TRIM_SMITHING_TEMPLATE),
			new Pattern("minecraft:silence", Items.SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE),
			new Pattern("minecraft:raiser", Items.RAISER_ARMOR_TRIM_SMITHING_TEMPLATE),
			new Pattern("minecraft:host", Items.HOST_ARMOR_TRIM_SMITHING_TEMPLATE),
			new Pattern("minecraft:flow", Items.FLOW_ARMOR_TRIM_SMITHING_TEMPLATE),
			new Pattern("minecraft:bolt", Items.BOLT_ARMOR_TRIM_SMITHING_TEMPLATE)
	);

	public static final List<Material> MATERIALS = List.of(
			new Material("minecraft:quartz", Items.QUARTZ),
			new Material("minecraft:iron", Items.IRON_INGOT),
			new Material("minecraft:netherite", Items.NETHERITE_INGOT),
			new Material("minecraft:redstone", Items.REDSTONE),
			new Material("minecraft:copper", Items.COPPER_INGOT),
			new Material("minecraft:gold", Items.GOLD_INGOT),
			new Material("minecraft:emerald", Items.EMERALD),
			new Material("minecraft:diamond", Items.DIAMOND),
			new Material("minecraft:lapis", Items.LAPIS_LAZULI),
			new Material("minecraft:amethyst", Items.AMETHYST_SHARD),
			new Material("minecraft:resin", Items.RESIN_BRICK)
	);

	public static boolean isKnownPattern(String id) {
		for (Pattern pattern : PATTERNS) {
			if (pattern.id().equals(id)) {
				return true;
			}
		}
		return false;
	}

	public static boolean isKnownMaterial(String id) {
		for (Material material : MATERIALS) {
			if (material.id().equals(id)) {
				return true;
			}
		}
		return false;
	}

	private TrimCatalog() {
	}
}
