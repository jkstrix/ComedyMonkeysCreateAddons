package com.comedymonkey.createaddons.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.content.light.LightKind;
import com.comedymonkey.createaddons.testutil.ModResourceFiles;
import com.google.gson.JsonObject;

/**
 * The LabPBR specular maps ({@code NAME_s.png} beside a block texture). Two kinds: glow-only maps made by
 * design/emissive (RGB (0,10,0), alpha the glow), and full material maps exported from ModelMaker with a normal map
 * ({@code NAME_n.png}) beside them, whose RGB carries smoothness, F0 or metal and porosity and which may glow nowhere
 * (the user, 2026-12-12: "keep the pbr"). Either way the alpha is LabPBR emission. A face whose texture glows declares no
 * light of its own (bar the lights' lenses, which need it to draw full-bright), and nothing shown while a block is
 * switched off glows. The lights' lenses glow by their brightness step.
 */
class EmissiveMapsTest {
	private static final String NS = ComedyMonkeysCreateAddons.MOD_ID;

	private static Path dir(String... path) {
		Path found = ModResourceFiles.find(path);
		assumeTrue(found != null && Files.isDirectory(found), "not reachable: " + String.join("/", path));
		return found;
	}

	private static BufferedImage image(Path file) {
		try (InputStream in = Files.newInputStream(file)) {
			return ImageIO.read(in);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static List<Path> files(Path root, String suffix) {
		try (Stream<Path> walk = Files.walk(root)) {
			return walk.filter(p -> p.toString().endsWith(suffix)).toList();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/**
	 * A full material map: one with a normal map beside it (ModelMaker and design/pbr write both). The Spring Catapult
	 * lost its normal maps on 2026-12-12 and got them back on 2026-12-13, remade by design/pbr and approved piece by piece.
	 */
	private static boolean isMaterialMap(Path map) {
		String name = map.getFileName().toString(), texture = name.substring(0, name.length() - "_s.png".length());
		return Files.exists(map.resolveSibling(texture + "_n.png"));
	}

	/**
	 * A LabPBR normal map ({@code NAME_n.png}): one frame of its texture, with a specular map beside it, and its alpha
	 * (height) never 0, which LabPBR reads as "no height" and some shaders as a hole.
	 */
	@Test
	void everyNormalMapIsAValidMapOfItsTexture() {
		Path textures = dir("assets", NS, "textures", "block");
		for (Path map : files(textures, "_n.png")) {
			String name = map.getFileName().toString(), base = name.substring(0, name.length() - "_n.png".length());
			Path texture = map.resolveSibling(base + ".png");
			assertTrue(Files.exists(texture), map + " has no texture");
			assertTrue(Files.exists(map.resolveSibling(base + "_s.png")), map + " has no specular map");
			BufferedImage t = image(texture), m = image(map);
			int frame = t.getWidth();
			assertEquals(frame, m.getWidth(), name);
			assertEquals(Files.exists(texture.resolveSibling(base + ".png.mcmeta")) ? frame : t.getHeight(), m.getHeight(), name);
			assertTrue(m.getColorModel().hasAlpha(), name + " has no alpha");
			for (int y = 0; y < m.getHeight(); y++)
				for (int x = 0; x < m.getWidth(); x++)
					assertTrue(m.getRGB(x, y) >>> 24 >= 1, name + " height 0 at " + x + "," + y);
		}
	}

	/** Whether a map gives off light anywhere (alpha below 255). */
	private static boolean glows(Path map) {
		BufferedImage m = image(map);
		for (int y = 0; y < m.getHeight(); y++)
			for (int x = 0; x < m.getWidth(); x++)
				if (m.getRGB(x, y) >>> 24 < 255)
					return true;
		return false;
	}

	/** Every texture whose map glows, as a model names it ("comedymonkeysaddons:block/light/glow_white"). */
	private static Set<String> mapped() {
		Path textures = dir("assets", NS, "textures", "block");
		Set<String> out = new HashSet<>();
		for (Path map : files(textures, "_s.png")) {
			if (!glows(map))
				continue;
			String rel = textures.relativize(map).toString().replace('\\', '/');
			out.add(NS + ":block/" + rel.substring(0, rel.length() - "_s.png".length()));
		}
		return out;
	}

	@Test
	void everyMapIsAValidMapOfItsTexture() {
		Path textures = dir("assets", NS, "textures", "block");
		List<Path> maps = files(textures, "_s.png");
		assertFalse(maps.isEmpty());
		for (Path map : maps) {
			String name = map.getFileName().toString();
			Path texture = map.resolveSibling(name.substring(0, name.length() - "_s.png".length()) + ".png");
			assertTrue(Files.exists(texture), map + " has no texture");
			BufferedImage t = image(texture), m = image(map);
			// an animated texture's map is one frame
			int frame = t.getWidth();
			assertEquals(frame, m.getWidth(), name);
			assertEquals(Files.exists(texture.resolveSibling(texture.getFileName() + ".mcmeta")) ? frame : t.getHeight(), m.getHeight(), name);
			assertTrue(m.getColorModel().hasAlpha(), name + " has no alpha");
			boolean material = isMaterialMap(map);
			int glowing = 0;
			for (int y = 0; y < m.getHeight(); y++)
				for (int x = 0; x < m.getWidth(); x++) {
					int argb = m.getRGB(x, y), a = argb >>> 24;
					if (!material)
						assertEquals(0x000A00, argb & 0xFFFFFF, name + " RGB at " + x + "," + y);
					assertTrue(a == 255 || (a >= 120 && a <= 254), name + " alpha " + a + " at " + x + "," + y);
					if (a < 255)
						glowing++;
				}
			// a glow-only map that glows nowhere is a mistake; a material map needn't glow
			assertTrue(material || glowing > 0, name + " glows nowhere");
		}
	}

	@Test
	void aFaceWithAMapDeclaresNoLightOfItsOwnBarTheLenses() {
		Set<String> mapped = mapped();
		Path models = dir("assets", NS, "models", "block");
		for (Path file : files(models, ".json")) {
			String rel = models.relativize(file).toString().replace('\\', '/');
			// a lens is drawn by a renderer (or baked into a run) full-bright by its declared light
			boolean lens = rel.matches("(light|light_strip|edge_light)/.*_glow(_\\d+)?\\.json");
			JsonObject model = ModResourceFiles.readJson(file).getAsJsonObject();
			if (!model.has("elements") || !model.has("textures"))
				continue;
			JsonObject textures = model.getAsJsonObject("textures");
			model.getAsJsonArray("elements").forEach(e -> {
				JsonObject el = e.getAsJsonObject();
				for (var face : el.getAsJsonObject("faces").entrySet()) {
					JsonObject f = face.getValue().getAsJsonObject();
					String texture = resolve(textures, f.get("texture").getAsString());
					JsonObject data = f.has("neoforge_data") ? f.getAsJsonObject("neoforge_data") : el.has("neoforge_data") ? el.getAsJsonObject("neoforge_data") : null;
					boolean declared = data != null && data.has("block_light") && data.get("block_light").getAsInt() > 0;
					if (mapped.contains(texture) && declared && !lens)
						throw new AssertionError(rel + " " + el.get("name") + "." + face.getKey() + " has a map and declares light");
				}
			});
		}
	}

	private static String resolve(JsonObject textures, String ref) {
		String t = ref;
		for (int i = 0; i < 8 && t.startsWith("#"); i++)
			t = textures.has(t.substring(1)) ? textures.get(t.substring(1)).getAsString() : t;
		return t.contains(":") ? t : "minecraft:" + t;
	}

	/** The textures a model shows. */
	private static Set<String> texturesOf(String model) {
		Path file = ModResourceFiles.find("assets", NS, "models", "block", model + ".json");
		assumeTrue(file != null, model);
		JsonObject textures = ModResourceFiles.readJson(file).getAsJsonObject().getAsJsonObject("textures");
		Set<String> out = new HashSet<>();
		for (var t : textures.entrySet())
			if (!t.getKey().equals("particle"))
				out.add(resolve(textures, t.getValue().getAsString()));
		return out;
	}

	@Test
	void nothingShownWhileSwitchedOffHasAMap() {
		Set<String> mapped = mapped();
		List<String> off = new ArrayList<>(List.of("magma_engine", "supercharged_magma_engine", "incinerator", "lava_generator",
			"clockwork_dynamo", "electric_motor", "wellspring_0", "light/high_bay_lamp", "light/high_bay_lamp_paint"));
		for (LightKind kind : LightKind.values())
			off.add("light/" + kind.id() + "_glass");
		for (String model : off)
			for (String texture : texturesOf(model))
				assertFalse(mapped.contains(texture), model + " shows " + texture + ", which glows");
	}

	@Test
	void aLensGlowsByItsBrightnessStep() {
		Set<String> mapped = mapped();
		int[] light = {15, 12, 8, 4};
		for (LightKind kind : LightKind.values())
			for (int step = 0; step < LightKind.STEPS.length; step++) {
				String model = "light/" + kind.id() + "_glow" + LightRenderer.glowSuffix(step);
				String texture = NS + ":block/light/glow_white" + LightRenderer.glowSuffix(step);
				assertEquals(Set.of(texture), texturesOf(model), model);
				assertTrue(mapped.contains(texture), texture);
				Path file = ModResourceFiles.find("assets", NS, "models", "block", model + ".json");
				int want = light[step];
				ModResourceFiles.readJson(file).getAsJsonObject().getAsJsonArray("elements").forEach(e ->
					assertEquals(want, e.getAsJsonObject().getAsJsonObject("neoforge_data").get("block_light").getAsInt(), model));
			}
	}

	@Test
	void theStepSuffixesFollowLightKindSteps() {
		assertEquals("", LightRenderer.glowSuffix(0));
		assertEquals("_80", LightRenderer.glowSuffix(1));
		assertEquals("_50", LightRenderer.glowSuffix(2));
		assertEquals("_25", LightRenderer.glowSuffix(3));
	}
}
