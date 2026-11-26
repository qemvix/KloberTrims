package com.klober.klobertrims.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.klober.klobertrims.KloberTrims;
import com.klober.klobertrims.trim.KloberConfig;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Local JSON persistence. The file lives at {@code config/klobertrims.json} and is keyed by player
 * UUID so that several accounts on one installation keep separate settings.
 */
public final class ConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final Type FILE_TYPE = new TypeToken<StoredFile>() { }.getType();

	private static StoredFile data = new StoredFile();
	private static Path file;
	private static boolean loaded;

	private ConfigManager() {
	}

	public static synchronized void init() {
		if (loaded) {
			return;
		}
		loaded = true;
		file = FabricLoader.getInstance().getConfigDir().resolve("klobertrims.json");
		load();
	}

	public static synchronized KloberConfig get(UUID player) {
		init();
		if (player == null) {
			return KloberConfig.createDefault();
		}
		KloberConfig config = data.players.computeIfAbsent(player.toString(), key -> KloberConfig.createDefault());
		config.sanitize();
		return config;
	}

	public static synchronized void set(UUID player, KloberConfig config) {
		init();
		if (player == null || config == null) {
			return;
		}
		config.sanitize();
		data.players.put(player.toString(), config.copy());
	}

	public static synchronized Map<UUID, KloberConfig> all() {
		init();
		Map<UUID, KloberConfig> result = new LinkedHashMap<>();
		for (Map.Entry<String, KloberConfig> entry : data.players.entrySet()) {
			try {
				UUID id = UUID.fromString(entry.getKey());
				KloberConfig config = entry.getValue();
				config.sanitize();
				result.put(id, config);
			} catch (IllegalArgumentException ignored) {
				// Ignore hand-edited garbage keys instead of failing to load everything.
			}
		}
		return result;
	}

	public static synchronized void save() {
		init();
		if (file == null) {
			return;
		}
		try {
			Files.createDirectories(file.getParent());
			Path temp = file.resolveSibling("klobertrims.json.tmp");
			try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
				GSON.toJson(data, FILE_TYPE, writer);
			}
			try {
				Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (IOException atomicUnsupported) {
				Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			KloberTrims.LOGGER.error("Could not save KloberTrims configuration", e);
		}
	}

	private static void load() {
		if (file == null || !Files.exists(file)) {
			data = new StoredFile();
			return;
		}
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			StoredFile parsed = GSON.fromJson(reader, FILE_TYPE);
			if (parsed != null) {
				data = parsed;
			}
		} catch (IOException | JsonParseException e) {
			KloberTrims.LOGGER.error("Could not read {}, keeping a backup and starting fresh", file, e);
			try {
				Files.copy(file, file.resolveSibling("klobertrims.json.broken-" + Instant.now().toEpochMilli()),
						StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException ignored) {
				// Best effort only.
			}
			data = new StoredFile();
		}
		if (data.players == null) {
			data.players = new LinkedHashMap<>();
		}
	}

	/** JSON used by the sync payloads. */
	public static String toJson(KloberConfig config) {
		return GSON.toJson(config);
	}

	public static KloberConfig fromJson(String json) {
		try {
			KloberConfig config = GSON.fromJson(json, KloberConfig.class);
			if (config == null) {
				return null;
			}
			config.sanitize();
			return config;
		} catch (RuntimeException e) {
			KloberTrims.LOGGER.warn("Rejected malformed trim sync payload", e);
			return null;
		}
	}

	public static Path file() {
		init();
		return file;
	}

	private static final class StoredFile {
		int schema = 1;
		Map<String, KloberConfig> players = new LinkedHashMap<>();
	}
}
