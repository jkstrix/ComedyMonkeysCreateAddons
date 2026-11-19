package com.comedymonkey.createaddons.client;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.content.chest.UpgradedChestView;
import com.comedymonkey.createaddons.network.SortChestPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Adds a small Sort button, an up and a down arrow, to the right of the band on upgraded chest and barrel screens. */
public final class ChestSortButton {
	private static final int WIDTH = GuiKit.SORT_W;
	private static final int HEIGHT = GuiKit.SORT_H;
	private static final String UP = "↑";
	private static final String DOWN = "↓";

	private ChestSortButton() {}

	public static void onScreenInit(ScreenEvent.Init.Post event) {
		Button button = make(event.getScreen() instanceof AbstractContainerScreen<?> screen ? screen : null, false);
		if (button != null)
			event.addListener(button);
	}

	/**
	 * The button for a screen of an upgraded chest or barrel, or null for any other screen. In a Dailies recording's
	 * playback ({@code playback}) it is only drawn, as the recorder saw it: it sends nothing.
	 */
	@Nullable
	public static Button make(@Nullable AbstractContainerScreen<?> screen, boolean playback) {
		if (screen == null || !(screen.getMenu() instanceof UpgradedChestView))
			return null;
		int x = screen.getGuiLeft() + screen.getXSize() - 7 - WIDTH;
		int y = screen.getGuiTop() + 1;
		Button button = new SortButton(x, y, b -> {
			if (!playback)
				PacketDistributor.sendToServer(new SortChestPayload());
		});
		button.setTooltip(Tooltip.create(Component.translatable(ComedyMonkeysCreateAddons.MOD_ID + ".gui.sort_chest")));
		return button;
	}

	/** The Sort button, a class of its own so a screen can tell whether it has one. */
	public static final class SortButton extends Button {
		private SortButton(int x, int y, OnPress press) {
			super(x, y, WIDTH, HEIGHT, Component.empty(), press, narration -> narration.get());
		}

		@Override
		protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
			graphics.blit(GuiKit.WIDGETS, getX(), getY(), isHoveredOrFocused() ? GuiKit.SORT_HOVER_U : GuiKit.SORT_U,
				GuiKit.SORT_V, WIDTH, HEIGHT);
			// Two arrows with a gap between them, rather than one cramped glyph
			Font font = Minecraft.getInstance().font;
			int colour = isHoveredOrFocused() ? 0xFFFFA0 : 0xFFFFFF;
			graphics.drawString(font, UP, getX() + 3, getY() + 2, colour, true);
			graphics.drawString(font, DOWN, getX() + getWidth() - 3 - font.width(DOWN), getY() + 2, colour, true);
		}
	}
}
