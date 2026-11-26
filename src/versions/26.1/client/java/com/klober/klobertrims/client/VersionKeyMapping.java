package com.klober.klobertrims.client;

import com.mojang.blaze3d.platform.InputConstants;

/** Minecraft 26.1 and 26.2 call the keyboard input type KEYSYM. */
public final class VersionKeyMapping {
	public static final InputConstants.Type KEYBOARD_TYPE = InputConstants.Type.KEYSYM;

	private VersionKeyMapping() {
	}
}
