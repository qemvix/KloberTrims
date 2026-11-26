package com.klober.klobertrims.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;

/** A compact vanilla-style button used for tabs and action rows. */
public class TextButton extends AbstractWidget {
	private final Runnable onPress;
	private final BooleanSupplier selected;

	public TextButton(int x, int y, int width, int height, Component message, Runnable onPress, BooleanSupplier selected) {
		super(x, y, width, height, message);
		this.onPress = onPress;
		this.selected = selected;
	}

	@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		boolean isSelected = selected != null && selected.getAsBoolean();
		int background;
		if (!this.active) {
			background = 0xFF232323;
		} else if (isSelected) {
			background = 0xFF5A4718;
		} else if (this.isHovered) {
			background = 0xFF3C3C3C;
		} else {
			background = 0xFF2B2B2B;
		}
		graphics.fill(this.getX(), this.getY(), this.getRight(), this.getBottom(), background);
		graphics.outline(this.getX(), this.getY(), this.getWidth(), this.getHeight(), isSelected ? 0xFFFFD966 : 0xFF6A6A6A);
		int color = this.active ? 0xFFFFFF : 0x777777;
		graphics.centeredText(Minecraft.getInstance().font, this.getMessage(), this.getX() + this.getWidth() / 2, this.getY() + (this.getHeight() - 8) / 2, color);
	}

	@Override
	public void onClick(MouseButtonEvent event, boolean doubleClick) {
		if (this.active && event.button() == 0) {
			this.onPress.run();
			playDownSound(Minecraft.getInstance().getSoundManager());
		}
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
	}
}
