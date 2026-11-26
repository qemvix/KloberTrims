package com.klober.klobertrims.net;

import com.klober.klobertrims.KloberTrims;
import com.klober.klobertrims.config.ConfigManager;
import com.klober.klobertrims.trim.KloberConfig;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Optional server-side relay. The server stores nothing about real armor; it only caches the last
 * cosmetic JSON each modded player shared and forwards it to other handshaken modded clients.
 *
 * <p>Vanilla clients are never in {@link #MODDED_CLIENTS}, therefore they never receive a
 * KloberTrims payload and cannot render or be affected by cosmetic trims.</p>
 */
public final class TrimSyncServer {
	private static final int MAX_JSON_LENGTH = 16 * 1024;
	private static final int RATE_WINDOW_MS = 10_000;
	private static final int MAX_UPDATES_PER_WINDOW = 40;

	private static final Map<UUID, String> SHARED_STATE = new ConcurrentHashMap<>();
	private static final Set<UUID> MODDED_CLIENTS = ConcurrentHashMap.newKeySet();
	private static final Map<UUID, RateWindow> RATE = new ConcurrentHashMap<>();

	private TrimSyncServer() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(TrimStatePayload.TYPE, TrimStatePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(TrimClearPayload.TYPE, TrimClearPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(TrimHelloPayload.TYPE, TrimHelloPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(TrimUpdatePayload.TYPE, TrimUpdatePayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(TrimHelloPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			if (payload.protocolVersion() != TrimHelloPayload.PROTOCOL_VERSION) {
				KloberTrims.LOGGER.debug("Ignoring KloberTrims handshake with protocol {}", payload.protocolVersion());
				return;
			}
			MODDED_CLIENTS.add(player.getUUID());
			sendSnapshot(player);
		});

		ServerPlayNetworking.registerGlobalReceiver(TrimUpdatePayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			UUID sender = player.getUUID();
			if (!MODDED_CLIENTS.contains(sender) || !allowUpdate(sender)) {
				return;
			}
			String json = payload.json();
			if (json == null || json.length() > MAX_JSON_LENGTH) {
				return;
			}
			KloberConfig parsed = ConfigManager.fromJson(json);
			if (parsed == null) {
				return;
			}

			if (!parsed.shareWithOthers()) {
				boolean hadState = SHARED_STATE.remove(sender) != null;
				if (hadState) {
					broadcastClear(player, sender);
				}
				return;
			}

			SHARED_STATE.put(sender, json);
			broadcastState(player, sender, json);
		});

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			UUID id = handler.player.getUUID();
			MODDED_CLIENTS.remove(id);
			RATE.remove(id);
			if (SHARED_STATE.remove(id) != null) {
				for (ServerPlayer other : server.getPlayerList().getPlayers()) {
					if (MODDED_CLIENTS.contains(other.getUUID()) && !other.getUUID().equals(id)) {
						ServerPlayNetworking.send(other, new TrimClearPayload(id.toString()));
					}
				}
			}
		});

		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			SHARED_STATE.clear();
			MODDED_CLIENTS.clear();
			RATE.clear();
		});
	}

	private static void sendSnapshot(ServerPlayer receiver) {
		UUID receiverId = receiver.getUUID();
		for (Map.Entry<UUID, String> entry : SHARED_STATE.entrySet()) {
			if (!entry.getKey().equals(receiverId)) {
				ServerPlayNetworking.send(receiver, new TrimStatePayload(entry.getKey().toString(), entry.getValue()));
			}
		}
	}

	private static void broadcastState(ServerPlayer sender, UUID owner, String json) {
		TrimStatePayload payload = new TrimStatePayload(owner.toString(), json);
		for (ServerPlayer other : sender.level().getServer().getPlayerList().getPlayers()) {
			if (!other.getUUID().equals(owner) && MODDED_CLIENTS.contains(other.getUUID())) {
				ServerPlayNetworking.send(other, payload);
			}
		}
	}

	private static void broadcastClear(ServerPlayer sender, UUID owner) {
		TrimClearPayload payload = new TrimClearPayload(owner.toString());
		for (ServerPlayer other : sender.level().getServer().getPlayerList().getPlayers()) {
			if (!other.getUUID().equals(owner) && MODDED_CLIENTS.contains(other.getUUID())) {
				ServerPlayNetworking.send(other, payload);
			}
		}
	}

	private static boolean allowUpdate(UUID player) {
		long now = System.currentTimeMillis();
		RateWindow window = RATE.computeIfAbsent(player, id -> new RateWindow(now));
		synchronized (window) {
			if (now - window.start > RATE_WINDOW_MS) {
				window.start = now;
				window.count = 0;
			}
			return ++window.count <= MAX_UPDATES_PER_WINDOW;
		}
	}

	private static final class RateWindow {
		private long start;
		private int count;

		private RateWindow(long start) {
			this.start = start;
		}
	}
}
