package com.comedymonkey.createaddons.content.backpack;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.item.DyeColor;

/**
 * The Backpack's hand-tuned fabric and zip colours (spec D48, D86; design/visual-language.md "Backpack dye colours"):
 * one pair per vanilla dye, muted to the house palette, plus the undyed technical fabric.
 */
public final class BackpackColours {
	/** Undyed fabric field and zip. */
	public static final int FABRIC = 0x7C7F79, ZIP = 0x3C424A;

	private static final int[] DYED_FABRIC = new int[16], DYED_ZIP = new int[16];

	static {
		pair(DyeColor.WHITE, 0x958F80, 0x4F4B43);
		pair(DyeColor.ORANGE, 0x94583A, 0x4A2B1D);
		pair(DyeColor.MAGENTA, 0x7A5070, 0x42293C);
		pair(DyeColor.LIGHT_BLUE, 0x64788A, 0x34404B);
		pair(DyeColor.YELLOW, 0x8F8862, 0x4B4733);
		pair(DyeColor.LIME, 0x6F7D48, 0x3A4226);
		pair(DyeColor.PINK, 0x8A6670, 0x4A353B);
		pair(DyeColor.GRAY, 0x5B5D5A, 0x2F302E);
		pair(DyeColor.LIGHT_GRAY, 0x6A6E72, 0x383B3F);
		pair(DyeColor.CYAN, 0x4F6E6C, 0x2A3B3A);
		pair(DyeColor.PURPLE, 0x61506F, 0x33293B);
		pair(DyeColor.BLUE, 0x4A5A7A, 0x262F42);
		pair(DyeColor.BROWN, 0x574A40, 0x2E2722);
		pair(DyeColor.GREEN, 0x55654A, 0x2C3527);
		pair(DyeColor.RED, 0x7A4A42, 0x42261F);
		pair(DyeColor.BLACK, 0x38393A, 0x1F2021);
	}

	private BackpackColours() {}

	private static void pair(DyeColor dye, int fabric, int zip) {
		DYED_FABRIC[dye.getId()] = fabric;
		DYED_ZIP[dye.getId()] = zip;
	}

	/** The fabric's field colour (RGB) for this dye, or the undyed grey. */
	public static int fabric(@Nullable DyeColor dye) {
		return dye == null ? FABRIC : DYED_FABRIC[dye.getId()];
	}

	public static int zip(@Nullable DyeColor dye) {
		return dye == null ? ZIP : DYED_ZIP[dye.getId()];
	}

	/**
	 * The colour to multiply the GUI kit's grey band by so it shows this fabric: the field colour lifted by the band's
	 * own darkness, as the approved screen preview did (undyed: #A9ACA5).
	 */
	public static int band(@Nullable DyeColor dye) {
		int fabric = fabric(dye);
		return scale(fabric >> 16 & 0xFF) << 16 | scale(fabric >> 8 & 0xFF) << 8 | scale(fabric & 0xFF);
	}

	private static int scale(int channel) {
		return Math.min(255, Math.round(channel * 1.365f));
	}

	/** Whether a title on this band wants the light text colour (dark dyes). */
	public static boolean darkBand(@Nullable DyeColor dye) {
		int band = band(dye);
		float luminance = (0.299f * (band >> 16 & 0xFF) + 0.587f * (band >> 8 & 0xFF) + 0.114f * (band & 0xFF)) * 200 / 255;
		return luminance < 100;
	}
}
