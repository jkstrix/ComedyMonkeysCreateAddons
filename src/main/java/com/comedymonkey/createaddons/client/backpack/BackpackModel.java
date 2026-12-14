package com.comedymonkey.createaddons.client.backpack;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.client.parts.PartSink;
import com.comedymonkey.createaddons.content.backpack.BackpackColours;
import com.comedymonkey.createaddons.content.backpack.BackpackLook;
import com.comedymonkey.createaddons.content.backpack.BackpackTier;
import com.comedymonkey.createaddons.content.backpack.UpgradeKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.neoforged.neoforge.client.event.ModelEvent;

/**
 * The Backpack's part models (design/models/backpack-parts.js splits the approved ModelMaker models into them): the
 * worn pack in the player model's pixels (feet at y 0, the pack behind at +z), and the placed pack standing on its base
 * with its face at +z. Each part is one colour channel: fabric and zips take the dye (D86), the hardware takes the
 * tier's metal (D68); the fittings ladder decides which hardware a tier shows (brief, "The fittings ladder").
 */
public final class BackpackModel {
	/** The neutral greys the tinted texels were exported at (backpack-parts.js BASE). */
	private static final int FABRIC_BASE = 0xC8, ZIP_BASE = 0xC0, METAL_BASE = 0xA0;
	/** The LED lens as exported: cool white. */
	private static final int[] LENS_BASE = { 223, 233, 236 };
	/** The placed pack's face swings open about its bottom zip (brief, Builder Notes 1). */
	private static final float LID_PIVOT_Y = 1.5f, LID_PIVOT_Z = 2.25f, LID_OPEN_DEGREES = 35;
	/** With a Bedroll fitted, the placed pack sits on it, 3 px up (brief, Primary Forms). */
	private static final float BEDROLL_LIFT = 3;

	/** One form's parts. */
	public static final class Form {
		final ModelResourceLocation body, bodyPlain, lid, lidLining, lidZip, lidPulls, lidGuards, lidPatches, rivets, brassTrim,
			netheriteTrim, handleFeet, bedroll, bedrollBuckles, led, ledLens;

		Form(String name) {
			body = part(name, "body");
			bodyPlain = part(name, "body_plain");
			lid = part(name, "lid");
			lidLining = part(name, "lid_lining");
			lidZip = part(name, "lid_zip");
			lidPulls = part(name, "lid_pulls");
			lidGuards = part(name, "lid_guards");
			lidPatches = part(name, "lid_patches");
			rivets = part(name, "rivets");
			brassTrim = part(name, "brass_trim");
			netheriteTrim = part(name, "netherite_trim");
			handleFeet = part(name, "handle_feet");
			bedroll = part(name, "bedroll");
			bedrollBuckles = part(name, "bedroll_buckles");
			led = part(name, "led");
			ledLens = part(name, "led_lens");
		}

		void register(ModelEvent.RegisterAdditional event) {
			for (ModelResourceLocation m : new ModelResourceLocation[] { body, bodyPlain, lid, lidLining, lidZip, lidPulls, lidGuards,
				lidPatches, rivets, brassTrim, netheriteTrim, handleFeet, bedroll, bedrollBuckles, led, ledLens })
				event.register(m);
		}
	}

	public static final Form WORN = new Form("worn"), PLACED = new Form("placed");
	public static final ModelResourceLocation HARNESS = part("worn_harness", "body");

	private BackpackModel() {}

	private static ModelResourceLocation part(String form, String name) {
		return ModelResourceLocation.standalone(ComedyMonkeysCreateAddons.asResource("block/backpack/" + form + "/" + name));
	}

	public static void registerModels(ModelEvent.RegisterAdditional event) {
		WORN.register(event);
		PLACED.register(event);
		event.register(HARNESS);
	}

	// ---------------------------------------------------------------- colours

	public static int fabricTint(@Nullable DyeColor dye) {
		return tint(BackpackColours.fabric(dye), FABRIC_BASE);
	}

	public static int zipTint(@Nullable DyeColor dye) {
		return tint(BackpackColours.zip(dye), ZIP_BASE);
	}

	public static int metalTint(BackpackTier tier) {
		return tint(tier.metal(), METAL_BASE);
	}

	/** The LED lens, exported cool white: undyed as it is, dyed the Electric Lights' lens colour; dimmed when off. */
	public static int lensTint(@Nullable DyeColor dye, boolean lit) {
		int tint = 0xFFFFFF;
		if (dye != null) {
			int target = com.comedymonkey.createaddons.content.light.LightColours.lens(dye);
			tint = 0;
			for (int shift = 16, i = 0; shift >= 0; shift -= 8, i++)
				tint |= Math.min(255, Math.round((target >> shift & 0xFF) * 255f / LENS_BASE[i])) << shift;
		}
		if (lit)
			return tint;
		int r = (tint >> 16 & 0xFF) * 45 / 100, g = (tint >> 8 & 0xFF) * 45 / 100, b = (tint & 0xFF) * 45 / 100;
		return r << 16 | g << 8 | b;
	}

	/** The colour that, multiplied over a texel exported at {@code base} grey, gives back {@code target}. */
	private static int tint(int target, int base) {
		int r = Math.min(255, Math.round((target >> 16 & 0xFF) * 255f / base));
		int g = Math.min(255, Math.round((target >> 8 & 0xFF) * 255f / base));
		int b = Math.min(255, Math.round((target & 0xFF) * 255f / base));
		return r << 16 | g << 8 | b;
	}

	// ---------------------------------------------------------------- drawing

	/**
	 * A pack in its own space (as the form's model is), with these upgrades showing. {@code open}: how far the face is
	 * swung open, 0..1 (placed only). {@code upgrades}: false for the bare pack (the item: tier and dye only).
	 */
	public static void draw(Form form, PoseStack ms, PartSink sink, int light, RenderType type, BackpackTier tier,
							@Nullable DyeColor dye, BackpackLook look, float open, boolean upgrades) {
		int fabric = fabricTint(dye), zip = zipTint(dye), metal = metalTint(tier);
		boolean bedroll = upgrades && look.has(UpgradeKind.BEDROLL);
		ms.pushPose();
		if (form == PLACED && bedroll)
			ms.translate(0, BEDROLL_LIFT / 16, 0);

		sink.part(form.body, ms, light, type, fabric);
		sink.part(form.bodyPlain, ms, light, type);
		if (tier.ordinal() <= BackpackTier.COPPER.ordinal())
			sink.part(form.handleFeet, ms, light, type);
		if (tier.ordinal() >= BackpackTier.COPPER.ordinal())
			sink.part(form.rivets, ms, light, type, metal);
		if (tier.ordinal() >= BackpackTier.BRASS.ordinal())
			sink.part(form.brassTrim, ms, light, type, metal);
		if (tier == BackpackTier.NETHERITE)
			sink.part(form.netheriteTrim, ms, light, type, metal);
		if (bedroll) {
			sink.part(form.bedroll, ms, light, type);
			sink.part(form.bedrollBuckles, ms, light, type, metal);
		}
		if (upgrades && look.has(UpgradeKind.LED_LIGHT)) {
			// the lens shines (full bright, its colour) while the LED is switched on, and sits dark when it's off (D85)
			boolean lit = look.on(UpgradeKind.LED_LIGHT);
			sink.part(form.led, ms, light, type, metal);
			sink.part(form.ledLens, ms, lit ? net.minecraft.client.renderer.LightTexture.FULL_BRIGHT : light, type, lensTint(look.ledDye(), lit));
		}

		ms.pushPose();
		if (open > 0) {
			ms.translate(0, LID_PIVOT_Y / 16, LID_PIVOT_Z / 16);
			ms.mulPose(Axis.XP.rotationDegrees(open * LID_OPEN_DEGREES));
			ms.translate(0, -LID_PIVOT_Y / 16, -LID_PIVOT_Z / 16);
		}
		sink.part(form.lid, ms, light, type, fabric);
		sink.part(form.lidLining, ms, light, type);
		sink.part(form.lidZip, ms, light, type, zip);
		sink.part(form.lidPulls, ms, light, type, metal);
		if (tier == BackpackTier.PLAIN)
			sink.part(form.lidPatches, ms, light, type);
		else
			sink.part(form.lidGuards, ms, light, type, metal);
		ms.popPose();

		ms.popPose();
	}
}
