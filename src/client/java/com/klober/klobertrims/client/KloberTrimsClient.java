package com.klober.klobertrims.client;

import com.klober.klobertrims.KloberTrims;
import com.klober.klobertrims.client.net.TrimSyncClient;
import com.klober.klobertrims.client.screen.TrimEditorScreen;
import com.klober.klobertrims.config.ConfigManager;
import com.klober.klobertrims.trim.ArmorSlot;
import com.klober.klobertrims.trim.KloberConfig;
import com.klober.klobertrims.trim.TrimSelection;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class KloberTrimsClient implements ClientModInitializer {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(KloberTrims.id("main"));

	public static final KeyMapping OPEN_MENU = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.klobertrims.open", VersionKeyMapping.KEYBOARD_TYPE, InputConstants.KEY_K, CATEGORY));
	public static final KeyMapping TOGGLE_ALL = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.klobertrims.toggle_all", VersionKeyMapping.KEYBOARD_TYPE, InputConstants.KEY_J, CATEGORY));
	public static final KeyMapping TOGGLE_HELMET = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.klobertrims.toggle_helmet", VersionKeyMapping.KEYBOARD_TYPE, InputConstants.KEY_LBRACKET, CATEGORY));
	public static final KeyMapping TOGGLE_CHEST = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.klobertrims.toggle_chestplate", VersionKeyMapping.KEYBOARD_TYPE, InputConstants.KEY_RBRACKET, CATEGORY));
	public static final KeyMapping TOGGLE_LEGGINGS = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.klobertrims.toggle_leggings", VersionKeyMapping.KEYBOARD_TYPE, InputConstants.KEY_SEMICOLON, CATEGORY));
	public static final KeyMapping TOGGLE_BOOTS = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.klobertrims.toggle_boots", VersionKeyMapping.KEYBOARD_TYPE, InputConstants.KEY_APOSTROPHE, CATEGORY));

	@Override
	public void onInitializeClient() {
		TrimSyncClient.register();
		ClientTickEvents.END_CLIENT_TICK.register(KloberTrimsClient::tick);
	}

	private static void tick(Minecraft client) {
		while (OPEN_MENU.consumeClick()) {
			if (client.player != null) {
				VersionScreenOpen.open(client, new TrimEditorScreen());
			}
		}
		while (TOGGLE_ALL.consumeClick()) {
			edit(client, config -> {
				config.setGlobalEnabled(!config.globalEnabled());
				message(client, config.globalEnabled() ? "klobertrims.toggle.all_on" : "klobertrims.toggle.all_off");
			});
		}
		toggle(client, TOGGLE_HELMET, ArmorSlot.HELMET);
		toggle(client, TOGGLE_CHEST, ArmorSlot.CHESTPLATE);
		toggle(client, TOGGLE_LEGGINGS, ArmorSlot.LEGGINGS);
		toggle(client, TOGGLE_BOOTS, ArmorSlot.BOOTS);
	}

	private static void toggle(Minecraft client, KeyMapping key, ArmorSlot slot) {
		while (key.consumeClick()) {
			edit(client, config -> {
				TrimSelection current = config.get(slot);
				boolean enable = !current.hasPattern() || !current.enabled();
				if (!current.hasPattern()) {
					current = TrimSelection.vanilla("minecraft:sentry", "minecraft:gold");
				}
				TrimSelection updated = current.withEnabled(enable);
				config.set(slot, updated);
				message(client, updated.enabled()
						? "klobertrims.toggle.piece_on"
						: "klobertrims.toggle.piece_off");
			});
		}
	}

	private static void edit(Minecraft client, java.util.function.Consumer<KloberConfig> action) {
		if (client.player == null) {
			return;
		}
		KloberConfig config = ConfigManager.get(client.player.getUUID());
		action.accept(config);
		ConfigManager.save();
		TrimSyncClient.pushLocal();
	}

	private static void message(Minecraft client, String key) {
		if (client.player != null) {
			client.player.sendOverlayMessage(Component.translatable(key));
		}
	}
}
