package com.klober.klobertrims.client.net;

import com.klober.klobertrims.config.ConfigManager;
import com.klober.klobertrims.net.TrimClearPayload;
import com.klober.klobertrims.net.TrimHelloPayload;
import com.klober.klobertrims.net.TrimStatePayload;
import com.klober.klobertrims.net.TrimUpdatePayload;
import com.klober.klobertrims.trim.KloberConfig;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client half of the optional relay. If the server does not advertise the KloberTrims channels
 * (vanilla server, or a server without the mod) every send is skipped, so nothing breaks.
 */
public final class TrimSyncClient {
	private static final Map<UUID, KloberConfig> REMOTE = new ConcurrentHashMap<>();

	private TrimSyncClient() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(TrimStatePayload.TYPE, (payload, context) -> {
			UUID owner = parseUuid(payload.owner());
			if (owner == null || isLocal(owner)) {
				return;
			}
			KloberConfig config = ConfigManager.fromJson(payload.json());
			if (config != null && config.shareWithOthers()) {
				REMOTE.put(owner, config);
			} else {
				REMOTE.remove(owner);
			}
		});

		ClientPlayNetworking.registerGlobalReceiver(TrimClearPayload.TYPE, (payload, context) -> {
			UUID owner = parseUuid(payload.owner());
			if (owner != null) {
				REMOTE.remove(owner);
			}
		});

		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			REMOTE.clear();
			if (ClientPlayNetworking.canSend(TrimHelloPayload.TYPE)) {
				ClientPlayNetworking.send(new TrimHelloPayload(TrimHelloPayload.PROTOCOL_VERSION));
				// Publish the saved local selection on join; without this, other users would only
				// see trims after the player makes a new edit in the current session.
				pushLocal();
			}
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> REMOTE.clear());
	}

	/** Called after any local edit. No-op when the server does not support the mod. */
	public static void pushLocal() {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null) {
			return;
		}
		KloberConfig config = ConfigManager.get(client.player.getUUID());
		ConfigManager.save();
		if (ClientPlayNetworking.canSend(TrimUpdatePayload.TYPE)) {
			ClientPlayNetworking.send(new TrimUpdatePayload(ConfigManager.toJson(config)));
		}
	}

	public static KloberConfig configFor(UUID player) {
		if (player == null) {
			return null;
		}
		if (isLocal(player)) {
			return ConfigManager.get(player);
		}
		return REMOTE.get(player);
	}

	public static Map<UUID, KloberConfig> remote() {
		return REMOTE;
	}

	private static boolean isLocal(UUID id) {
		Minecraft client = Minecraft.getInstance();
		return client.player != null && client.player.getUUID().equals(id);
	}

	private static UUID parseUuid(String text) {
		try {
			return UUID.fromString(text);
		} catch (RuntimeException e) {
			return null;
		}
	}
}
