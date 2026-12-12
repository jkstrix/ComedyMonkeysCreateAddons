package com.comedymonkey.createaddons.client;

import java.util.ArrayList;
import java.util.List;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.content.MenuLayout;
import com.comedymonkey.createaddons.content.breeder.VillagerBreederBlockEntity;
import com.comedymonkey.createaddons.content.breeder.VillagerNurseryBlockEntity;
import com.comedymonkey.createaddons.content.breeder.VillagerNurseryMenu;
import com.comedymonkey.createaddons.registry.ModItems;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A Villager Nursery's screen (spec D10): its six cradles as two rows of three, each growing baby with a bar along the
 * bottom of its slot (as an item's durability bar) and its time left when hovered, and what it's doing underneath. The
 * art is the Breeder's, with only its output grid kept (design/gui/villager-nursery.gui.js).
 */
public class VillagerNurseryScreen extends AbstractContainerScreen<VillagerNurseryMenu> {
	private static final ResourceLocation TEXTURE = ComedyMonkeysCreateAddons.asResource("textures/gui/villager_nursery.png");
	private static final int COUNT_Y = 62, STATUS_Y = 74;
	/** The growth bar: the Breeder's food-gauge colours, on the dark of an item's durability bar. */
	private static final int BAR_BACK = 0xFF1E2020, BAR = 0xFF9C7E4E;

	public VillagerNurseryScreen(VillagerNurseryMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		imageWidth = VillagerNurseryMenu.WIDTH;
		imageHeight = MenuLayout.screenHeight(VillagerNurseryMenu.HEIGHT);
		inventoryLabelX = GuiKit.inventoryLabelX(VillagerNurseryMenu.WIDTH);
		inventoryLabelY = GuiKit.inventoryLabelY(VillagerNurseryMenu.HEIGHT);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		Slot hovered = hoveredSlot;
		VillagerNurseryBlockEntity be = menu.getBlockEntity();
		// as vanilla: no tooltip while carrying something
		if (!menu.getCarried().isEmpty())
			return;
		if (hovered != null && hovered.index < VillagerNurseryBlockEntity.SLOTS && VillagerNurseryBlockEntity.isBaby(hovered.getItem()))
			graphics.renderComponentTooltip(font, babyTooltip(be, hovered), mouseX, mouseY);
		else
			renderTooltip(graphics, mouseX, mouseY);
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
		// a faint Baby Villager in each empty cradle: what goes in
		VillagerNurseryBlockEntity be = menu.getBlockEntity();
		RenderSystem.enableBlend();
		for (int i = 0; i < VillagerNurseryBlockEntity.SLOTS; i++)
			if (be.getSlots().getStackInSlot(i).isEmpty())
				ghost(graphics, new ItemStack(ModItems.BABY_VILLAGER.get()), slotX(i), slotY(i));
		RenderSystem.disableBlend();
	}

	private static int slotX(int i) {
		return VillagerNurseryMenu.SLOTS_X + (i % 3) * 18;
	}

	private static int slotY(int i) {
		return VillagerNurseryMenu.SLOTS_Y + (i / 3) * 18;
	}

	private void ghost(GuiGraphics graphics, ItemStack stack, int x, int y) {
		graphics.renderFakeItem(stack, leftPos + x, topPos + y);
		// Dimmed by the slot's own colour drawn over it
		graphics.fill(RenderType.guiOverlay(), leftPos + x, topPos + y, leftPos + x + 16, topPos + y + 16, 0xA062645F);
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
		GuiKit.title(graphics, font, title, VillagerNurseryMenu.WIDTH, GuiKit.TITLE);
		graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, GuiKit.INVENTORY_TEXT, false);
		VillagerNurseryBlockEntity be = menu.getBlockEntity();
		// each growing baby's bar, over its item like a durability bar (labels draw after the items)
		graphics.pose().pushPose();
		graphics.pose().translate(0, 0, 200);
		for (int i = 0; i < VillagerNurseryBlockEntity.SLOTS; i++) {
			if (!VillagerNurseryBlockEntity.isBaby(be.getSlots().getStackInSlot(i)))
				continue;
			int x = slotX(i) + 2, y = slotY(i) + 13;
			graphics.fill(x, y, x + 13, y + 2, BAR_BACK);
			graphics.fill(x, y, x + Math.round(13 * be.growthOf(i)), y + 1, BAR);
		}
		graphics.pose().popPose();
		int width = VillagerNurseryMenu.WIDTH;
		Component count = be.getCountLine(), status = be.getStatus();
		graphics.drawString(font, count, (width - font.width(count)) / 2, COUNT_Y, GuiKit.TEXT, false);
		boolean good = be.isGrowing() || be.adults() > 0;
		graphics.drawString(font, status, (width - font.width(status)) / 2, STATUS_Y, good ? GuiKit.TEXT : GuiKit.BAD, false);
	}

	private List<Component> babyTooltip(VillagerNurseryBlockEntity be, Slot slot) {
		List<Component> lines = new ArrayList<>(getTooltipFromContainerItem(slot.getItem()));
		lines.add(Component.translatable(ComedyMonkeysCreateAddons.MOD_ID + ".gui.villager_nursery.grows_in",
			VillagerBreederBlockEntity.clock(be.growthLeft(slot.index))).withStyle(ChatFormatting.GRAY));
		if (!be.isRunning())
			lines.add(Component.translatable(ComedyMonkeysCreateAddons.MOD_ID + ".gui.villager_breeder.needs_rotation")
				.withStyle(ChatFormatting.RED));
		return lines;
	}
}
