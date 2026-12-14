package com.comedymonkey.createaddons.client.backpack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.client.GuiKit;
import com.comedymonkey.createaddons.content.MenuLayout;
import com.comedymonkey.createaddons.content.backpack.BackpackBedroll;
import com.comedymonkey.createaddons.content.backpack.BackpackColours;
import com.comedymonkey.createaddons.content.backpack.BackpackData;
import com.comedymonkey.createaddons.content.backpack.BackpackMenu;
import com.comedymonkey.createaddons.content.backpack.BackpackTier;
import com.comedymonkey.createaddons.content.backpack.BackpackUpgradeItem;
import com.comedymonkey.createaddons.content.backpack.UpgradeKind;
import com.comedymonkey.createaddons.registry.ModItems;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The backpack screen (spec D87, approved at the GUI preview, design/gui/backpack.gui.js): the storage panel in the
 * middle, its band the pack's fabric (or dye) with a leather lower edge and tier-metal corner guards, holding the
 * title, the search field and our sort button; the upgrade column on the left, mounting-plate slots each with an
 * on/off switch and, for upgrades with settings, a tab; the open tab's settings panel on the right; the inventory
 * panel centred underneath.
 */
public class BackpackScreen extends AbstractContainerScreen<BackpackMenu> {
	private static final ResourceLocation PANEL = ComedyMonkeysCreateAddons.asResource("textures/gui/upgraded_chest.png");
	private static final int HEADER = MenuLayout.HEADER, GAP = MenuLayout.GAP;
	private static final int LEATHER = 0xFF5A3F2C, LEATHER_LIGHT = 0xFF6A4A33;

	private final int storageWidth, storageHeight, columnHeight;
	private final int searchWidth;
	@Nullable
	private EditBox search;
	/** Why the Bedroll can't be slept in now (null: it can), worked out once a tick while its panel is open. */
	@org.jetbrains.annotations.Nullable
	private Component bedrollProblem;
	private String query = "";

	public BackpackScreen(BackpackMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		storageWidth = menu.width();
		storageHeight = menu.height();
		columnHeight = HEADER + 4 + menu.upgradeSlotCount() * 18 + 4;
		searchWidth = menu.tier().columns() > 9 ? 80 : 48;
		imageWidth = storageWidth;
		imageHeight = MenuLayout.screenHeight(storageHeight);
		inventoryLabelX = GuiKit.inventoryLabelX(imageWidth);
		inventoryLabelY = GuiKit.inventoryLabelY(storageHeight);
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		bedrollProblem();
	}

	private void bedrollProblem() {
		bedrollProblem = menu.openKind() == UpgradeKind.BEDROLL && minecraft != null && minecraft.player != null
			? BackpackBedroll.problem(minecraft.player) : null;
	}

	@Override
	protected void init() {
		bedrollProblem();
		super.init();
		int x = leftPos + sortX() - 3 - searchWidth;
		search = new EditBox(font, x + 3, topPos + 3, searchWidth - 5, 9, Component.translatable(key("search")));
		search.setBordered(false);
		search.setMaxLength(40);
		search.setTextColor(GuiKit.TEXT);
		search.setHint(Component.translatable(key("search")).withColor(0x6A6D68));
		search.setValue(query);
		search.setResponder(value -> query = value.toLowerCase(Locale.ROOT).trim());
		addRenderableWidget(search);
	}

	private static String key(String name) {
		return ComedyMonkeysCreateAddons.MOD_ID + ".backpack.gui." + name;
	}

	/** The sort button's x on the band (ChestSortButton puts it there), relative to the storage panel. */
	private int sortX() {
		return storageWidth - 7 - GuiKit.SORT_W;
	}

	// ---------------------------------------------------------------- drawing

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		renderColumnTooltips(graphics, mouseX, mouseY);
		renderTooltip(graphics, mouseX, mouseY);
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		int band = BackpackColours.band(menu.dye());
		// upgrade column
		int columnX = leftPos + BackpackMenu.COLUMN_X;
		panel(graphics, columnX, topPos, BackpackMenu.COLUMN_WIDTH, columnHeight, band);
		for (int i = 0; i < menu.upgradeSlotCount(); i++)
			upgradeSlot(graphics, i);
		// storage panel
		panel(graphics, leftPos, topPos, storageWidth, storageHeight, band);
		for (Slot slot : menu.slots)
			if (slot instanceof BackpackMenu.StorageSlot)
				graphics.blit(PANEL, leftPos + slot.x - 1, topPos + slot.y - 1, 7, 17, 18, 18);
		searchField(graphics, leftPos + sortX() - 3 - searchWidth, topPos + 2, searchWidth);
		// settings panel
		UpgradeKind open = menu.openKind();
		if (open != null) {
			int[] size = SettingsPanels.size(open);
			int px = leftPos + menu.panelX(), py = topPos;
			panel(graphics, px, py, size[0], size[1], band);
			for (Slot slot : menu.slots)
				if (slot instanceof BackpackMenu.PanelSlot && slot.isActive())
					graphics.blit(PANEL, leftPos + slot.x - 1, topPos + slot.y - 1, 7, 17, 18, 18);
			switch (open) {
				case CRAFTING -> craftingPanel(graphics, px, py);
				case WATER_TANK, LAVA_TANK -> tankPanel(graphics, px, py, open == UpgradeKind.WATER_TANK ? 0 : 1);
				case BEDROLL -> button(graphics, px + SLEEP_X, py + SLEEP_Y, SLEEP_W, SLEEP_H, bedrollProblem == null,
					onSleep(mouseX, mouseY));
				default -> {}
			}
		}
		// inventory panel, centred under the storage panel
		graphics.blit(PANEL, leftPos + MenuLayout.inventoryLeft(storageWidth), topPos + MenuLayout.inventoryTop(storageHeight) - 4,
			0, 76, 176, 100);
	}

	/** A GUI kit panel of any size: the chest panel's corners and edges, its band (tinted), its body repeated. */
	private void panel(GuiGraphics graphics, int x, int y, int width, int height, int band) {
		int midH = height - HEADER - 4;
		// header, then a tinted copy of the band
		strip(graphics, x, y, width, 0, HEADER);
		RenderSystem.setShaderColor((band >> 16 & 0xFF) / 255f, (band >> 8 & 0xFF) / 255f, (band & 0xFF) / 255f, 1);
		for (int dx = 0; dx < width - 2; dx += 160)
			graphics.blit(PANEL, x + 1 + dx, y + 1, 4, 1, Math.min(160, width - 2 - dx), HEADER - 2);
		RenderSystem.setShaderColor(1, 1, 1, 1);
		// body, three rows at a time, then the bottom edge
		for (int dy = 0; dy < midH; dy += 3)
			strip(graphics, x, y + HEADER + dy, width, 14, Math.min(3, midH - dy));
		strip(graphics, x, y + height - 4, width, 72, 4);
		// the pack's band: a leather lower edge, tier-metal guards on its top corners
		graphics.fill(x + 1, y + 11, x + width - 1, y + 12, LEATHER_LIGHT);
		graphics.fill(x + 1, y + 12, x + width - 1, y + 13, LEATHER);
		guards(graphics, x, y, width, menu.tier());
	}

	/** One horizontal strip of the panel texture (rows v..v+h), stretched to any width by repeating its middle. */
	private static void strip(GuiGraphics graphics, int x, int y, int width, int v, int h) {
		graphics.blit(PANEL, x, y, 0, v, 4, h);
		for (int dx = 4; dx < width - 4; dx += 160)
			graphics.blit(PANEL, x + dx, y, 4, v, Math.min(160, width - 4 - dx), h);
		graphics.blit(PANEL, x + width - 4, y, 172, v, 4, h);
	}

	private static void guards(GuiGraphics graphics, int x, int y, int width, BackpackTier tier) {
		int[] metal = guardColours(tier);
		for (int side = 0; side < 2; side++) {
			int cx = side == 0 ? x + 1 : x + width - 2, dir = side == 0 ? 1 : -1;
			int from = Math.min(cx, cx + dir * 3), to = Math.max(cx, cx + dir * 3) + 1;
			graphics.fill(from, y + 1, to, y + 2, metal[0]);
			graphics.fill(cx, y + 1, cx + 1, y + 5, metal[0]);
			graphics.fill(cx, y + 1, cx + 1, y + 2, metal[1]);
		}
	}

	/** The guards' metal and glint, as the preview (brief: Plain carbon, Andesite gunmetal...). */
	private static int[] guardColours(BackpackTier tier) {
		return switch (tier) {
			case PLAIN -> new int[] { 0xFF26272A, 0xFF3A3B3F };
			case ANDESITE -> new int[] { 0xFF4A5159, 0xFF6B747D };
			case COPPER -> new int[] { 0xFF8A5434, 0xFFB87A4E };
			case BRASS -> new int[] { 0xFF8F7638, 0xFFB08F45 };
			case NETHERITE -> new int[] { 0xFF3F303B, 0xFF5D565D };
		};
	}

	private static final int ARROW = 0xFF6B6E6A, RECESS = 0xFF282A29, RECESS_IN = 0xFF1B1C1A, LIT_EDGE = 0xFF969994;
	/** The Bedroll's Sleep button, in its panel. */
	private static final int SLEEP_X = 8, SLEEP_Y = 18, SLEEP_W = 64, SLEEP_H = 14;

	/** The Crafting panel: an arrow from the grid to the result's box, as the Crafting Barrel's (preview layout). */
	private static void craftingPanel(GuiGraphics graphics, int x, int y) {
		int ax = x + 8 + 54 + 6, ay = y + 18 + 26;
		graphics.fill(ax, ay - 1, ax + 12, ay + 2, ARROW);
		for (int i = 0; i < 6; i++)
			graphics.fill(ax + 12 + i, ay - 5 + i, ax + 13 + i, ay - 5 + i + 11 - 2 * i, ARROW);
		int bx = x + 124 - 8 - 26, by = y + 18 + 14;
		graphics.fill(bx, by, bx + 26, by + 26, RECESS);
		graphics.fill(bx + 1, by + 1, bx + 25, by + 25, 0xFF626460);
		graphics.fill(bx + 1, by + 24, bx + 26, by + 25, LIT_EDGE);
		graphics.fill(bx + 25, by + 1, bx + 26, by + 25, LIT_EDGE);
	}

	/** A tank's panel: a recessed gauge filled from the bottom with its fluid, ticks, and an arrow between the buckets. */
	private void tankPanel(GuiGraphics graphics, int x, int y, int tank) {
		int gx = x + 8, gy = y + 18, h = 52;
		graphics.fill(gx - 1, gy - 1, gx + 17, gy + 53, RECESS);
		graphics.fill(gx, gy, gx + 16, gy + h, RECESS_IN);
		int capacity = Math.max(1, menu.capacityBuckets() * BackpackData.BUCKET);
		int height = menu.fluid(tank) <= 0 ? 0 : Math.max(1, Math.round(h * Math.min(1f, menu.fluid(tank) / (float) capacity)));
		if (height > 0) {
			net.neoforged.neoforge.fluids.FluidStack fluid = new net.neoforged.neoforge.fluids.FluidStack(
				tank == 0 ? net.minecraft.world.level.material.Fluids.WATER : net.minecraft.world.level.material.Fluids.LAVA, 1000);
			var ext = net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions.of(fluid.getFluid());
			var sprite = minecraft.getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS).apply(ext.getStillTexture(fluid));
			int tint = ext.getTintColor(fluid);
			float r = (tint >> 16 & 0xFF) / 255f, g = (tint >> 8 & 0xFF) / 255f, b = (tint & 0xFF) / 255f;
			int bottom = gy + h;
			graphics.enableScissor(gx, bottom - height, gx + 16, bottom);
			RenderSystem.enableBlend();
			for (int ty = bottom - 16; ty > bottom - height - 16; ty -= 16)
				graphics.blit(gx, ty, 0, 16, 16, sprite, r, g, b, 1);
			RenderSystem.disableBlend();
			graphics.disableScissor();
		}
		for (int t = 1; t < 4; t++)
			graphics.fill(gx + 11, gy + Math.round(h * t / 4f), gx + 16, gy + Math.round(h * t / 4f) + 1, LIT_EDGE);
		graphics.fill(gx - 1, gy + h, gx + 17, gy + h + 1, LIT_EDGE);
		graphics.fill(gx + 16, gy - 1, gx + 17, gy + h + 1, LIT_EDGE);
		int ax = x + BackpackMenu.BUCKET_X + 6;
		graphics.fill(ax + 1, gy + 20, ax + 4, gy + 28, ARROW);
		for (int i = 0; i < 4; i++)
			graphics.fill(ax - 1 + i, gy + 28 + i, ax - 1 + i + 7 - 2 * i, gy + 29 + i, ARROW);
	}

	/** A plain kit button of any size, its edges from the sort button's sprite; dimmed when it can't be used. */
	private static void button(GuiGraphics graphics, int x, int y, int w, int h, boolean usable, boolean hovered) {
		int u = hovered && usable ? GuiKit.SORT_HOVER_U : GuiKit.SORT_U, v = GuiKit.SORT_V, sw = GuiKit.SORT_W, sh = GuiKit.SORT_H, c = 3;
		// corners
		graphics.blit(GuiKit.WIDGETS, x, y, u, v, c, c);
		graphics.blit(GuiKit.WIDGETS, x + w - c, y, u + sw - c, v, c, c);
		graphics.blit(GuiKit.WIDGETS, x, y + h - c, u, v + sh - c, c, c);
		graphics.blit(GuiKit.WIDGETS, x + w - c, y + h - c, u + sw - c, v + sh - c, c, c);
		// edges and middle, stretched
		graphics.blit(GuiKit.WIDGETS, x + c, y, w - 2 * c, c, u + c, v, sw - 2 * c, c, 256, 256);
		graphics.blit(GuiKit.WIDGETS, x + c, y + h - c, w - 2 * c, c, u + c, v + sh - c, sw - 2 * c, c, 256, 256);
		graphics.blit(GuiKit.WIDGETS, x, y + c, c, h - 2 * c, u, v + c, c, sh - 2 * c, 256, 256);
		graphics.blit(GuiKit.WIDGETS, x + w - c, y + c, c, h - 2 * c, u + sw - c, v + c, c, sh - 2 * c, 256, 256);
		graphics.blit(GuiKit.WIDGETS, x + c, y + c, w - 2 * c, h - 2 * c, u + c, v + c, sw - 2 * c, sh - 2 * c, 256, 256);
		if (!usable)
			graphics.fill(x, y, x + w, y + h, 0x80181917);
	}

	private boolean onSleep(double mouseX, double mouseY) {
		int x = leftPos + menu.panelX() + SLEEP_X, y = topPos + SLEEP_Y;
		return mouseX >= x && mouseX < x + SLEEP_W && mouseY >= y && mouseY < y + SLEEP_H;
	}

	/** The preview's small text: three quarters size. */
	private void small(GuiGraphics graphics, Component text, int x, int y, int colour, boolean centred) {
		graphics.pose().pushPose();
		graphics.pose().translate(x, y, 0);
		graphics.pose().scale(0.75f, 0.75f, 1);
		graphics.drawString(font, text, centred ? -font.width(text) / 2 : 0, 0, colour, false);
		graphics.pose().popPose();
	}

	private static void searchField(GuiGraphics graphics, int x, int y, int w) {
		graphics.fill(x, y, x + w, y + 10, 0xFF1B1C1A);
		graphics.fill(x, y, x + w, y + 1, 0xFF0F100F);
		graphics.fill(x, y, x + 1, y + 10, 0xFF0F100F);
		graphics.fill(x, y + 9, x + w, y + 10, 0xFF5A5D58);
		graphics.fill(x + w - 1, y, x + w, y + 10, 0xFF5A5D58);
	}

	/** A mounting-plate slot (andesite rim, leather inside), its switch, its tab; an empty one shows a faint base. */
	private void upgradeSlot(GuiGraphics graphics, int i) {
		int x = leftPos + BackpackMenu.UPGRADE_X, y = topPos + BackpackMenu.UPGRADE_Y + i * 18;
		graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFF4A4D4A);
		graphics.fill(x, y, x + 16, y + 16, 0xFF2F241C);
		graphics.fill(x + 1, y + 1, x + 16, y + 16, 0xFF3D2F24);
		graphics.fill(x - 1, y + 16, x + 17, y + 17, 0xFF8A8C86);
		graphics.fill(x + 16, y - 1, x + 17, y + 17, 0xFF8A8C86);
		ItemStack upgrade = menu.upgrade(i);
		if (upgrade.isEmpty()) {
			graphics.renderFakeItem(new ItemStack(ModItems.UPGRADE_BASE.get()), x, y);
			graphics.pose().pushPose();
			graphics.pose().translate(0, 0, 200);
			graphics.fill(x, y, x + 16, y + 16, 0xB33D2F24);
			graphics.pose().popPose();
			return;
		}
		// the switch: nub up and lit when on, down and dark when off
		int sx = leftPos + BackpackMenu.SWITCH_X, sy = y + BackpackMenu.SWITCH_DY;
		graphics.fill(sx, sy, sx + 4, sy + 9, 0xFF1A1512);
		graphics.fill(sx + 1, sy + 1, sx + 3, sy + 8, 0xFF0F0D0B);
		if (menu.enabled(i))
			graphics.fill(sx + 1, sy + 1, sx + 3, sy + 4, 0xFFC8A24A);
		else
			graphics.fill(sx + 1, sy + 5, sx + 3, sy + 8, 0xFF4A4D4A);
		UpgradeKind kind = BackpackUpgradeItem.kindOf(upgrade);
		if (kind != null && kind.hasSettings()) {
			int tx = tabX(), ty = y + 2;
			boolean lit = menu.openTab() == i;
			graphics.fill(tx, ty, tx + BackpackMenu.TAB + 1, ty + 12, lit ? 0xFF4A3D33 : 0xFF2A221C);
			graphics.fill(tx, ty, tx + BackpackMenu.TAB + 1, ty + 1, 0xFF1A1512);
			graphics.fill(tx, ty + 11, tx + BackpackMenu.TAB + 1, ty + 12, 0xFF1A1512);
			graphics.fill(tx, ty, tx + 1, ty + 12, 0xFF1A1512);
			if (lit)
				graphics.fill(tx + 2, ty + 4, tx + 4, ty + 8, guardColours(menu.tier())[1]);
		}
	}

	private int tabX() {
		return leftPos + BackpackMenu.COLUMN_X - BackpackMenu.TAB;
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
		int colour = BackpackColours.darkBand(menu.dye()) ? GuiKit.TITLE_LIGHT : GuiKit.TITLE;
		int titleRoom = sortX() - 3 - searchWidth - 6 - 3;
		graphics.drawString(font, font.plainSubstrByWidth(title.getString(), titleRoom), 6, 3, colour, false);
		graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, GuiKit.INVENTORY_TEXT, false);
		UpgradeKind open = menu.openKind();
		if (open != null) {
			int[] size = SettingsPanels.size(open);
			int px = menu.panelX();
			// the panel's short title, as the preview has it ("Feeding", not the item's "Feeding Upgrade")
			Component name = Component.translatable(key("panel." + open.getSerializedName()));
			graphics.drawString(font, font.plainSubstrByWidth(name.getString(), size[0] - 8), px + Math.max(4, (size[0] - font.width(name)) / 2), 3, colour, false);
			panelLabels(graphics, open, px);
		}
		// over the slots' items: switched-off upgrades dimmed, storage that doesn't match the search darkened
		graphics.pose().pushPose();
		graphics.pose().translate(0, 0, 250);
		for (int i = 0; i < menu.upgradeSlotCount(); i++)
			if (!menu.upgrade(i).isEmpty() && !menu.enabled(i))
				graphics.fill(BackpackMenu.UPGRADE_X, BackpackMenu.UPGRADE_Y + i * 18, BackpackMenu.UPGRADE_X + 16,
					BackpackMenu.UPGRADE_Y + i * 18 + 16, 0x733D2F24);
		if (!query.isEmpty())
			for (Slot slot : menu.slots)
				if (slot instanceof BackpackMenu.StorageSlot && !matches(slot.getItem()))
					graphics.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0xC0181917);
		graphics.pose().popPose();
	}

	/** Each panel's words: the filter slot's, a tank's reading, the Bedroll's button and why it can't sleep yet. */
	private void panelLabels(GuiGraphics graphics, UpgradeKind open, int px) {
		if (open.filtered()) {
			small(graphics, Component.translatable(key("filter")), px + 30, 20, GuiKit.LABEL, false);
			if (menu.filterEmpty(open))
				small(graphics, Component.translatable(key("filter_empty." + open.getSerializedName())), px + 30, 28, 0x6A6D68, false);
			if (open == UpgradeKind.MAGNET)
				small(graphics, Component.translatable(key("magnet_range"),
					com.comedymonkey.createaddons.config.CMConfig.SERVER.backpackMagnetRadius()), px + 8, 40, GuiKit.LABEL, false);
		} else if (open == UpgradeKind.WATER_TANK || open == UpgradeKind.LAVA_TANK) {
			int tank = open == UpgradeKind.WATER_TANK ? 0 : 1;
			small(graphics, Component.translatable(key("tank_reading"), menu.fluid(tank) / BackpackData.BUCKET, menu.capacityBuckets()),
				px + 8, 18 + 56, GuiKit.LABEL, false);
		} else if (open == UpgradeKind.BEDROLL && minecraft != null && minecraft.player != null) {
			Component problem = bedrollProblem;
			small(graphics, Component.translatable(key("sleep")), px + 40, SLEEP_Y + 4, problem == null ? GuiKit.TEXT : 0x8A8C86, true);
			if (problem != null) {
				graphics.pose().pushPose();
				graphics.pose().translate(px + 40, 36, 0);
				graphics.pose().scale(0.75f, 0.75f, 1);
				String line = font.plainSubstrByWidth(problem.getString(), (int) (72 / 0.75f));
				graphics.drawString(font, line, -font.width(line) / 2, 0, 0x6A6D68, false);
				graphics.pose().popPose();
			}
		}
	}

	/** Whether a stack matches the search: its name, or its id (D63). Empty slots never do. */
	private boolean matches(ItemStack stack) {
		if (stack.isEmpty())
			return false;
		if (stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query))
			return true;
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().contains(query);
	}

	private void renderColumnTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
		if (!menu.getCarried().isEmpty())
			return;
		for (int i = 0; i < menu.upgradeSlotCount(); i++) {
			if (menu.upgrade(i).isEmpty())
				continue;
			if (onSwitch(i, mouseX, mouseY))
				graphics.renderTooltip(font, Component.translatable(key(menu.enabled(i) ? "switch_on" : "switch_off")), mouseX, mouseY);
			else if (onTab(i, mouseX, mouseY))
				graphics.renderTooltip(font, Component.translatable(key(menu.openTab() == i ? "close_settings" : "open_settings")), mouseX, mouseY);
		}
	}

	/** Stacks of 100 or more: a shortened count that stays in its slot, the exact one in the tooltip. */
	@Override
	protected void renderSlotContents(GuiGraphics graphics, ItemStack stack, Slot slot, @Nullable String countString) {
		if (countString != null || stack.getCount() < GuiKit.BIG_COUNT) {
			super.renderSlotContents(graphics, stack, slot, countString);
			return;
		}
		super.renderSlotContents(graphics, stack, slot, "");
		GuiKit.drawBigCount(graphics, font, slot.x, slot.y, stack.getCount());
	}

	@Override
	protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
		List<Component> lines = super.getTooltipFromContainerItem(stack);
		Component exact = GuiKit.exactCount(stack);
		if (exact != null) {
			lines = new ArrayList<>(lines);
			lines.add(1, exact);
		}
		return lines;
	}

	// ---------------------------------------------------------------- the column's switches and tabs

	private boolean onSwitch(int i, double mouseX, double mouseY) {
		int x = leftPos + BackpackMenu.SWITCH_X, y = topPos + BackpackMenu.UPGRADE_Y + i * 18 + BackpackMenu.SWITCH_DY;
		return mouseX >= x - 1 && mouseX < x + BackpackMenu.SWITCH_W + 1 && mouseY >= y - 1 && mouseY < y + BackpackMenu.SWITCH_H + 1;
	}

	private boolean onTab(int i, double mouseX, double mouseY) {
		UpgradeKind kind = BackpackUpgradeItem.kindOf(menu.upgrade(i));
		if (kind == null || !kind.hasSettings())
			return false;
		int x = tabX(), y = topPos + BackpackMenu.UPGRADE_Y + i * 18 + 2;
		return mouseX >= x && mouseX < x + BackpackMenu.TAB + 1 && mouseY >= y && mouseY < y + 12;
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		// a click anywhere else lets go of the search field, so the inventory keys work again
		if (search != null && search.isFocused() && !search.isMouseOver(mouseX, mouseY)) {
			search.setFocused(false);
			setFocused(null);
		}
		if (button == 0 && menu.getCarried().isEmpty()) {
			for (int i = 0; i < menu.upgradeSlotCount(); i++) {
				if (menu.upgrade(i).isEmpty())
					continue;
				if (onSwitch(i, mouseX, mouseY)) {
					if (minecraft != null && minecraft.gameMode != null)
						minecraft.gameMode.handleInventoryButtonClick(menu.containerId, i);
					click();
					return true;
				}
				if (onTab(i, mouseX, mouseY)) {
					menu.setOpenTab(menu.openTab() == i ? -1 : i);
					if (minecraft != null && minecraft.gameMode != null)
						minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BackpackMenu.TAB_BUTTON + i);
					click();
					return true;
				}
			}
			if (menu.openKind() == UpgradeKind.BEDROLL && onSleep(mouseX, mouseY) && minecraft != null && minecraft.player != null
				&& BackpackBedroll.problem(minecraft.player) == null && minecraft.gameMode != null) {
				minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BackpackMenu.SLEEP_BUTTON);
				click();
				return true;
			}
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	private static void click() {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
	}

	/** The column, the tabs and the open settings panel sit outside the storage panel: clicks there aren't outside. */
	@Override
	protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int mouseButton) {
		if (!super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop, mouseButton))
			return false;
		int columnLeft = tabX();
		if (mouseX >= columnLeft && mouseX < guiLeft && mouseY >= guiTop && mouseY < guiTop + columnHeight)
			return false;
		UpgradeKind open = menu.openKind();
		if (open != null) {
			int[] size = SettingsPanels.size(open);
			int x = guiLeft + menu.panelX();
			return !(mouseX >= x && mouseX < x + size[0] && mouseY >= guiTop && mouseY < guiTop + size[1]);
		}
		return true;
	}

	/** Typing in the search field doesn't close the screen or press hotbar keys. */
	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (search != null && search.isFocused() && keyCode != InputConstants.KEY_ESCAPE)
			return search.keyPressed(keyCode, scanCode, modifiers) || search.canConsumeInput();
		return super.keyPressed(keyCode, scanCode, modifiers);
	}
}
