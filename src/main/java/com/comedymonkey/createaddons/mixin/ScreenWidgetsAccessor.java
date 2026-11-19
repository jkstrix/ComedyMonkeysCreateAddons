package com.comedymonkey.createaddons.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;

/**
 * Dailies lays out the screens it draws in a recording's playback without telling other mods, so the Sort and quick
 * move buttons our chests and machines add as they open are added again here, onto the screen Dailies built
 * (client/dailies), so playback shows them as the recorder saw them.
 */
@Mixin(Screen.class)
public interface ScreenWidgetsAccessor {
	@Invoker("addRenderableWidget")
	<T extends GuiEventListener & Renderable & NarratableEntry> T comedymonkeysaddons$addRenderableWidget(T widget);
}
