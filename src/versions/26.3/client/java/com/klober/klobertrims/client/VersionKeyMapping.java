package com.klober.klobertrims.client;

import com.mojang.blaze3d.platform.InputConstants;

/** Minecraft 26.3 renamed the keyboard input type from KEYSYM to KEYBOARD. */
public final class VersionKeyMapping {
	public static final InputConstants.Type KEYBOARD_TYPE = InputConstants.Type.KEYBOARD;

	private VersionKeyMapping() {
	}
}
