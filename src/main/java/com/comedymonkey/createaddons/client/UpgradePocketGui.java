package com.comedymonkey.createaddons.client;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.content.MenuLayout;
import com.comedymonkey.createaddons.content.chest.ChestTier;
import com.comedymonkey.createaddons.content.chest.CraftingBarrelBlock;
import com.comedymonkey.createaddons.content.chest.UpgradedBarrelBlock;
import com.comedymonkey.createaddons.content.chest.UpgradePocket;
import com.comedymonkey.createaddons.content.chest.UpgradePocketMenu;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

/**
 * Draws an upgraded chest's (or barrel's) {@link UpgradePocket}: a small panel in the kit's style to the right of the
 * screen, its band in the tier's colour, and the upgrade slot. Hovering the slot explains the tier and whether the
 * upgrade can come out. Built by design/gui/chest-upgrade-slot.gui.js.
 */
public final class UpgradePocketGui {
	private static final ResourceLocation TEXTURE = ComedyMonkeysCreateAddons.asResource("textures/gui/upgrade_pocket.png");
	private static final int SHEET = 64;

	private UpgradePocketGui() {}

	@Nullable
	private static UpgradePocket pocketOf(AbstractContainerScreen<?> screen) {
		return screen.getMenu() instanceof UpgradePocketMenu menu ? menu.pocket() : null;
	}

	/** The pocket on screen, or null if the screen has none (JEI keeps its item list off it). */
	@Nullable
	public static Rect2i area(AbstractContainerScreen<?> screen) {
		UpgradePocket pocket = pocketOf(screen);
		return pocket == null ? null
			: new Rect2i(screen.getGuiLeft() + pocket.left(), screen.getGuiTop(), UpgradePocket.WIDTH, UpgradePocket.HEIGHT);
	}

	/**
	 * For the screen's hasClickedOutside: a click on the pocket, or in the gap between it and the panel, is a click
	 * inside (a near miss with an upgrade on the cursor mustn't throw it on the ground).
	 */
	public static boolean contains(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
		Rect2i area = area(screen);
		return area != null && mouseX >= area.getX() - MenuLayout.GAP && mouseX < area.getX() + area.getWidth()
			&& mouseY >= area.getY() && mouseY < area.getY() + area.getHeight();
	}

	/**
	 * From the screen's init, right after super.init(): the panel's left edge, moved left if the pocket beside it
	 * would run off a narrow screen (the 300-wide Crafting Barrel at a large GUI scale).
	 */
	public static int fitLeft(AbstractContainerScreen<?> screen, int leftPos) {
		UpgradePocket pocket = pocketOf(screen);
		if (pocket == null)
			return leftPos;
		int over = leftPos + pocket.left() + UpgradePocket.WIDTH - screen.width;
		return over > 0 ? Math.max(0, leftPos - over) : leftPos;
	}

	/** From the screen's renderBg. */
	public static void renderBg(GuiGraphics graphics, AbstractContainerScreen<?> screen) {
		UpgradePocket pocket = pocketOf(screen);
		if (pocket == null)
			return;
		int x = screen.getGuiLeft() + pocket.left(), y = screen.getGuiTop();
		graphics.blit(TEXTURE, x, y, 0, 0, UpgradePocket.WIDTH, UpgradePocket.HEIGHT, SHEET, SHEET);
		ChestTier tier = pocket.tier();
		if (tier != null)
			GuiKit.tintBand(graphics, TEXTURE, x, y, UpgradePocket.WIDTH, SHEET, SHEET, tier);
	}

	/**
	 * From the screen's render, instead of its own tooltip while the empty cursor is over the upgrade slot. Returns
	 * true if it drew one.
	 */
	public static boolean renderTooltip(GuiGraphics graphics, Font font, AbstractContainerScreen<?> screen, int mouseX,
										int mouseY) {
		UpgradePocket pocket = pocketOf(screen);
		if (pocket == null || !screen.getMenu().getCarried().isEmpty() || screen.getSlotUnderMouse() != pocket.slot())
			return false;
		graphics.renderComponentTooltip(font, lines(pocket), mouseX, mouseY);
		return true;
	}

	private static List<Component> lines(UpgradePocket pocket) {
		List<Component> lines = new ArrayList<>();
		ChestTier tier = pocket.tier();
		if (tier == null) {
			// A plain Crafting Barrel: nothing in it yet
			lines.add(tr("gui.chest_upgrade.empty"));
			return lines;
		}
		lines.add(tier.chestName());
		lines.add(tr("gui.chest_upgrade.stack_size", tier.multiplier()).withStyle(ChatFormatting.GOLD));
		lines.add(tr("gui.chest_upgrade.per_slot", 64 * tier.multiplier()).withStyle(ChatFormatting.GRAY));
		if (pocket.halves() > 1)
			lines.add(tr("gui.chest_upgrade.double", pocket.halves()).withStyle(ChatFormatting.GRAY));

		if (pocket.canRemoveUpgrade()) {
			lines.add(tr(removableKey(pocket)).withStyle(ChatFormatting.DARK_GRAY));
		} else {
			lines.add(tr("gui.chest_upgrade.too_full").withStyle(ChatFormatting.RED));
			// Every tier its stacks fit, not just "this or better": the config can give a higher tier smaller stacks
			MutableComponent fitting = Component.empty();
			for (ChestTier fits : ChestTier.values())
				if (pocket.tierFits(fits))
					fitting.append(fitting.getSiblings().isEmpty() ? Component.empty() : Component.literal(", "))
						.append(fits.chestName());
			if (!fitting.getSiblings().isEmpty())
				lines.add(tr("gui.chest_upgrade.lowest_tier", fitting).withStyle(ChatFormatting.RED));
		}
		return lines;
	}

	/** What taking the upgrade out leaves: a vanilla chest or barrel, or a plain Crafting Barrel. */
	private static String removableKey(UpgradePocket pocket) {
		var level = Minecraft.getInstance().level;
		Block block = level == null ? null : level.getBlockState(pocket.pos()).getBlock();
		if (block instanceof CraftingBarrelBlock)
			return "gui.chest_upgrade.removable_crafting_barrel";
		if (block instanceof UpgradedBarrelBlock)
			return "gui.chest_upgrade.removable_barrel";
		return "gui.chest_upgrade.removable";
	}

	private static MutableComponent tr(String key, Object... args) {
		return Component.translatable(ComedyMonkeysCreateAddons.MOD_ID + "." + key, args);
	}
}
