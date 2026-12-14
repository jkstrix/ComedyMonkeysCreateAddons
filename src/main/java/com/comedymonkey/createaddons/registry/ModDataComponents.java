package com.comedymonkey.createaddons.registry;

import java.util.function.Supplier;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.content.tradebot.TradeBotData;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.DyeColor;
import com.comedymonkey.createaddons.content.line.SpanStart;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Data the mod keeps on its own items. */
public final class ModDataComponents {
	public static final DeferredRegister.DataComponents DATA_COMPONENTS =
		DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ComedyMonkeysCreateAddons.MOD_ID);

	/** On a packed-up Trade Bot: his charge, earnings, load, reputation and links. */
	public static final Supplier<DataComponentType<TradeBotData>> TRADE_BOT_DATA = DATA_COMPONENTS.registerComponentType("trade_bot",
		builder -> builder.persistent(TradeBotData.CODEC).networkSynchronized(TradeBotData.STREAM_CODEC));

	/** On a Fluid Line or Power Line: its dye (none: its own material). */
	public static final Supplier<DataComponentType<DyeColor>> LINE_DYE = DATA_COMPONENTS.registerComponentType("line_dye",
		builder -> builder.persistent(DyeColor.CODEC).networkSynchronized(DyeColor.STREAM_CODEC));

	/** On a Helper Bot: his dye (none: plain andesite). */
	public static final Supplier<DataComponentType<DyeColor>> HELPER_BOT_DYE = DATA_COMPONENTS.registerComponentType("helper_bot_dye",
		builder -> builder.persistent(DyeColor.CODEC).networkSynchronized(DyeColor.STREAM_CODEC));

	/** On Power Lines in hand while a span is being hung: the insulator it starts from. */
	public static final Supplier<DataComponentType<SpanStart>> SPAN_START = DATA_COMPONENTS.registerComponentType("span_start",
		builder -> builder.persistent(SpanStart.CODEC).networkSynchronized(SpanStart.STREAM_CODEC));

	/** On a Spring Engine: the SU-ticks of wind it holds (D38). */
	public static final Supplier<DataComponentType<Long>> SPRING_WIND = DATA_COMPONENTS.registerComponentType("spring_wind",
		builder -> builder.persistent(com.mojang.serialization.Codec.LONG).networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_LONG));

	/** On a Clockwork Jetpack: the wind in its Mainspring, in ticks of thrust (jetpack spec D12). */
	public static final Supplier<DataComponentType<Integer>> JETPACK_WIND = DATA_COMPONENTS.registerComponentType("jetpack_wind",
		builder -> builder.persistent(com.mojang.serialization.Codec.intRange(0, Integer.MAX_VALUE)).networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));

	/**
	 * On a Baby Villager or Villager item: its villager type (the biome look), by id. One that isn't registered (a removed
	 * mod's) reads as Plains (villager breeder spec D18).
	 */
	public static final Supplier<DataComponentType<net.minecraft.resources.ResourceLocation>> VILLAGER_TYPE = DATA_COMPONENTS.registerComponentType("villager_type",
		builder -> builder.persistent(net.minecraft.resources.ResourceLocation.CODEC).networkSynchronized(net.minecraft.resources.ResourceLocation.STREAM_CODEC));

	/**
	 * On a Villager item that has been a Villager Breeder's parent: ticks left of its breeding wait, as a villager keeps
	 * it in its age (vanilla's 6,000 after a birth), so taking a pair out and back in never skips it (spec D22, D30).
	 */
	public static final Supplier<DataComponentType<Integer>> BREEDING_WAIT = DATA_COMPONENTS.registerComponentType("breeding_wait",
		builder -> builder.persistent(com.mojang.serialization.Codec.intRange(0, Integer.MAX_VALUE)).networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));

	/**
	 * On a Backpack: its id, by which the server keeps its contents (backpack spec, Technical Notes). Synced, so the
	 * creative inventory's copies keep it.
	 */
	public static final Supplier<DataComponentType<java.util.UUID>> BACKPACK_ID = DATA_COMPONENTS.registerComponentType("backpack_id",
		builder -> builder.persistent(net.minecraft.core.UUIDUtil.CODEC).networkSynchronized(net.minecraft.core.UUIDUtil.STREAM_CODEC));

	/** On a Backpack: its dye (none: the undyed grey), one of the 16 hand-tuned colours (D48, D86). */
	public static final Supplier<DataComponentType<DyeColor>> BACKPACK_DYE = DATA_COMPONENTS.registerComponentType("backpack_dye",
		builder -> builder.persistent(DyeColor.CODEC).networkSynchronized(DyeColor.STREAM_CODEC));

	/** On a Backpack: the upgrades it shows (worn model, tooltip). */
	public static final Supplier<DataComponentType<com.comedymonkey.createaddons.content.backpack.BackpackLook>> BACKPACK_LOOK =
		DATA_COMPONENTS.registerComponentType("backpack_look", builder -> builder
			.persistent(com.comedymonkey.createaddons.content.backpack.BackpackLook.CODEC)
			.networkSynchronized(com.comedymonkey.createaddons.content.backpack.BackpackLook.STREAM_CODEC));

	/**
	 * The most FE a Battery item can say it holds, whatever the config: the highest either the Battery's or an Industrial
	 * Battery block's capacity can be set to (a block of a tower carries its share, up to that).
	 */
	public static final int BATTERY_CHARGE_MAX = 25_000_000;

	/** A Battery's charge, read back between none and {@link #BATTERY_CHARGE_MAX} (out of range, it's brought in, not refused). */
	public static final com.mojang.serialization.Codec<Integer> BATTERY_CHARGE_CODEC =
		com.mojang.serialization.Codec.INT.xmap(ModDataComponents::chargeInRange, v -> v);
	public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, Integer> BATTERY_CHARGE_STREAM_CODEC =
		net.minecraft.network.codec.ByteBufCodecs.VAR_INT.map(ModDataComponents::chargeInRange, v -> v);

	/** On a Battery: the FE it holds. */
	public static final Supplier<DataComponentType<Integer>> BATTERY_CHARGE = DATA_COMPONENTS.registerComponentType("battery_charge",
		builder -> builder.persistent(BATTERY_CHARGE_CODEC).networkSynchronized(BATTERY_CHARGE_STREAM_CODEC));

	private static int chargeInRange(int fe) {
		return Math.max(0, Math.min(BATTERY_CHARGE_MAX, fe));
	}

	private ModDataComponents() {}
}
