package com.klober.klobertrims.client.screen;

import com.klober.klobertrims.client.net.TrimSyncClient;
import com.klober.klobertrims.client.trim.TrimCatalog;
import com.klober.klobertrims.config.ConfigManager;
import com.klober.klobertrims.trim.ArmorSlot;
import com.klober.klobertrims.trim.KloberConfig;
import com.klober.klobertrims.trim.TrimSelection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The KloberTrims editor. It follows the familiar smithing-table flow (choose a piece, then a
 * pattern, then a material) but is completely client-side: nothing here writes to an ItemStack or
 * sends anything to a vanilla client.
 */
public final class TrimEditorScreen extends Screen {
	private static final int MAX_PANEL_WIDTH = 420;
	private static final int MAX_PANEL_HEIGHT = 236;
	private static final int PATTERN_COLUMNS = 9;
	private static final int MATERIAL_COLUMNS = 6;

	private final KloberConfig fallback = KloberConfig.createDefault();
	private final List<TextButton> pieceButtons = new ArrayList<>();
	private final List<IconButton> patternButtons = new ArrayList<>();
	private final List<IconButton> materialButtons = new ArrayList<>();

	private ArmorSlot piece = ArmorSlot.HELMET;
	private int panelLeft;
	private int panelTop;
	private int panelWidth;
	private int panelHeight;
	private int previewX;
	private int previewY;
	private int previewWidth;
	private int previewHeight;
	private int contentX;
	private int contentWidth;

	private EditBox hexBox;
	private ColorPickerWidget picker;
	private TextButton customButton;
	private TextButton enabledButton;
	private TextButton applyAllButton;
	private TextButton shareButton;
	private TextButton resetButton;
	private boolean updatingHex;
	private boolean dirty;

	public TrimEditorScreen() {
		super(Component.translatable("klobertrims.screen.title"));
	}

	@Override
	protected void init() {
		super.init();
		this.clearWidgets();
		this.pieceButtons.clear();
		this.patternButtons.clear();
		this.materialButtons.clear();

		this.panelWidth = Math.min(this.width - 8, MAX_PANEL_WIDTH);
		this.panelHeight = Math.min(this.height - 8, MAX_PANEL_HEIGHT);
		this.panelLeft = (this.width - this.panelWidth) / 2;
		this.panelTop = (this.height - this.panelHeight) / 2;

		this.previewX = this.panelLeft + 8;
		this.previewY = this.panelTop + 22;
		this.previewWidth = 104;
		this.previewHeight = this.panelHeight - 30;

		this.contentX = this.panelLeft + 120;
		this.contentWidth = this.panelWidth - 128;

		int tabWidth = Math.max(28, (this.contentWidth - 6) / 4);
		for (int i = 0; i < ArmorSlot.values().length; i++) {
			ArmorSlot slot = ArmorSlot.values()[i];
			TextButton button = new TextButton(
					this.contentX + i * (tabWidth + 2),
					this.panelTop + 6,
					tabWidth,
					16,
					Component.translatable("klobertrims.slot." + slot.id()),
					() -> selectPiece(slot),
					() -> this.piece == slot
			);
			button.setTooltip(Tooltip.create(Component.translatable("klobertrims.screen.vanilla_priority")));
			this.addRenderableWidget(button);
			this.pieceButtons.add(button);
		}

		for (int i = 0; i < TrimCatalog.PATTERNS.size(); i++) {
			TrimCatalog.Pattern pattern = TrimCatalog.PATTERNS.get(i);
			int column = i % PATTERN_COLUMNS;
			int row = i / PATTERN_COLUMNS;
			IconButton button = new IconButton(
					this.contentX + column * 19,
					this.panelTop + 36 + row * 19,
					18,
					18,
					new ItemStack(pattern.icon()),
					-1,
					() -> selectPattern(pattern.id()),
					() -> {
						TrimSelection selection = currentSelection();
						return selection.hasPattern() && selection.patternId().equals(pattern.id());
					}
			);
			button.setTooltip(Tooltip.create(Component.translatable(pattern.translationKey())));
			this.addRenderableWidget(button);
			this.patternButtons.add(button);
		}

		for (int i = 0; i < TrimCatalog.MATERIALS.size(); i++) {
			TrimCatalog.Material material = TrimCatalog.MATERIALS.get(i);
			int column = i % MATERIAL_COLUMNS;
			int row = i / MATERIAL_COLUMNS;
			IconButton button = new IconButton(
					this.contentX + column * 19,
					this.panelTop + 88 + row * 19,
					18,
					18,
					new ItemStack(material.icon()),
					-1,
					() -> selectMaterial(material.id()),
					() -> {
						TrimSelection selection = currentSelection();
						return !selection.customColor() && selection.materialId().equals(material.id());
					}
			);
			button.setTooltip(Tooltip.create(Component.translatable(material.translationKey())));
			this.addRenderableWidget(button);
			this.materialButtons.add(button);
		}

		this.customButton = new TextButton(
				this.contentX,
				this.panelTop + 130,
				54,
				16,
				Component.translatable("klobertrims.screen.custom"),
				this::selectCustom,
				() -> currentSelection().customColor()
		);
		this.addRenderableWidget(this.customButton);

		this.enabledButton = new TextButton(
				this.contentX + 58,
				this.panelTop + 130,
				54,
				16,
				Component.empty(),
				this::toggleEnabled,
				() -> currentSelection().enabled()
		);
		this.addRenderableWidget(this.enabledButton);

		int initialRgb = currentSelection().rgb();
		this.picker = new ColorPickerWidget(
				this.contentX,
				this.panelTop + 150,
				80,
				40,
				initialRgb,
				rgb -> {
					if (isLocked(this.piece) || !currentSelection().customColor()) {
						return;
					}
					updateSelection(currentSelection().withCustomColor(rgb), false);
					if (this.hexBox != null && !this.hexBox.isFocused()) {
						this.updatingHex = true;
						this.hexBox.setValue(String.format("#%06X", rgb));
						this.updatingHex = false;
					}
				},
				this::flush
		);
		this.addRenderableWidget(this.picker);

		this.hexBox = new EditBox(this.font, this.contentX + 86, this.panelTop + 150, 60, 16, Component.translatable("klobertrims.screen.hex"));
		this.hexBox.setMaxLength(7);
		this.hexBox.setValue(currentSelection().colorHex());
		this.hexBox.setResponder(this::onHexChanged);
		this.addRenderableWidget(this.hexBox);

		this.applyAllButton = new TextButton(
				this.contentX + 86,
				this.panelTop + 170,
				60,
				16,
				Component.translatable("klobertrims.screen.apply_all"),
				this::applyToAll,
				() -> false
		);
		this.addRenderableWidget(this.applyAllButton);

		this.shareButton = new TextButton(
				this.contentX + 86,
				this.panelTop + 190,
				60,
				16,
				Component.empty(),
				this::toggleShare,
				() -> currentConfig().shareWithOthers()
		);
		this.addRenderableWidget(this.shareButton);

		this.resetButton = new TextButton(
				this.contentX,
				this.panelTop + 196,
				54,
				16,
				Component.translatable("klobertrims.screen.reset"),
				this::resetPiece,
				() -> false
		);
		this.addRenderableWidget(this.resetButton);

		TextButton doneButton = new TextButton(
				this.contentX + this.contentWidth - 54,
				this.panelTop + 196,
				54,
				16,
				Component.translatable("klobertrims.screen.done"),
				this::onClose,
				() -> false
		);
		this.addRenderableWidget(doneButton);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		this.refreshWidgets();
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);

		graphics.fill(this.panelLeft, this.panelTop, this.panelLeft + this.panelWidth, this.panelTop + this.panelHeight, 0xE0181818);
		graphics.outline(this.panelLeft, this.panelTop, this.panelWidth, this.panelHeight, 0xFF8A8A8A);

		graphics.fill(this.previewX - 2, this.previewY - 2, this.previewX + this.previewWidth + 2, this.previewY + this.previewHeight + 2, 0xFF101010);
		graphics.outline(this.previewX - 2, this.previewY - 2, this.previewWidth + 4, this.previewHeight + 4, 0xFF5A5A5A);

		if (this.minecraft != null && this.minecraft.player != null) {
			InventoryScreen.extractEntityInInventoryFollowsMouse(
					graphics,
					this.previewX,
					this.previewY,
					this.previewX + this.previewWidth,
					this.previewY + this.previewHeight - 26,
					38,
					0.0625F,
					mouseX,
					mouseY,
					this.minecraft.player
			);
		}

		int labelY = this.previewY + this.previewHeight - 22;
		graphics.centeredText(this.font, Component.translatable("klobertrims.slot." + this.piece.id()), this.previewX + this.previewWidth / 2, labelY, 0xFFFFFF);
		TrimSelection selection = currentSelection();
		String description;
		if (selection.hasPattern()) {
			String material = selection.customColor() ? selection.colorHex() : materialName(selection.materialId());
			description = patternName(selection.patternId()) + " / " + material;
		} else {
			description = Component.translatable("klobertrims.screen.none").getString();
		}
		graphics.centeredText(this.font, description, this.previewX + this.previewWidth / 2, labelY + 10, 0xB0B0B0);

		graphics.text(this.font, Component.translatable("klobertrims.screen.title"), this.panelLeft + 8, this.panelTop + 8, 0xFFFFFF);

		if (isLocked(this.piece)) {
			graphics.text(this.font, Component.translatable("klobertrims.screen.vanilla_priority"), this.contentX, this.panelTop + 26, 0xFF6666);
		} else {
			graphics.text(this.font, Component.translatable("klobertrims.screen.pattern"), this.contentX, this.panelTop + 26, 0xAAAAAA);
		}
		graphics.text(this.font, Component.translatable("klobertrims.screen.material"), this.contentX, this.panelTop + 78, 0xAAAAAA);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.isConfirmation() && this.hexBox != null && this.hexBox.isFocused()) {
			this.flush();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		this.flush();
		super.onClose();
	}

	@Override
	public void removed() {
		this.flush();
		super.removed();
	}

	private void refreshWidgets() {
		for (int i = 0; i < this.pieceButtons.size(); i++) {
			ArmorSlot slot = ArmorSlot.values()[i];
			this.pieceButtons.get(i).active = !isLocked(slot);
		}
		boolean locked = isLocked(this.piece);
		TrimSelection selection = currentSelection();
		for (IconButton button : this.patternButtons) {
			button.active = !locked;
		}
		for (IconButton button : this.materialButtons) {
			button.active = !locked;
		}
		if (this.customButton != null) {
			this.customButton.active = !locked;
		}
		if (this.enabledButton != null) {
			this.enabledButton.active = !locked;
			this.enabledButton.setMessage(Component.translatable(selection.enabled() ? "klobertrims.screen.enabled" : "klobertrims.screen.disabled"));
		}
		if (this.applyAllButton != null) {
			this.applyAllButton.active = !locked;
		}
		if (this.resetButton != null) {
			this.resetButton.active = !locked;
		}
		if (this.picker != null) {
			this.picker.active = !locked && selection.customColor();
		}
		if (this.hexBox != null) {
			boolean editable = !locked && selection.customColor();
			this.hexBox.active = editable;
			this.hexBox.setEditable(editable);
		}
		if (this.shareButton != null) {
			this.shareButton.setMessage(Component.translatable(currentConfig().shareWithOthers() ? "klobertrims.screen.sharing" : "klobertrims.screen.private"));
		}
	}

	private void selectPiece(ArmorSlot slot) {
		if (this.piece == slot) {
			return;
		}
		this.flush();
		this.piece = slot;
		this.syncColorControls();
	}

	private void selectPattern(String patternId) {
		if (isLocked(this.piece)) {
			return;
		}
		TrimSelection selection = currentSelection();
		if (!selection.customColor() && selection.materialId().isBlank()) {
			selection = selection.withVanillaMaterial("minecraft:gold");
		}
		updateSelection(selection.withPattern(patternId), true);
	}

	private void selectMaterial(String materialId) {
		if (isLocked(this.piece)) {
			return;
		}
		TrimSelection selection = currentSelection();
		if (!selection.hasPattern()) {
			selection = selection.withPattern("minecraft:sentry");
		}
		updateSelection(selection.withVanillaMaterial(materialId), true);
		this.syncColorControls();
	}

	private void selectCustom() {
		if (isLocked(this.piece)) {
			return;
		}
		TrimSelection selection = ensurePattern(currentSelection());
		int rgb = selection.customColor() ? selection.rgb() : this.picker == null ? 0xFFFFFF : this.picker.rgb();
		updateSelection(selection.withCustomColor(rgb), true);
		this.syncColorControls();
	}

	private void toggleEnabled() {
		if (isLocked(this.piece)) {
			return;
		}
		TrimSelection selection = currentSelection();
		if (!selection.hasPattern()) {
			selection = TrimSelection.vanilla("minecraft:sentry", "minecraft:gold");
		}
		updateSelection(selection.withEnabled(!selection.enabled()), true);
	}

	private void applyToAll() {
		if (isLocked(this.piece)) {
			return;
		}
		KloberConfig config = currentConfig();
		TrimSelection selection = currentSelection();
		for (ArmorSlot slot : ArmorSlot.values()) {
			// Preserve both the real vanilla trim priority and any saved cosmetic choice on locked slots.
			if (!isLocked(slot)) {
				config.set(slot, selection);
			}
		}
		this.dirty = true;
		this.flush();
	}

	private void resetPiece() {
		updateSelection(TrimSelection.none(), true);
	}

	private void toggleShare() {
		KloberConfig config = currentConfig();
		config.setShareWithOthers(!config.shareWithOthers());
		this.dirty = true;
		this.flush();
	}

	private void onHexChanged(String text) {
		if (this.updatingHex) {
			return;
		}
		if (!TrimSelection.isValidHex(text)) {
			if (this.hexBox != null) {
				this.hexBox.setTextColor(0xFF5555);
			}
			return;
		}
		if (isLocked(this.piece) || !currentSelection().customColor()) {
			if (this.hexBox != null) {
				this.hexBox.setTextColor(0xFFAA55);
			}
			return;
		}
		if (this.hexBox != null) {
			this.hexBox.setTextColor(0xFFFFFF);
		}
		int rgb = TrimSelection.parseHex(text);
		updateSelection(currentSelection().withCustomColor(rgb), false);
		if (this.picker != null) {
			this.picker.setColor(rgb);
		}
	}

	private void updateSelection(TrimSelection selection, boolean commit) {
		currentConfig().set(this.piece, selection);
		this.dirty = true;
		if (commit) {
			this.flush();
		}
	}

	private void flush() {
		if (this.dirty) {
			ConfigManager.save();
			TrimSyncClient.pushLocal();
			this.dirty = false;
		}
	}

	private void syncColorControls() {
		TrimSelection selection = currentSelection();
		if (this.picker != null) {
			this.picker.setColor(selection.rgb());
		}
		if (this.hexBox != null) {
			this.updatingHex = true;
			this.hexBox.setValue(selection.colorHex());
			this.updatingHex = false;
			this.hexBox.setTextColor(0xFFFFFF);
		}
	}

	private KloberConfig currentConfig() {
		if (this.minecraft == null || this.minecraft.player == null) {
			return this.fallback;
		}
		return ConfigManager.get(this.minecraft.player.getUUID());
	}

	private TrimSelection currentSelection() {
		return currentConfig().get(this.piece);
	}

	private boolean isLocked(ArmorSlot slot) {
		LocalPlayer player = this.minecraft == null ? null : this.minecraft.player;
		if (player == null) {
			return false;
		}
		ItemStack stack = player.getItemBySlot(equipmentSlot(slot));
		return stack.get(DataComponents.TRIM) != null;
	}

	private static EquipmentSlot equipmentSlot(ArmorSlot slot) {
		return switch (slot) {
			case HELMET -> EquipmentSlot.HEAD;
			case CHESTPLATE -> EquipmentSlot.CHEST;
			case LEGGINGS -> EquipmentSlot.LEGS;
			case BOOTS -> EquipmentSlot.FEET;
		};
	}

	private static TrimSelection ensurePattern(TrimSelection selection) {
		return selection.hasPattern() ? selection : selection.withPattern("minecraft:sentry");
	}

	private static String patternName(String id) {
		for (TrimCatalog.Pattern pattern : TrimCatalog.PATTERNS) {
			if (pattern.id().equals(id)) {
				return Component.translatable(pattern.translationKey()).getString();
			}
		}
		return id;
	}

	private static String materialName(String id) {
		for (TrimCatalog.Material material : TrimCatalog.MATERIALS) {
			if (material.id().equals(id)) {
				return Component.translatable(material.translationKey()).getString();
			}
		}
		return id;
	}
}
