package com.klober.klobertrims.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.function.BooleanSupplier;

/** An icon button used for trim patterns, trim materials and colour swatches. */
public class IconButton extends AbstractWidget {
	private final ItemStack icon;
	private final int swatch;
	private final Runnable onPress;
	private final BooleanSupplier selected;

	public IconButton(int x, int y, int width, int height, ItemStack icon, int swatch, Runnable onPress, BooleanSupplier selected) {
		super(x, y, width, height, Component.empty());
		this.icon = icon;
		this.swatch = swatch;
		this.onPress = onPress;
		this.selected = selected;
	}

	@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		boolean isSelected = selected != null && selected.getAsBoolean();
		int background;
		if (!this.active) {
			background = 0xFF202020;
		} else if (isSelected) {
			background = 0xFF5A4718;
		} else if (this.isHovered) {
			background = 0xFF3C3C3C;
		} else {
			background = 0xFF2B2B2B;
		}
		graphics.fill(this.getX(), this.getY(), this.getRight(), this.getBottom(), background);
		if (this.icon != null && !this.icon.isEmpty()) {
			graphics.item(this.icon, this.getX() + (this.getWidth() - 16) / 2, this.getY() + (this.getHeight() - 16) / 2);
		} else if (this.swatch >= 0) {
			int left = this.getX() + 2;
			int top = this.getY() + 2;
			graphics.fill(left, top, this.getRight() - 2, this.getBottom() - 2, 0xFF000000 | this.swatch);
		}
		graphics.outline(this.getX(), this.getY(), this.getWidth(), this.getHeight(), isSelected ? 0xFFFFD966 : 0xFF555555);
	}

	@Override
	public void onClick(MouseButtonEvent event, boolean doubleClick) {
		// AbstractWidget validates the primary mouse button before dispatching here. Its
		// button index changed between supported Minecraft releases, so don't hard-code it.
		if (this.active) {
			this.onPress.run();
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.active && this.isFocused() && event.isConfirmation()) {
			this.onPress.run();
			playDownSound(Minecraft.getInstance().getSoundManager());
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
	}
}
