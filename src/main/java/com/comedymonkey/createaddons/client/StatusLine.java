package com.comedymonkey.createaddons.client;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.mixin.GuiOverlayMessageAccessor;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * A line above the hotbar put there by our own client code, which no packet carries (Trade Bot's container picking says
 * what to do, and when it's done). It is noted as it is put up, so Dailies' recordings can keep it while the game shows
 * it (client/dailies); lines the server sends reach recordings as any other message does.
 */
public final class StatusLine {
	@Nullable
	private static Component shown;

	private StatusLine() {}

	/** Puts the line up, as the game puts up a line from the server. */
	public static void show(Component line) {
		Minecraft.getInstance().gui.setOverlayMessage(line, false);
		shown = line;
	}

	/** The line we put up and the ticks it has left, while the game still shows that very line; null otherwise. */
	@Nullable
	public static Showing showing() {
		Component line = shown;
		Minecraft mc = Minecraft.getInstance();
		if (line == null || mc.options.hideGui)
			return null;
		GuiOverlayMessageAccessor gui = (GuiOverlayMessageAccessor) mc.gui;
		int ticksLeft = gui.comedymonkeysaddons$overlayMessageTime();
		if (gui.comedymonkeysaddons$overlayMessage() != line || ticksLeft <= 0) {
			if (gui.comedymonkeysaddons$overlayMessage() != line)
				shown = null;
			return null;
		}
		return new Showing(line, ticksLeft);
	}

	public record Showing(Component line, int ticksLeft) {}
}
