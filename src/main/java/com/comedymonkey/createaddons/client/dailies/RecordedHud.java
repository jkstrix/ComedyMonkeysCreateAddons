package com.comedymonkey.createaddons.client.dailies;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.client.ChestSortButton;
import com.comedymonkey.createaddons.client.DailiesPlayback;
import com.comedymonkey.createaddons.client.QuickTransferControls;
import com.comedymonkey.createaddons.client.StatusLine;
import com.comedymonkey.createaddons.client.VillagerGoggles;
import com.comedymonkey.createaddons.client.jetpack.JetpackClient;
import com.comedymonkey.createaddons.client.line.LineClient;
import com.comedymonkey.createaddons.content.QuickTransferMenu;
import com.comedymonkey.createaddons.content.chest.UpgradedChestView;
import com.comedymonkey.createaddons.mixin.ScreenWidgetsAccessor;

import comedymonkey.dailies.api.compat.DailiesCompats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Our overlays as Dailies records and draws them (see {@link CreateAddonsDailies}), and the buttons put back on our
 * windows in playback. Each overlay is recorded as the recorder's game showed it, and drawn again with the mod's own
 * drawing. The encased lines the goggles show are drawn into the world: the overlay's drawing over the world only notes
 * them, and they are drawn into the world while that note is fresh, so they follow the same rule as every overlay (with
 * the recorder's HUD, riding along in first person).
 */
final class RecordedHud {
	static final String JETPACK = "jetpack";
	static final String VILLAGER_GOGGLES = "villager_goggles";
	static final String HIDDEN_LINES = "hidden_lines";
	static final String STATUS_LINE = "status_line";

	/** Counts the world's drawings, and the one the encased lines were last noted in. */
	private static long frames = 0;
	private static long hiddenNotedAt = Long.MIN_VALUE;
	@Nullable
	private static byte[] hiddenFrom;
	private static List<BlockPos> hidden = List.of();

	private RecordedHud() {}

	// ---- the buttons on our windows

	/** Whether this window is one we add buttons to as it opens. */
	static boolean hasButtons(AbstractContainerScreen<?> screen) {
		return screen.getMenu() instanceof UpgradedChestView || screen.getMenu() instanceof QuickTransferMenu;
	}

	/** Puts the Sort and quick move buttons on a window Dailies built, once (it builds it again when the size changes). */
	static void addButtons(AbstractContainerScreen<?> screen) {
		for (GuiEventListener child : screen.children())
			if (child instanceof ChestSortButton.SortButton || child instanceof QuickTransferControls.QuickButton)
				return;
		ScreenWidgetsAccessor widgets = (ScreenWidgetsAccessor) screen;
		Button sort = ChestSortButton.make(screen, true);
		if (sort != null)
			widgets.comedymonkeysaddons$addRenderableWidget(sort);
		for (Button button : QuickTransferControls.make(screen, true))
			widgets.comedymonkeysaddons$addRenderableWidget(button);
	}

	// ---- the jetpack's wind gauge

	@Nullable
	static byte[] captureGauge() {
		JetpackClient.Gauge gauge = JetpackClient.gauge();
		if (gauge == null)
			return null;
		return DailiesStates.gauge(new DailiesStates.Gauge(BuiltInRegistries.ITEM.getKey(gauge.jetpack().getItem()).toString(), gauge.fill(),
			gauge.mode(), gauge.x(), gauge.y(), gauge.scale()));
	}

	static void drawGauge(GuiGraphics graphics, byte[] state, float partialTick) {
		DailiesStates.Gauge recorded = DailiesStates.readGauge(state);
		ResourceLocation item = ResourceLocation.tryParse(recorded.item());
		if (item == null || !BuiltInRegistries.ITEM.containsKey(item))
			return;
		JetpackClient.drawGauge(graphics, new JetpackClient.Gauge(new ItemStack(BuiltInRegistries.ITEM.get(item)), recorded.fill(), recorded.mode(),
			recorded.x(), recorded.y(), recorded.scale()));
	}

	// ---- the villager goggles

	@Nullable
	static byte[] captureGoggles() {
		VillagerGoggles.Shown shown = VillagerGoggles.shown();
		RegistryAccess registries = CreateAddonsDailies.registries();
		if (shown == null || registries == null)
			return null;
		return DailiesStates.goggles(new DailiesStates.Goggles(shown.lines(), shown.trades(), shown.hoverTicks()), registries);
	}

	static void drawGoggles(GuiGraphics graphics, byte[] state, float partialTick) {
		RegistryAccess registries = CreateAddonsDailies.registries();
		if (registries == null)
			return;
		DailiesStates.Goggles recorded = DailiesStates.readGoggles(state, registries);
		// Faded in as far as it had been; once it was all the way in, the moment between ticks adds nothing
		float between = recorded.hoverTicks() >= DailiesStates.FADE_TICKS ? 0 : partialTick;
		VillagerGoggles.paint(graphics, new VillagerGoggles.Shown(recorded.lines(), recorded.trades(), recorded.hoverTicks()), between);
	}

	// ---- the encased lines seen through goggles

	@Nullable
	static byte[] captureHiddenLines() {
		List<BlockPos> lines = LineClient.hiddenLines();
		if (lines.isEmpty())
			return null;
		long[] positions = new long[lines.size()];
		for (int i = 0; i < positions.length; i++)
			positions[i] = lines.get(i).asLong();
		// The chunks keep no order of their own: sorted, the same lines write the same bytes
		Arrays.sort(positions);
		return DailiesStates.hiddenLines(new DailiesStates.HiddenLines(positions));
	}

	/** The overlay's drawing over the world: notes the lines, for {@link #drawWorld} to draw into it. */
	static void noteHiddenLines(GuiGraphics graphics, byte[] state, float partialTick) {
		if (hiddenFrom == null || !Arrays.equals(hiddenFrom, state)) {
			hiddenFrom = state;
			List<BlockPos> lines = new ArrayList<>();
			for (long pos : DailiesStates.readHiddenLines(state).positions())
				lines.add(BlockPos.of(pos));
			hidden = lines;
		}
		hiddenNotedAt = frames;
	}

	/** In playback, after the translucent blocks as the live game draws them: the lines last noted, while the note is fresh. */
	static void drawWorld(RenderLevelStageEvent event) {
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS)
			return;
		frames++;
		Minecraft mc = Minecraft.getInstance();
		if (hidden.isEmpty() || hiddenNotedAt < frames - 3 || mc.level == null || !DailiesPlayback.active() || !overlaysShown()) {
			if (!DailiesPlayback.active()) {
				hidden = List.of();
				hiddenFrom = null;
			}
			return;
		}
		LineClient.drawLines(event.getPoseStack(), event.getCamera().getPosition(), mc.level, hidden);
	}

	/** Whether Dailies shows overlays now. A Dailies whose API has no such question draws overlays only when it would. */
	private static boolean overlaysShown() {
		try {
			return DailiesCompats.overlaysShown();
		} catch (LinkageError older) {
			return true;
		}
	}

	// ---- the line above the hotbar

	@Nullable
	static byte[] captureStatus() {
		StatusLine.Showing showing = StatusLine.showing();
		RegistryAccess registries = CreateAddonsDailies.registries();
		if (showing == null || registries == null)
			return null;
		return DailiesStates.status(new DailiesStates.Status(showing.line(), showing.ticksLeft()), registries);
	}

	/** As the game's Gui draws its line above the hotbar, fading out over its last second. */
	static void drawStatus(GuiGraphics graphics, byte[] state, float partialTick) {
		RegistryAccess registries = CreateAddonsDailies.registries();
		if (registries == null)
			return;
		DailiesStates.Status recorded = DailiesStates.readStatus(state, registries);
		float left = recorded.ticksLeft() - partialTick;
		int alpha = Math.min(255, (int) (left * 255.0F / 20.0F));
		if (alpha <= 8)
			return;
		Component line = recorded.line();
		Font font = Minecraft.getInstance().font;
		graphics.pose().pushPose();
		try {
			graphics.pose().translate(graphics.guiWidth() / 2.0F, graphics.guiHeight() - 68.0F, 0.0F);
			int width = font.width(line);
			graphics.drawStringWithBackdrop(font, line, -width / 2, -4, width, 0xFF_FFFF | (alpha << 24 & 0xFF00_0000));
		} finally {
			graphics.pose().popPose();
		}
	}
}
