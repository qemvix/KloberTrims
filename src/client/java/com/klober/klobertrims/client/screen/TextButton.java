package com.klober.klobertrims.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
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
		int color = this.active ? 0xFFFFFFFF : 0xFF777777;
		graphics.centeredText(Minecraft.getInstance().font, this.getMessage(), this.getX() + this.getWidth() / 2, this.getY() + (this.getHeight() - 8) / 2, color);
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
