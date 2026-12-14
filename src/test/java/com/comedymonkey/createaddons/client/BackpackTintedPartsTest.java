package com.comedymonkey.createaddons.client;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.testutil.ModResourceFiles;
import com.google.gson.JsonObject;

/**
 * The Backpack's part models that BackpackModel draws with a colour (fabric dye, zip, tier metal, LED lens). Vanilla's
 * block renderer only applies a colour to faces with a {@code tintindex}, so a part missing it stays its exported grey:
 * the dyed LED lens stayed white this way. Written by design/models/backpack-parts.js.
 */
class BackpackTintedPartsTest {
	private static final String[] TINTED = { "body", "lid", "lid_zip", "lid_pulls", "lid_guards", "rivets", "brass_trim",
		"netherite_trim", "bedroll_buckles", "led", "led_lens" };

	private static JsonObject model(String name) {
		Path file = ModResourceFiles.find("assets", ComedyMonkeysCreateAddons.MOD_ID, "models", "block", "backpack", name + ".json");
		assumeTrue(file != null, "model " + name + " not reachable");
		return ModResourceFiles.readJson(file).getAsJsonObject();
	}

	private static List<String> untintedFaces(JsonObject model) {
		List<String> out = new ArrayList<>();
		if (!model.has("elements"))
			return out;
		var elements = model.getAsJsonArray("elements");
		for (int i = 0; i < elements.size(); i++) {
			JsonObject faces = elements.get(i).getAsJsonObject().getAsJsonObject("faces");
			if (faces == null)
				continue;
			for (String side : faces.keySet())
				if (!faces.getAsJsonObject(side).has("tintindex"))
					out.add(i + "." + side);
		}
		return out;
	}

	@Test
	void everyColouredPartTakesItsColourOnEveryFace() {
		List<String> problems = new ArrayList<>();
		for (String form : new String[] { "placed", "worn" })
			for (String part : TINTED) {
				JsonObject m = model(form + "/" + part);
				assertTrue(m.has("elements") && m.getAsJsonArray("elements").size() > 0, form + "/" + part + " has no elements");
				List<String> bad = untintedFaces(m);
				if (!bad.isEmpty())
					problems.add(form + "/" + part + " " + bad);
			}
		List<String> harness = untintedFaces(model("worn_harness/body"));
		if (!harness.isEmpty())
			problems.add("worn_harness/body " + harness);
		assertTrue(problems.isEmpty(), "faces that would ignore their colour: " + problems);
	}
}
