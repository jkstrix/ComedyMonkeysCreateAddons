package com.comedymonkey.createaddons.client;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.content.MenuLayout;
import com.comedymonkey.createaddons.content.chest.ChestTier;
import com.comedymonkey.createaddons.content.chest.CraftingBarrelMenu;
import com.comedymonkey.createaddons.network.ClearCraftingGridPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Crafting Barrel: the upgraded barrel's panel (band in the tier's colour) widened for the grid, an arrow and the
 * result, with the player's inventory underneath. The band carries the Sort button (added for every
 * {@code UpgradedChestView} screen) and, beside it, the clear-grid button.
 */
public class CraftingBarrelScreen extends AbstractContainerScreen<CraftingBarrelMenu> {
	private static final ResourceLocation THREE_ROWS = ComedyMonkeysCreateAddons.asResource("textures/gui/crafting_barrel.png");
	private static final ResourceLocation SIX_ROWS = ComedyMonkeysCreateAddons.asResource("textures/gui/crafting_barrel_large.png");
	private static final int TEXTURE_W = 512, TEXTURE_H = 256;

	private final ResourceLocation texture;
	private final int panelHeight;

	public CraftingBarrelScreen(CraftingBarrelMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		int rows = menu.getRowCount();
		texture = rows > 3 ? SIX_ROWS : THREE_ROWS;
		panelHeight = CraftingBarrelMenu.height(rows);
		imageWidth = CraftingBarrelMenu.WIDTH;
		imageHeight = MenuLayout.screenHeight(panelHeight);
		inventoryLabelX = GuiKit.inventoryLabelX(imageWidth);
		inventoryLabelY = GuiKit.inventoryLabelY(panelHeight);
	}

	@Override
	protected void init() {
		super.init();
		leftPos = UpgradePocketGui.fitLeft(this, leftPos);
		// Left of the Sort button, which sits at the band's right end
		int x = leftPos + imageWidth - 7 - GuiKit.SORT_W * 2 - 3;
		Button clear = new ClearButton(x, topPos + 1, b -> PacketDistributor.sendToServer(new ClearCraftingGridPayload()));
		clear.setTooltip(Tooltip.create(Component.translatable(ComedyMonkeysCreateAddons.MOD_ID + ".gui.crafting_barrel.clear_grid")));
		addRenderableWidget(clear);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		if (!UpgradePocketGui.renderTooltip(graphics, font, this, mouseX, mouseY))
			renderTooltip(graphics, mouseX, mouseY);
	}

	/** The upgrade pocket sits outside the panel: a click on it isn't a click outside (which would drop the cursor). */
	@Override
	protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int mouseButton) {
		return super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop, mouseButton)
			&& !UpgradePocketGui.contains(this, mouseX, mouseY);
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		UpgradePocketGui.renderBg(graphics, this);
		graphics.blit(texture, leftPos, topPos, 0, 0, imageWidth, imageHeight, TEXTURE_W, TEXTURE_H);
		ChestTier tier = menu.getTier().chestTier();
		if (tier != null)
			GuiKit.tintBand(graphics, texture, leftPos, topPos, imageWidth, TEXTURE_W, TEXTURE_H, tier);
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
		ChestTier tier = menu.getTier().chestTier();
		GuiKit.title(graphics, font, title, imageWidth, tier == null ? GuiKit.TITLE : GuiKit.titleColour(tier));
		graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, GuiKit.INVENTORY_TEXT, false);
	}

	/** Stacks of 100 or more: the count small enough to stay in its slot, the exact one in the tooltip. */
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

	/** The clear-grid button: the Sort button's frame with a cross. */
	private static final class ClearButton extends Button {
		private static final String CROSS = "×";

		private ClearButton(int x, int y, OnPress press) {
			super(x, y, GuiKit.SORT_W, GuiKit.SORT_H, Component.empty(), press, narration -> narration.get());
		}

		@Override
		protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
			graphics.blit(GuiKit.WIDGETS, getX(), getY(), isHoveredOrFocused() ? GuiKit.SORT_HOVER_U : GuiKit.SORT_U,
				GuiKit.SORT_V, getWidth(), getHeight());
			Font font = Minecraft.getInstance().font;
			int colour = isHoveredOrFocused() ? 0xFFFFA0 : 0xFFFFFF;
			graphics.drawString(font, CROSS, getX() + (getWidth() - font.width(CROSS) + 1) / 2, getY() + 2, colour, true);
		}
	}
}
