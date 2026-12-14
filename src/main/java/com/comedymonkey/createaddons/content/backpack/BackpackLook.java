package com.comedymonkey.createaddons.content.backpack;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.DyeColor;

/**
 * What a backpack shows, carried on its item and its placed block: the upgrades fitted and those switched on, one bit
 * each by {@link UpgradeKind} ordinal (the worn model draws the Bedroll and LED Light; the tooltip lists them), and
 * whether a Create Wrench is in its Tool Holder (it hangs from the pack, D71), and the LED Light's dye ({@link DyeColor}
 * id; -1 undyed, its cool white, D85).
 */
public record BackpackLook(int fitted, int active, boolean wrench, int led) {
	public static final BackpackLook NONE = new BackpackLook(0, 0, false, -1);

	public static final Codec<BackpackLook> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.optionalFieldOf("fitted", 0).forGetter(BackpackLook::fitted),
		Codec.INT.optionalFieldOf("active", 0).forGetter(BackpackLook::active),
		Codec.BOOL.optionalFieldOf("wrench", false).forGetter(BackpackLook::wrench),
		Codec.INT.optionalFieldOf("led", -1).forGetter(BackpackLook::led)
	).apply(i, BackpackLook::new));

	public static final StreamCodec<ByteBuf, BackpackLook> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, BackpackLook::fitted,
		ByteBufCodecs.VAR_INT, BackpackLook::active,
		ByteBufCodecs.BOOL, BackpackLook::wrench,
		ByteBufCodecs.VAR_INT, BackpackLook::led,
		BackpackLook::new);

	public boolean has(UpgradeKind kind) {
		return (fitted & 1 << kind.ordinal()) != 0;
	}

	/** The LED Light's dye, or null for its undyed cool white. */
	@org.jetbrains.annotations.Nullable
	public DyeColor ledDye() {
		return led < 0 ? null : DyeColor.byId(led);
	}

	public boolean on(UpgradeKind kind) {
		return (active & 1 << kind.ordinal()) != 0;
	}

	public static BackpackLook of(BackpackData data) {
		DyeColor dye = data.fitted(UpgradeKind.LED_LIGHT).get(com.comedymonkey.createaddons.registry.ModDataComponents.BACKPACK_DYE.get());
		return new BackpackLook(data.fittedMask(), data.activeMask(), data.holdsWrench(), dye == null ? -1 : dye.getId());
	}
}
