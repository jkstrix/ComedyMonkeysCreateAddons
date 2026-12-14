package com.comedymonkey.createaddons.client;

import java.util.ArrayList;
import java.util.List;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.content.MenuLayout;
import com.comedymonkey.createaddons.content.breeder.VillagerBreederBlockEntity;
import com.comedymonkey.createaddons.content.breeder.VillagerBreederMenu;
import com.comedymonkey.createaddons.registry.ModItems;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * A Villager Breeder's screen (spec D42): the parents and their food on the left, a gauge for the breeding wait and one
 * for the food, the babies waiting on the right, and who the parents are and what it's doing underneath. The art is the
 * Animal Pen's, with a second parent slot and two rows of output (design/gui/villager-breeder.gui.js).
 */
public class VillagerBreederScreen extends AbstractContainerScreen<VillagerBreederMenu> {
	private static final ResourceLocation TEXTURE = ComedyMonkeysCreateAddons.asResource("textures/gui/villager_breeder.png");

	// Gauge interiors, relative to the GUI origin (must match the texture)
	private static final int WAIT_X = 30, FOOD_X = 44, GAUGE_Y = 18, GAUGE_W = 10, GAUGE_H = 54;
	private static final int PARENTS_Y = 102, STATUS_Y = 112;
	private static final int WAIT = 0xFFB0745A, WAIT_TOP = 0xFFC88A6C;
	private static final int FOOD = 0xFF9C7E4E, FOOD_TOP = 0xFFB4955E;

	public VillagerBreederScreen(VillagerBreederMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		imageWidth = VillagerBreederMenu.WIDTH;
		imageHeight = MenuLayout.screenHeight(VillagerBreederMenu.HEIGHT);
		inventoryLabelX = GuiKit.inventoryLabelX(VillagerBreederMenu.WIDTH);
		inventoryLabelY = GuiKit.inventoryLabelY(VillagerBreederMenu.HEIGHT);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		renderTooltip(graphics, mouseX, mouseY);
		VillagerBreederBlockEntity be = menu.getBlockEntity();
		if (isHovering(WAIT_X, GAUGE_Y, GAUGE_W, GAUGE_H, mouseX, mouseY))
			graphics.renderComponentTooltip(font, waitTooltip(be), mouseX, mouseY);
		else if (isHovering(FOOD_X, GAUGE_Y, GAUGE_W, GAUGE_H, mouseX, mouseY))
			graphics.renderComponentTooltip(font, foodTooltip(be), mouseX, mouseY);
	}

	/** The wait gauge fills as the parents' wait runs out, and stays full while they court. */
	private static float waitFill(VillagerBreederBlockEntity be) {
		if (!be.hasTwoParents())
			return 0;
		return 1 - be.waitLeft() / (float) VillagerBreederBlockEntity.BREEDING_WAIT;
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		VillagerBreederBlockEntity be = menu.getBlockEntity();
		graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
		gauge(graphics, WAIT_X, waitFill(be), WAIT, WAIT_TOP);
		gauge(graphics, FOOD_X, Math.min(1, be.foodPoints() / (float) be.foodPerBaby()), FOOD, FOOD_TOP);

		// Faint hints in the empty slots: a Capture Bottle for each parent, and bread for the food
		RenderSystem.enableBlend();
		for (int i = 0; i < VillagerBreederBlockEntity.PARENT_SLOTS; i++)
			if (be.getParents().getStackInSlot(i).isEmpty())
				ghost(graphics, new ItemStack(ModItems.CAPTURE_BOTTLE.get()), VillagerBreederMenu.PARENT_X, VillagerBreederMenu.PARENT_Y + i * 18);
		if (be.getFood().getStackInSlot(0).isEmpty())
			ghost(graphics, new ItemStack(Items.BREAD), VillagerBreederMenu.FOOD_X, VillagerBreederMenu.FOOD_Y);
		RenderSystem.disableBlend();
	}

	private void gauge(GuiGraphics graphics, int gx, float fill, int colour, int top) {
		int height = Math.round(GAUGE_H * Math.max(0, Math.min(1, fill)));
		if (height <= 0)
			return;
		int x = leftPos + gx, bottom = topPos + GAUGE_Y + GAUGE_H;
		graphics.fill(x, bottom - height, x + GAUGE_W, bottom, colour);
		graphics.fill(x, bottom - height, x + GAUGE_W, bottom - height + 1, top);
	}

	private void ghost(GuiGraphics graphics, ItemStack stack, int x, int y) {
		graphics.renderFakeItem(stack, leftPos + x, topPos + y);
		// Dimmed by the slot's own colour drawn over it
		graphics.fill(RenderType.guiOverlay(), leftPos + x, topPos + y, leftPos + x + 16, topPos + y + 16, 0xA062645F);
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
		GuiKit.title(graphics, font, title, VillagerBreederMenu.WIDTH, GuiKit.TITLE);
		graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, GuiKit.INVENTORY_TEXT, false);
		VillagerBreederBlockEntity be = menu.getBlockEntity();
		graphics.drawString(font, be.getParentsLine(), 8, PARENTS_Y, be.parentCount() > 0 ? GuiKit.TEXT : GuiKit.BAD, false);
		GuiKit.drawFitted(graphics, font, be.getStatus(), 8, STATUS_Y, imageWidth - 16, 1, be.isReady() ? GuiKit.TEXT : GuiKit.BAD);
	}

	private List<Component> waitTooltip(VillagerBreederBlockEntity be) {
		List<Component> lines = new ArrayList<>();
		lines.add(be.getStatus());
		int left = be.waitLeft();
		if (be.hasTwoParents() && left > 0)
			lines.add(tr("gui.villager_breeder.cooldown", VillagerBreederBlockEntity.clock(left)).withStyle(ChatFormatting.GRAY));
		lines.add(tr("gui.villager_breeder.wait_hint").withStyle(ChatFormatting.GRAY));
		return lines;
	}

	private List<Component> foodTooltip(VillagerBreederBlockEntity be) {
		List<Component> lines = new ArrayList<>();
		lines.add(tr("gui.villager_breeder.food_points", be.foodPoints()));
		lines.add(tr("gui.villager_breeder.food_hint", be.foodPerBaby()).withStyle(ChatFormatting.GRAY));
		return lines;
	}

	private static MutableComponent tr(String key, Object... args) {
		return Component.translatable(ComedyMonkeysCreateAddons.MOD_ID + "." + key, args);
	}
}
