package com.comedymonkey.createaddons.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.testutil.ModResourceFiles;
import com.google.gson.JsonObject;

/**
 * The light sources the block models declare with NeoForge's per-quad light ({@code "neoforge_data": {"block_light"}}),
 * so a renderer reads which faces glow instead of guessing: only the light source, never its casing, and only in the lit
 * models. Written by the exporters in design/models ({@code applyGlow}).
 */
class EmissiveModelsTest {
	private static JsonObject model(String name) {
		Path file = ModResourceFiles.find("assets", ComedyMonkeysCreateAddons.MOD_ID, "models", "block", name + ".json");
		assumeTrue(file != null, "model " + name + " not reachable");
		return ModResourceFiles.readJson(file).getAsJsonObject();
	}

	private static int blockLight(JsonObject holder) {
		return holder.has("neoforge_data") ? holder.getAsJsonObject("neoforge_data").get("block_light").getAsInt() : -1;
	}

	/** Every face of the model, as "element.face", that gives off light (a face's own data overrides its element's). */
	static Set<String> glowingFaces(JsonObject model) {
		Set<String> out = new LinkedHashSet<>();
		if (!model.has("elements"))
			return out;
		model.getAsJsonArray("elements").forEach(e -> {
			JsonObject el = e.getAsJsonObject();
			int elementLight = blockLight(el);
			for (var face : el.getAsJsonObject("faces").entrySet()) {
				int own = blockLight(face.getValue().getAsJsonObject());
				if ((own >= 0 ? own : elementLight) > 0)
					out.add(el.get("name").getAsString() + "." + face.getKey());
			}
		});
		return out;
	}

	private static int faceCount(JsonObject model) {
		int[] n = {0};
		model.getAsJsonArray("elements").forEach(e -> n[0] += e.getAsJsonObject().getAsJsonObject("faces").size());
		return n[0];
	}

	@Test
	void theUnlitModelsDeclareNoLight() {
		for (String name : List.of("magma_engine", "supercharged_magma_engine", "clockwork_dynamo", "incinerator",
			"lava_generator", "netherite_monster_cage_lens", "netherite_monster_cage_tips_dark"))
			assertEquals(Set.of(), glowingFaces(model(name)), name);
	}

	@Test
	void partlyGlowingAndLavaFacesGlowByTheirMapsNotADeclaration() {
		// the magma engines' fireboxes and exhaust mouths, the incinerator's hob and embers, the Lava Generator's lava
		for (String name : List.of("magma_engine_lit", "supercharged_magma_engine_lit", "incinerator_lit"))
			assertEquals(Set.of(), glowingFaces(model(name)), name);
		for (String name : List.of("lava_generator_full", "lava_generator_lit")) {
			Set<String> glowing = glowingFaces(model(name));
			assertFalse(glowing.contains("lava.north"), name + " " + glowing);
			// the glass in front of the lava glows with it, only while there's lava
			assertTrue(glowing.contains("window_glass_f.north"), name + " " + glowing);
		}
		assertFalse(glowingFaces(model("lava_generator")).contains("window_glass_f.north"));
	}

	@Test
	void everyStoneGeneratorDeclaresItsLavaPoolAndNothingElse() {
		Set<String> pool = Set.of("lava_pool.up", "lava_pool.north", "lava_pool.south", "lava_pool.west", "lava_pool.east");
		for (String tier : List.of("andesite", "brass"))
			for (String product : List.of("cobble", "basalt", "blackstone")) {
				assertEquals(pool, glowingFaces(model(tier + "_" + product + "_generator")), tier + " " + product);
				assertEquals(pool, glowingFaces(model("wireless_" + tier + "_" + product + "_generator_powered")), tier + " " + product);
			}
		assertEquals(pool, glowingFaces(model("tuff_generator")));
		assertEquals(pool, glowingFaces(model("wireless_tuff_generator")));
	}

	@Test
	void thePartsARendererDrawsFullBrightGlowOnEveryFace() {
		for (String name : List.of("cobble_generator_lamp_running", "cobble_generator_lamp_full", "cobble_generator_lamp_off",
			"geothermal_turbine_glow", "geothermal_turbine_lamp_output", "geothermal_turbine_lamp_stall",
			"geothermal_turbine_gauge_lava", "geothermal_turbine_gauge_water", "fish_tank_glow",
			"netherite_monster_cage_lens_lit", "netherite_monster_cage_tips_lit", "netherite_monster_cage_shield_north",
			"netherite_monster_cage_shield_up", "spring_engine_runes_1", "spring_engine_runes_4", "winding_key_runes")) {
			JsonObject model = model(name);
			assertEquals(faceCount(model), glowingFaces(model).size(), name);
		}
	}
}
