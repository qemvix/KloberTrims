package com.klober.klobertrims;

import com.klober.klobertrims.config.ConfigManager;
import com.klober.klobertrims.net.TrimSyncServer;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class KloberTrims implements ModInitializer {
	public static final String MOD_ID = "klobertrims";
	public static final Logger LOGGER = LoggerFactory.getLogger("KloberTrims");

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ConfigManager.init();
		TrimSyncServer.register();
		LOGGER.info("KloberTrims loaded (cosmetic trims only)");
	}
}
