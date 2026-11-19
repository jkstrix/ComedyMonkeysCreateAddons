package com.comedymonkey.createaddons.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;

/**
 * The line above the hotbar the game shows now, and for how many ticks more: a line our own client code put there (Trade
 * Bot's container picking) goes into Dailies' recordings only while the game still shows it (client/dailies).
 */
@Mixin(Gui.class)
public interface GuiOverlayMessageAccessor {
	@Accessor("overlayMessageString")
	Component comedymonkeysaddons$overlayMessage();

	@Accessor("overlayMessageTime")
	int comedymonkeysaddons$overlayMessageTime();
}
