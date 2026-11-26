package com.klober.klobertrims.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;

/**
 * A small HSV picker: a saturation/value square plus a hue strip. Values are delivered live while
 * dragging, with a separate commit callback used to persist and sync once the drag ends.
 */
public class ColorPickerWidget extends AbstractWidget {
	private final IntConsumer onChange;
	private final Runnable onCommit;
	private float hue;
	private float saturation;
	private float brightness;
	private boolean dragging;

	public ColorPickerWidget(int x, int y, int width, int height, int initialRgb, IntConsumer onChange, Runnable onCommit) {
		super(x, y, width, height, Component.empty());
		this.onChange = onChange;
		this.onCommit = onCommit;
		this.setColor(initialRgb);
	}

	public void setColor(int rgb) {
		float[] hsv = rgbToHsv(rgb & 0xFFFFFF);
		this.hue = hsv[0];
		this.saturation = hsv[1];
		this.brightness = hsv[2];
	}

	public int rgb() {
		return hsvToRgb(this.hue, this.saturation, this.brightness) & 0xFFFFFF;
	}

	public boolean isDragging() {
		return this.dragging;
	}

	@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		int x = this.getX();
		int y = this.getY();
		int width = this.getWidth();
		int height = this.getHeight();
		int squareHeight = Math.max(8, height - 10);
		int step = 3;

		for (int px = 0; px < width; px += step) {
			for (int py = 0; py < squareHeight; py += step) {
				float s = width <= 1 ? 0.0F : px / (float) (width - 1);
				float v = squareHeight <= 1 ? 0.0F : 1.0F - py / (float) (squareHeight - 1);
				int color = 0xFF000000 | hsvToRgb(this.hue, s, v);
				graphics.fill(x + px, y + py, Math.min(x + px + step, x + width), Math.min(y + py + step, y + squareHeight), color);
			}
		}

		int hueTop = y + squareHeight + 2;
		for (int px = 0; px < width; px += step) {
			float h = width <= 1 ? 0.0F : px / (float) (width - 1);
			graphics.fill(x + px, hueTop, Math.min(x + px + step, x + width), y + height, 0xFF000000 | hsvToRgb(h, 1.0F, 1.0F));
		}

		int markerX = x + Math.round(this.saturation * Math.max(1, width - 1));
		int markerY = y + Math.round((1.0F - this.brightness) * Math.max(1, squareHeight - 1));
		graphics.outline(markerX - 2, markerY - 2, 5, 5, 0xFFFFFFFF);
		graphics.outline(markerX - 1, markerY - 1, 3, 3, 0xFF000000);

		int hueX = x + Math.round(this.hue * Math.max(1, width - 1));
		graphics.fill(hueX, hueTop, hueX + 1, y + height, 0xFFFFFFFF);

		graphics.outline(x, y, width, height, this.active ? 0xFF777777 : 0xFF333333);
	}

	@Override
	public void onClick(MouseButtonEvent event, boolean doubleClick) {
		// AbstractWidget has already validated the primary button; its index differs by game version.
		if (!this.active) {
			return;
		}
		this.dragging = true;
		this.update(event.x(), event.y());
	}

	@Override
	protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
		if (!this.active || !this.dragging) {
			return;
		}
		this.update(event.x(), event.y());
	}

	@Override
	public void onRelease(MouseButtonEvent event) {
		if (this.dragging) {
			this.dragging = false;
			if (this.onCommit != null) {
				this.onCommit.run();
			}
		}
	}

	private void update(double mouseX, double mouseY) {
		int localX = (int) mouseX - this.getX();
		int localY = (int) mouseY - this.getY();
		int squareHeight = Math.max(8, this.getHeight() - 10);
		int clampedX = Math.max(0, Math.min(this.getWidth() - 1, localX));
		if (localY < squareHeight) {
			this.saturation = this.getWidth() <= 1 ? 0.0F : clampedX / (float) (this.getWidth() - 1);
			this.brightness = 1.0F - Math.max(0, Math.min(squareHeight - 1, localY)) / (float) Math.max(1, squareHeight - 1);
		} else {
			this.hue = this.getWidth() <= 1 ? 0.0F : clampedX / (float) (this.getWidth() - 1);
		}
		if (this.onChange != null) {
			this.onChange.accept(this.rgb());
		}
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
	}

	private static float[] rgbToHsv(int rgb) {
		float r = ((rgb >> 16) & 0xFF) / 255.0F;
		float g = ((rgb >> 8) & 0xFF) / 255.0F;
		float b = (rgb & 0xFF) / 255.0F;
		float max = Math.max(r, Math.max(g, b));
		float min = Math.min(r, Math.min(g, b));
		float delta = max - min;
		float h;
		if (delta == 0.0F) {
			h = 0.0F;
		} else if (max == r) {
			h = ((g - b) / delta) % 6.0F;
		} else if (max == g) {
			h = (b - r) / delta + 2.0F;
		} else {
			h = (r - g) / delta + 4.0F;
		}
		h /= 6.0F;
		if (h < 0.0F) {
			h += 1.0F;
		}
		float s = max == 0.0F ? 0.0F : delta / max;
		return new float[]{h, s, max};
	}

	private static int hsvToRgb(float h, float s, float v) {
		float hh = (h - (float) Math.floor(h)) * 6.0F;
		int sector = (int) Math.floor(hh);
		float f = hh - sector;
		float p = v * (1.0F - s);
		float q = v * (1.0F - f * s);
		float t = v * (1.0F - (1.0F - f) * s);
		float r;
		float g;
		float b;
		switch (sector % 6) {
			case 0 -> {
				r = v;
				g = t;
				b = p;
			}
			case 1 -> {
				r = q;
				g = v;
				b = p;
			}
			case 2 -> {
				r = p;
				g = v;
				b = t;
			}
			case 3 -> {
				r = p;
				g = q;
				b = v;
			}
			case 4 -> {
				r = t;
				g = p;
				b = v;
			}
			default -> {
				r = v;
				g = p;
				b = q;
			}
		}
		return (Math.round(r * 255.0F) << 16) | (Math.round(g * 255.0F) << 8) | Math.round(b * 255.0F);
	}
}
