package com.klober.klobertrims.client.render;

import com.klober.klobertrims.client.net.TrimSyncClient;
import com.klober.klobertrims.client.trim.TrimCatalog;
import com.klober.klobertrims.trim.ArmorSlot;
import com.klober.klobertrims.trim.KloberConfig;
import com.klober.klobertrims.trim.TrimSelection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.MaterialAssetGroup;
import net.minecraft.world.item.equipment.trim.TrimPattern;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Turns a player's cosmetic selection into a temporary item stack with a trim component. The
 * original stack is never touched: the render state simply receives a copy, so inventory data,
 * durability, enchantments and real trims stay exactly as the server sent them.
 */
public final class TrimRenderer {
	private static final Map<Integer, Holder<TrimMaterial>> CUSTOM_MATERIALS = new ConcurrentHashMap<>();

	/** Applies every enabled cosmetic trim to an avatar render state. Called once per frame. */
	public static void applyToState(UUID player, AvatarRenderState state) {
		if (player == null || state == null) {
			return;
		}
		KloberConfig config = TrimSyncClient.configFor(player);
		if (config == null || !config.globalEnabled()) {
			return;
		}
		state.headEquipment = apply(state.headEquipment, ArmorSlot.HELMET, config);
		state.chestEquipment = apply(state.chestEquipment, ArmorSlot.CHESTPLATE, config);
		state.legsEquipment = apply(state.legsEquipment, ArmorSlot.LEGGINGS, config);
		state.feetEquipment = apply(state.feetEquipment, ArmorSlot.BOOTS, config);
	}

	private static ItemStack apply(ItemStack stack, ArmorSlot slot, KloberConfig config) {
		if (stack == null || stack.isEmpty()) {
			return stack;
		}
		// A real trim always wins. We never replace or hide data the server actually sent.
		if (stack.get(DataComponents.TRIM) != null) {
			return stack;
		}
		TrimSelection selection = config.get(slot);
		if (!selection.isActive() || !TrimCatalog.isKnownPattern(selection.patternId())) {
			return stack;
		}
		if (!selection.customColor() && !TrimCatalog.isKnownMaterial(selection.materialId())) {
			return stack;
		}
		Holder<TrimPattern> pattern = pattern(selection.patternId());
		if (pattern == null) {
			return stack;
		}
		Holder<TrimMaterial> material = selection.customColor()
				? customMaterial(selection.rgb())
				: material(selection.materialId());
		if (material == null) {
			return stack;
		}
		ItemStack copy = stack.copy();
		copy.set(DataComponents.TRIM, new ArmorTrim(material, pattern));
		return copy;
	}

	private static Holder<TrimPattern> pattern(String id) {
		Registry<TrimPattern> registry = registry(Registries.TRIM_PATTERN);
		if (registry == null) {
			return null;
		}
		Identifier identifier = Identifier.tryParse(id);
		if (identifier == null) {
			return null;
		}
		Optional<Holder.Reference<TrimPattern>> holder = registry.get(identifier);
		return holder.<Holder<TrimPattern>>map(value -> value).orElse(null);
	}

	private static Holder<TrimMaterial> material(String id) {
		Registry<TrimMaterial> registry = registry(Registries.TRIM_MATERIAL);
		if (registry == null) {
			return null;
		}
		Identifier identifier = Identifier.tryParse(id);
		if (identifier == null) {
			return null;
		}
		Optional<Holder.Reference<TrimMaterial>> holder = registry.get(identifier);
		return holder.<Holder<TrimMaterial>>map(value -> value).orElse(null);
	}

	private static Holder<TrimMaterial> customMaterial(int rgb) {
		return CUSTOM_MATERIALS.computeIfAbsent(rgb & 0xFFFFFF, color -> Holder.direct(new TrimMaterial(
				nearestMaterialGroup(color),
				Component.literal("KloberTrims #" + String.format("%06X", color))
		)));
	}

	private record Swatch(int color, MaterialAssetGroup group) {
	}

	private static MaterialAssetGroup nearestMaterialGroup(int rgb) {
		Swatch[] swatches = {
				new Swatch(0xE3D4B4, MaterialAssetGroup.QUARTZ), new Swatch(0xD8D8D8, MaterialAssetGroup.IRON),
				new Swatch(0x4A3A36, MaterialAssetGroup.NETHERITE), new Swatch(0x971607, MaterialAssetGroup.REDSTONE),
				new Swatch(0xB4684D, MaterialAssetGroup.COPPER), new Swatch(0xFFCF42, MaterialAssetGroup.GOLD),
				new Swatch(0x2EAD55, MaterialAssetGroup.EMERALD), new Swatch(0x55D6D1, MaterialAssetGroup.DIAMOND),
				new Swatch(0x2446A8, MaterialAssetGroup.LAPIS), new Swatch(0x9B5DCE, MaterialAssetGroup.AMETHYST),
				new Swatch(0xD46B44, MaterialAssetGroup.RESIN)
		};
		int red = (rgb >> 16) & 0xFF;
		int green = (rgb >> 8) & 0xFF;
		int blue = rgb & 0xFF;
		int bestDistance = Integer.MAX_VALUE;
		MaterialAssetGroup best = MaterialAssetGroup.IRON;
		for (Swatch swatch : swatches) {
			int color = swatch.color();
			int dr = red - ((color >> 16) & 0xFF);
			int dg = green - ((color >> 8) & 0xFF);
			int db = blue - (color & 0xFF);
			int distance = dr * dr + dg * dg + db * db;
			if (distance < bestDistance) {
				bestDistance = distance;
				best = swatch.group();
			}
		}
		return best;
	}

	private static <T> Registry<T> registry(net.minecraft.resources.ResourceKey<? extends Registry<T>> key) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) {
			return null;
		}
		return level.registryAccess().lookupOrThrow(key);
	}

	private TrimRenderer() {
	}
}
