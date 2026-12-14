package com.comedymonkey.createaddons.client.backpack;

import org.lwjgl.glfw.GLFW;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.content.backpack.BackpackData;
import com.comedymonkey.createaddons.content.backpack.BackpackTools;
import com.comedymonkey.createaddons.content.backpack.Backpacks;
import com.comedymonkey.createaddons.content.backpack.UpgradeKind;
import com.comedymonkey.createaddons.network.BackpackKeyPayload;
import com.comedymonkey.createaddons.network.BackpackToolCyclePayload;
import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The backpack's client input: its keys (spec D42, D65: B opens it, magnet on/off and hotbar swap unbound until the
 * player binds them, all rebindable), and sneak and scroll cycling the Tool Holder's tools (D74).
 */
public final class BackpackClient {
	private static final String CATEGORY = "key.categories." + ComedyMonkeysCreateAddons.MOD_ID + ".backpack";
	public static final KeyMapping OPEN = key("backpack_open", GLFW.GLFW_KEY_B);
	public static final KeyMapping MAGNET = key("backpack_magnet", GLFW.GLFW_KEY_UNKNOWN);
	public static final KeyMapping HOTBAR = key("backpack_hotbar", GLFW.GLFW_KEY_UNKNOWN);

	private BackpackClient() {}

	private static KeyMapping key(String name, int key) {
		return new KeyMapping("key." + ComedyMonkeysCreateAddons.MOD_ID + "." + name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, key, CATEGORY);
	}

	public static void registerKeys(RegisterKeyMappingsEvent event) {
		event.register(OPEN);
		event.register(MAGNET);
		event.register(HOTBAR);
	}

	/** Each client tick: a press of a backpack key goes to the server, which finds the pack (worn, else the first). */
	private static void onClientTick(ClientTickEvent.Post event) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || player.isSpectator())
			return;
		boolean carrying = !Backpacks.carried(player).isEmpty();
		while (OPEN.consumeClick())
			if (carrying)
				PacketDistributor.sendToServer(new BackpackKeyPayload(BackpackKeyPayload.Action.OPEN));
		while (MAGNET.consumeClick())
			if (carrying)
				PacketDistributor.sendToServer(new BackpackKeyPayload(BackpackKeyPayload.Action.MAGNET));
		while (HOTBAR.consumeClick())
			if (carrying)
				PacketDistributor.sendToServer(new BackpackKeyPayload(BackpackKeyPayload.Action.HOTBAR));
	}

	public static void register() {
		NeoForge.EVENT_BUS.addListener(BackpackClient::onClientTick);
		// after Create's own scroll handling (its value boxes): a scroll it took is cancelled, and left to it
		NeoForge.EVENT_BUS.addListener(EventPriority.LOW, false, InputEvent.MouseScrollingEvent.class, BackpackClient::onScroll);
	}

	private static void onScroll(InputEvent.MouseScrollingEvent event) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.screen != null || !player.isShiftKeyDown() || player.isSpectator() || event.getScrollDeltaY() == 0)
			return;
		if (!BackpackTools.handAllowsSwap(player.getMainHandItem()))
			return;
		boolean holder = false;
		for (ItemStack pack : Backpacks.carried(player))
			holder |= Backpacks.look(pack).on(UpgradeKind.TOOL_HOLDER);
		if (!holder)
			return;
		PacketDistributor.sendToServer(new BackpackToolCyclePayload(event.getScrollDeltaY() < 0));
		event.setCanceled(true);
	}

	/** Whether a stack is something the Tool Holder takes (for tooltips and hints). */
	static boolean isTool(ItemStack stack) {
		return BackpackData.isTool(stack);
	}
}
