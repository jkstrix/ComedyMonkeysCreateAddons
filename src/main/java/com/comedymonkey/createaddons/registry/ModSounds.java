package com.comedymonkey.createaddons.registry;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.google.gson.JsonParser;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mod's own sounds. Trade Bot's are registered from the {@code trade_bot.*} entries of our sounds.json, which
 * {@code design/sound/export-game.js} writes from the approved sound design, so the two can never drift apart.
 */
public final class ModSounds {
	public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
		DeferredRegister.create(Registries.SOUND_EVENT, ComedyMonkeysCreateAddons.MOD_ID);

	private static final String SOUNDS_JSON = "/assets/" + ComedyMonkeysCreateAddons.MOD_ID + "/sounds.json";
	private static final String TRADE_BOT_PREFIX = "trade_bot.";

	/** Trade Bot's sounds by event id (the cue file's id, e.g. "roll_loop"). */
	public static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> TRADE_BOT = registerTradeBot();
	/**
	 * The Geothermal Turbine's sounds by event id, from the {@code geothermal_turbine.*} entries that
	 * {@code design/sound/geothermal-turbine/export-game.js} writes.
	 */
	public static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> TURBINE = registerPrefixed("geothermal_turbine.");
	/** The Lava Generator's and the Electric Motor's sounds, which {@code design/sound/export-block.js} writes. */
	public static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> GENERATOR = registerPrefixed("lava_generator.");
	public static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> MOTOR = registerPrefixed("electric_motor.");
	/** The Clockwork Dynamo's sounds (design/sound/clockwork-dynamo), written by {@code design/sound/export-block.js} too. */
	public static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> DYNAMO = registerPrefixed("clockwork_dynamo.");
	/** The Industrial Battery's sounds (the plain Battery is silent in use). */
	public static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> BATTERY = registerPrefixed("industrial_battery.");
	/** Both Magma Engines' sounds (the Supercharged one plays them a little higher, and adds the blower). */
	public static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> ENGINE = registerPrefixed("magma_engine.");
	/** The Pressure Crucible's sounds: the gears, the screw's creak, the crunch and the burner's fire. */
	public static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> CRUCIBLE = registerPrefixed("pressure_crucible.");

	/**
	 * The Trade Master's: Trade Bot's sounds on the same files, with his own subtitles (design/specs/trade-master.md
	 * D39), from the {@code trade_master.*} entries that {@code design/sound/export-trade-master.js} writes.
	 */
	public static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> TRADE_MASTER = registerPrefixed("trade_master.");

	/** Helper Bot's sounds, from the {@code helper_bot.*} entries that {@code design/sound/helper-bot/export-game.js} writes. */
	public static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> HELPER_BOT = registerPrefixed("helper_bot.");

	/** The Clockwork Juggernaut's sounds, from the entries {@code design/sound/clockwork-juggernaut/export-game.js} writes. */
	public static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> JUGGERNAUT = registerPrefixed("clockwork_juggernaut.");

	/** The Clockwork Jetpack's and its Winding Station's sounds, from the entries {@code design/sound/clockwork-jetpack/export-game.js} writes. */
	public static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> JETPACK = registerPrefixed("clockwork_jetpack.");

	/** The Spring Catapult's sounds, from the entries {@code design/sound/player-catapult/export-game.js} writes. */
	public static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> CATAPULT = registerPrefixed("spring_catapult.");

	/** The Electric Lights' sounds (design/sound/electric-lights): lit lights are silent, these mark changes. */
	public static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> LIGHTS = registerPrefixed("lights.");

	private ModSounds() {}

	/** One of the Electric Lights' sounds; throws for an unknown id. */
	public static SoundEvent light(String id) {
		return get(LIGHTS, id, "Electric Lights");
	}

	/** One of the Clockwork Juggernaut's sounds, or null for an id the sound design doesn't have. */
	@org.jetbrains.annotations.Nullable
	public static SoundEvent juggernaut(String id) {
		DeferredHolder<SoundEvent, SoundEvent> holder = JUGGERNAUT.get(id);
		return holder == null ? null : holder.get();
	}

	/** One of the Spring Catapult's sounds; throws for an unknown id. */
	public static SoundEvent catapult(String id) {
		return get(CATAPULT, id, "Spring Catapult");
	}

	/** One of the Clockwork Jetpack's sounds, or null for an id the sound design doesn't have. */
	@org.jetbrains.annotations.Nullable
	public static SoundEvent jetpack(String id) {
		DeferredHolder<SoundEvent, SoundEvent> holder = JETPACK.get(id);
		return holder == null ? null : holder.get();
	}

	/** One of Helper Bot's sounds, or null for an id the sound design doesn't have. */
	@org.jetbrains.annotations.Nullable
	public static SoundEvent helperBot(String id) {
		DeferredHolder<SoundEvent, SoundEvent> holder = HELPER_BOT.get(id);
		return holder == null ? null : holder.get();
	}

	/** One of the Lava Generator's sounds; throws for an unknown id. */
	public static SoundEvent generator(String id) {
		return get(GENERATOR, id, "Lava Generator");
	}

	/** One of the Electric Motor's sounds; throws for an unknown id. */
	public static SoundEvent motor(String id) {
		return get(MOTOR, id, "Electric Motor");
	}

	/** One of the Clockwork Dynamo's sounds; throws for an unknown id. */
	public static SoundEvent dynamo(String id) {
		return get(DYNAMO, id, "Clockwork Dynamo");
	}

	/** One of the Industrial Battery's sounds; throws for an unknown id. */
	public static SoundEvent battery(String id) {
		return get(BATTERY, id, "Industrial Battery");
	}

	/** One of the Magma Engines' sounds; throws for an unknown id. */
	public static SoundEvent engine(String id) {
		return get(ENGINE, id, "Magma Engine");
	}

	/** One of the Pressure Crucible's sounds; throws for an unknown id. */
	public static SoundEvent crucible(String id) {
		return get(CRUCIBLE, id, "Pressure Crucible");
	}

	/**
	 * The Monster Cages' and the Fish Tanks' sounds, which {@code design/sound/monster-cage/export-game.js} writes. Their
	 * vanilla sounds (the monsters' own, the Wither, the trident, the bucket) are played as Minecraft's own events.
	 */
	public static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> CAGE = registerPrefixed("monster_cage.");
	public static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> TANK = registerPrefixed("fish_tank.");

	/** One of the Monster Cages' sounds; throws for an unknown id. */
	public static SoundEvent cage(String id) {
		return get(CAGE, id, "Monster Cage");
	}

	/** One of the Fish Tanks' sounds; throws for an unknown id. */
	public static SoundEvent tank(String id) {
		return get(TANK, id, "Fish Tank");
	}

	private static SoundEvent get(Map<String, DeferredHolder<SoundEvent, SoundEvent>> sounds, String id, String block) {
		DeferredHolder<SoundEvent, SoundEvent> holder = sounds.get(id);
		if (holder == null)
			throw new IllegalArgumentException("no " + block + " sound " + id);
		return holder.get();
	}

	/** One of the Geothermal Turbine's sounds; throws for an unknown id. */
	public static SoundEvent turbine(String id) {
		DeferredHolder<SoundEvent, SoundEvent> holder = TURBINE.get(id);
		if (holder == null)
			throw new IllegalArgumentException("no Geothermal Turbine sound " + id);
		return holder.get();
	}

	private static Map<String, DeferredHolder<SoundEvent, SoundEvent>> registerPrefixed(String prefix) {
		Map<String, DeferredHolder<SoundEvent, SoundEvent>> sounds = new LinkedHashMap<>();
		try (InputStream in = ModSounds.class.getResourceAsStream(SOUNDS_JSON)) {
			if (in == null)
				throw new IllegalStateException("missing " + SOUNDS_JSON);
			try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
				for (String key : JsonParser.parseReader(reader).getAsJsonObject().keySet())
					if (key.startsWith(prefix))
						sounds.put(key.substring(prefix.length()), SOUND_EVENTS.register(key,
							() -> SoundEvent.createVariableRangeEvent(ComedyMonkeysCreateAddons.asResource(key))));
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return Collections.unmodifiableMap(sounds);
	}

	/** One of a bot's sounds, Trade Bot's or the Trade Master's own by its kind; throws for an unknown id. */
	public static SoundEvent bot(com.comedymonkey.createaddons.content.tradebot.BotKind kind, String id) {
		if (kind != com.comedymonkey.createaddons.content.tradebot.BotKind.TRADE_MASTER)
			return tradeBot(id);
		DeferredHolder<SoundEvent, SoundEvent> holder = TRADE_MASTER.get(id);
		if (holder == null)
			throw new IllegalArgumentException("no Trade Master sound " + id);
		return holder.get();
	}

	/** One of Trade Bot's sounds; throws for an unknown id, since ids are fixed by the sound design. */
	public static SoundEvent tradeBot(String id) {
		DeferredHolder<SoundEvent, SoundEvent> holder = TRADE_BOT.get(id);
		if (holder == null)
			throw new IllegalArgumentException("no Trade Bot sound " + id);
		return holder.get();
	}

	private static Map<String, DeferredHolder<SoundEvent, SoundEvent>> registerTradeBot() {
		Map<String, DeferredHolder<SoundEvent, SoundEvent>> sounds = new LinkedHashMap<>();
		try (InputStream in = ModSounds.class.getResourceAsStream(SOUNDS_JSON)) {
			if (in == null)
				throw new IllegalStateException("missing " + SOUNDS_JSON);
			try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
				for (String key : JsonParser.parseReader(reader).getAsJsonObject().keySet()) {
					if (!key.startsWith(TRADE_BOT_PREFIX))
						continue;
					sounds.put(key.substring(TRADE_BOT_PREFIX.length()), SOUND_EVENTS.register(key,
						() -> SoundEvent.createVariableRangeEvent(ComedyMonkeysCreateAddons.asResource(key))));
				}
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return Collections.unmodifiableMap(sounds);
	}
}
