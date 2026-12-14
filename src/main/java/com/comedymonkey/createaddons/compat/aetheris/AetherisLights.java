package com.comedymonkey.createaddons.compat.aetheris;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.content.backpack.BackpackLook;
import com.comedymonkey.createaddons.content.backpack.Backpacks;
import com.comedymonkey.createaddons.content.backpack.UpgradeKind;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.InterModComms;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;

/**
 * The worn backpack's LED Light Upgrade as Aetheris's carried light (backpack spec D85). Aetheris lights the world round
 * the player from what they carry (a torch in hand, glowing armour) and, since its "carried_light" message, from what
 * other mods say they wear; Veil's lights it leaves to Veil, which lights only creatures and block entities with them.
 * So the LED is a level 15 light carried on the back there, as a lantern in the hand would be, in the LED's colour: an
 * undyed one Aetheris's cool white (its sea lantern's), a dyed one its dye's light as Aetheris colours a dyed lamp (the
 * Electric Lights). Seen only: the game's light levels are untouched, so mobs still spawn round a wearer.
 * <p>
 * Nothing of Aetheris is built against: the light goes as an inter-mod message, and an Aetheris without the message
 * ignores it. Which wearers Aetheris asked about lately is kept, so that BackpackGlow leaves their Veil light out (it
 * would light the wearer a second time) and keeps it where Aetheris isn't lighting (switched to vanilla, an older one).
 */
public final class AetherisLights {
	public static final String AETHERIS = "aetheris";
	/** Aetheris's cool light, relative to plain torchlight (McTerrainSource.COOL): the undyed LED. */
	private static final float[] COOL = { 0.8f, 0.95f, 1.15f };
	/** How long after Aetheris last asked about a wearer it still counts as lighting them. */
	private static final long ASKED_NANOS = 250_000_000L;
	private static final float[][] DYED = new float[DyeColor.values().length][];
	/** Wearers Aetheris asked about, by entity id, and when (System.nanoTime). Render thread. */
	private static final Map<Integer, Long> ASKED = new ConcurrentHashMap<>();

	private AetherisLights() {}

	/** Client, as mods are made: when Aetheris is installed, tells it about the LED. */
	public static void register(IEventBus modBus) {
		if (ModList.get().isLoaded(AETHERIS))
			modBus.addListener(AetherisLights::enqueue);
	}

	private static void enqueue(InterModEnqueueEvent event) {
		InterModComms.sendTo(AETHERIS, "carried_light", () -> (Function<Entity, float[]>) AetherisLights::of);
	}

	/** Whether Aetheris has lately lit this wearer's LED itself. */
	public static boolean lighting(Entity wearer) {
		Long at = ASKED.get(wearer.getId());
		return at != null && System.nanoTime() - at < ASKED_NANOS;
	}

	/** Aetheris asks: the light this creature carries on its back, as {level, red, green, blue}, or null. */
	@Nullable
	static float[] of(Entity entity) {
		// (only players wear backpacks; Aetheris asks about every creature near the camera each frame)
		// an invisible wearer's pack isn't drawn, and its light would give them away
		if (!(entity instanceof Player player) || player.isInvisible())
			return null;
		ItemStack pack = Backpacks.worn(player);
		if (pack.isEmpty())
			return null;
		BackpackLook look = Backpacks.look(pack);
		if (!look.on(UpgradeKind.LED_LIGHT))
			return null;
		long now = System.nanoTime();
		// wearers who left (logged out, changed world, died) are forgotten once there are a few
		if (ASKED.size() > 16)
			ASKED.values().removeIf(at -> now - at > ASKED_NANOS);
		ASKED.put(player.getId(), now);
		float[] colour = colour(look.ledDye());
		return new float[] { 15, colour[0], colour[1], colour[2] };
	}

	/** The LED's light relative to plain torchlight: cool white undyed, else as Aetheris colours a dyed lamp. */
	static float[] colour(@Nullable DyeColor dye) {
		if (dye == null)
			return COOL;
		float[] light = DYED[dye.ordinal()];
		if (light == null) {
			// Aetheris's dye light (McTerrainSource.dyeLight): the hue made strong, the least part taken down
			int rgb = dye.getTextureDiffuseColor();
			float red = (rgb >> 16 & 255) / 255f, green = (rgb >> 8 & 255) / 255f, blue = (rgb & 255) / 255f;
			float most = Math.max(red, Math.max(green, blue)), least = Math.min(red, Math.min(green, blue));
			if (most - least < 0.08f)
				light = new float[] { 1, 1, 1 };
			else {
				float scale = 1.15f / most;
				light = new float[] { (red - least * 0.6f) * scale, (green - least * 0.6f) * scale, (blue - least * 0.6f) * scale };
			}
			DYED[dye.ordinal()] = light;
		}
		return light;
	}
}
