package com.comedymonkey.createaddons.compat.veil;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.content.backpack.BackpackBlock;
import com.comedymonkey.createaddons.content.backpack.BackpackBlockEntity;
import com.comedymonkey.createaddons.content.backpack.BackpackLook;
import com.comedymonkey.createaddons.content.backpack.Backpacks;
import com.comedymonkey.createaddons.content.backpack.UpgradeKind;
import com.comedymonkey.createaddons.content.light.LightColours;

import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.api.client.render.dynamicbuffer.DynamicBufferType;
import foundry.veil.api.client.render.light.data.PointLightData;
import foundry.veil.api.client.render.light.renderer.LightRenderHandle;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * The LED Light Upgrade's light (backpack spec D85): a Veil point light that follows whoever wears a pack with its LED
 * on, and one over a placed pack whose LED is on. Worn, it's light to see by only (no vanilla light, so mobs still
 * spawn); placed, the block is also a level 15 light. Cool white undyed, else its dye's colour, as the Electric Lights.
 */
public final class BackpackGlow {
	/** Cool white, the undyed LED (D85). */
	private static final float[] COOL = { 0.86f, 0.93f, 1.0f };
	/**
	 * Worn, the LED is the only light there is (no block light), so it lights as a full lamp does: as far as a level 15
	 * block (15 blocks) and, at its brightest channel, about as bright close by. Aetheris takes a Veil light's colour to
	 * the power 2.2 times its brightness as linear light, and a level 15 block as about 1 (CreatureLights.asAdded), so
	 * the brightness is set from the dye's colour to bring its brightest channel there. Placed, the block is a level 15
	 * light already: its Veil light only tints that, dimmer and shorter.
	 */
	private static final float WORN_LINEAR = 1.2f, WORN_RADIUS = 15, PLACED_BRIGHTNESS = 0.35f, PLACED_RADIUS = 10, SEEN_FROM = 96;
	private static final ResourceLocation HOLD = ComedyMonkeysCreateAddons.asResource("backpack_glow");

	private static final class Glow {
		LightRenderHandle<PointLightData> handle;
		float r = -1, g, b;
		double x = Double.NaN, y, z;
	}

	private static final Map<Object, Glow> GLOWS = new HashMap<>();
	/** This frame's lights, reused each frame. */
	private static final Map<Object, Glow> SEEN = new HashMap<>();
	/** Placed packs loaded in the player's world; those lit are given a light. */
	private static final Set<BackpackBlockEntity> PLACED = ConcurrentHashMap.newKeySet();
	private static boolean held;

	private BackpackGlow() {}

	public static void install() {
		BackpackBlockEntity.clientLooks = BackpackGlow::changed;
		NeoForge.EVENT_BUS.addListener(BackpackGlow::frame);
		NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> {
			if (event.getLevel().isClientSide()) {
				GLOWS.values().forEach(BackpackGlow::free);
				GLOWS.clear();
				PLACED.clear();
			}
		});
	}

	private static void changed(BackpackBlockEntity pack) {
		if (pack.isRemoved())
			PLACED.remove(pack);
		else
			PLACED.add(pack);
	}

	private static void frame(RenderFrameEvent.Pre event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) {
			if (!GLOWS.isEmpty()) {
				GLOWS.values().forEach(BackpackGlow::free);
				GLOWS.clear();
			}
			hold(false);
			return;
		}
		float pt = event.getPartialTick().getGameTimeDeltaPartialTick(false);
		Map<Object, Glow> seen = SEEN;
		seen.clear();
		for (Player player : mc.level.players()) {
			// spectators and invisible players show no pack, so no light either
			if (player.isSpectator() || player.isInvisible() || player.distanceToSqr(mc.player) > SEEN_FROM * SEEN_FROM)
				continue;
			ItemStack pack = Backpacks.worn(player);
			BackpackLook look = Backpacks.look(pack);
			if (pack.isEmpty() || !look.on(UpgradeKind.LED_LIGHT))
				continue;
			// Aetheris lights the world round them with it as a carried light: Veil's would light the wearer twice
			if (com.comedymonkey.createaddons.compat.aetheris.AetherisLights.lighting(player))
				continue;
			seen.put(player.getUUID(), light(player.getUUID(), worn(player, pt), look.ledDye(), -1, WORN_RADIUS, false));
		}
		for (Iterator<BackpackBlockEntity> it = PLACED.iterator(); it.hasNext(); ) {
			BackpackBlockEntity pack = it.next();
			if (pack.isRemoved() || pack.getLevel() != mc.level) {
				it.remove();
				continue;
			}
			if (!pack.getBlockState().getValue(BackpackBlock.LIT))
				continue;
			// just over the pack, out of its model (which would shadow it); walls still stop it
			Vec3 at = Vec3.atCenterOf(pack.getBlockPos()).add(0, 0.6, 0);
			seen.put(pack, light(pack, at, pack.look().ledDye(), PLACED_BRIGHTNESS, PLACED_RADIUS, true));
		}
		for (Iterator<Map.Entry<Object, Glow>> it = GLOWS.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<Object, Glow> e = it.next();
			if (!seen.containsKey(e.getKey())) {
				free(e.getValue());
				it.remove();
			}
		}
		hold(!GLOWS.isEmpty());
	}

	/** Where a worn pack's LED is: high on the back, by the left shoulder (the worn model's led part). */
	private static Vec3 worn(Player player, float pt) {
		double x = Mth.lerp(pt, player.xo, player.getX()), y = Mth.lerp(pt, player.yo, player.getY()), z = Mth.lerp(pt, player.zo, player.getZ());
		float yaw = Mth.lerp(pt, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
		// just outside the lens: inside the pack, a ray-traced renderer (Aetheris) has the pack's own faces block it
		double back = 0.62, side = 0.22;
		double fx = -Mth.sin(yaw), fz = Mth.cos(yaw);
		double sx = -fz, sz = fx;
		double height = player.isCrouching() ? 1.15 : 1.45;
		return new Vec3(x - fx * back + sx * side, y + height, z - fz * back + sz * side);
	}

	/** {@code shadowed}: whether terrain stops it (a placed pack's); a worn one's moves with its wearer and isn't stopped. */
	/** {@code brightness} -1: a full lamp's, worked out from the colour (WORN_LINEAR). */
	private static Glow light(Object key, Vec3 at, @Nullable DyeColor dye, float brightness, float radius, boolean shadowed) {
		Glow glow = GLOWS.computeIfAbsent(key, k -> new Glow());
		if (glow.handle == null || !glow.handle.isValid()) {
			glow.handle = VeilRenderSystem.renderer().getLightRenderer().addLight(new PointLightData());
			PointLightData light = glow.handle.getLightData();
			light.setRadius(radius);
			// a worn light sits in its own pack and wearer, which would stop it in a renderer that traces shadows
			light.setOcclusionEnabled(shadowed);
			glow.r = -1;
			glow.x = Double.NaN;
		}
		PointLightData light = glow.handle.getLightData();
		boolean dirty = false;
		float[] c = dye == null ? COOL : LightColours.cast(dye, LightColours.lens(dye));
		if (c[0] != glow.r || c[1] != glow.g || c[2] != glow.b) {
			light.setColor(c[0], c[1], c[2]);
			light.setBrightness(brightness >= 0 ? brightness : fullLamp(c));
			glow.r = c[0];
			glow.g = c[1];
			glow.b = c[2];
			dirty = true;
		}
		if (at.x != glow.x || at.y != glow.y || at.z != glow.z) {
			light.setPosition(at.x, at.y, at.z);
			glow.x = at.x;
			glow.y = at.y;
			glow.z = at.z;
			dirty = true;
		}
		if (dirty)
			glow.handle.markDirty();
		return glow;
	}

	/** The brightness that brings a colour's brightest channel to a full lamp's light (WORN_LINEAR), within reason. */
	static float fullLamp(float[] colour) {
		double most = 0;
		for (float channel : colour)
			most = Math.max(most, Math.pow(Math.max(0, channel), 2.2));
		// (a dark dye's light is dim, not blown out: at most three times a white one's)
		return most > 0 ? (float) Math.min(WORN_LINEAR / most, 3 * WORN_LINEAR) : 0;
	}

	private static void free(Glow glow) {
		if (glow != null && glow.handle != null) {
			if (glow.handle.isValid())
				glow.handle.free();
			glow.handle = null;
		}
	}

	/** Holds Veil's light buffers on while any glow is lit, as the Electric Lights' glows do (see LightGlow). */
	private static void hold(boolean on) {
		if (on == held)
			return;
		held = on;
		if (on)
			VeilRenderSystem.renderer().enableBuffers(HOLD, DynamicBufferType.ALBEDO, DynamicBufferType.NORMAL);
		else
			VeilRenderSystem.renderer().disableBuffers(HOLD);
	}
}
