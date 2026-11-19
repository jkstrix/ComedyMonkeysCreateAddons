package com.comedymonkey.createaddons.client.dailies;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.client.PowerRates;
import com.comedymonkey.createaddons.network.SplitterInfoPayload;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.neoforge.network.connection.ConnectionType;

/**
 * What our screens and overlays are recorded as, for Dailies (see {@link CreateAddonsDailies}): each the least that draws
 * it again, and the whole of it. Nothing here refers to Dailies, so it loads and is tested without it. Version 1 of the
 * compat writes these; a later version must still read them. Text and trades are written with the game's own codecs,
 * which need the registries of the world they came from (the recorder's, or the playback world's, which match).
 */
public final class DailiesStates {
	/** A goggle box fades in over this many ticks: past it, how long it has been looked at changes nothing drawn. */
	public static final int FADE_TICKS = 24;
	private static final int MAX_LINES = 64, MAX_TRADES = 64, MAX_HIDDEN = 4096;
	private static final String[] MODES = {"", "engine_off", "wings", "hover"};

	private DailiesStates() {}

	/** The Electric Motor's screen: speed, stress and direction as being set, and the power settings it reads out with. */
	public record Motor(int speed, int stress, boolean reversed, PowerRates rates) {}

	/** The Clockwork Dynamo's screen: the stress it opened at (kept among the steps) and as being set. */
	public record Dynamo(int opened, int stress, PowerRates rates) {}

	/** The Geothermal Turbine's screen: tenths of full output it opened at and as being set. */
	public record Turbine(int opened, int tenths, PowerRates rates) {}

	/** A Power Line Splitter's screen: what the server said of it, and the priority of each direction as being set. */
	public record Splitter(SplitterInfoPayload info, byte[] priorities) {
		@Override
		public boolean equals(Object o) {
			return o instanceof Splitter other && info.equals(other.info) && Arrays.equals(priorities, other.priorities);
		}

		@Override
		public int hashCode() {
			return 31 * info.hashCode() + Arrays.hashCode(priorities);
		}
	}

	/**
	 * Trade Bot's or the Trade Master's station screen: which station (its block entity in the world holds the rest, and
	 * the recording holds the world), what a full charge is, and where the Trade Master's list of gauges is scrolled.
	 */
	public record Station(long pos, int fullCharge, int scroll) {}

	/**
	 * The jetpack's wind gauge: the jetpack's item, the share of wind left, what's switched on ("engine_off", "wings",
	 * "hover" or null), and where it was drawn and how big.
	 */
	public record Gauge(String item, float fill, @Nullable String mode, int x, int y, float scale) {}

	/** The villager goggles' box: its lines, the trades under them, and the ticks it had been looked at (up to the fade). */
	public record Goggles(List<Component> lines, List<MerchantOffer> trades, int hoverTicks) {}

	/** The encased lines the goggles showed through their casing, by position. */
	public record HiddenLines(long[] positions) {
		@Override
		public boolean equals(Object o) {
			return o instanceof HiddenLines other && Arrays.equals(positions, other.positions);
		}

		@Override
		public int hashCode() {
			return Arrays.hashCode(positions);
		}
	}

	/** A line our client code put above the hotbar, and the ticks it had left. */
	public record Status(Component line, int ticksLeft) {}

	// ---- the machines' screens

	public static byte[] motor(Motor state) {
		return write(buf -> {
			buf.writeVarInt(state.speed());
			buf.writeVarInt(state.stress());
			buf.writeBoolean(state.reversed());
			rates(buf, state.rates());
		});
	}

	public static Motor readMotor(byte[] data) {
		return read(data, buf -> new Motor(buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), rates(buf)));
	}

	public static byte[] dynamo(Dynamo state) {
		return write(buf -> {
			buf.writeVarInt(state.opened());
			buf.writeVarInt(state.stress());
			rates(buf, state.rates());
		});
	}

	public static Dynamo readDynamo(byte[] data) {
		return read(data, buf -> new Dynamo(buf.readVarInt(), buf.readVarInt(), rates(buf)));
	}

	public static byte[] turbine(Turbine state) {
		return write(buf -> {
			buf.writeVarInt(state.opened());
			buf.writeVarInt(state.tenths());
			rates(buf, state.rates());
		});
	}

	public static Turbine readTurbine(byte[] data) {
		return read(data, buf -> new Turbine(buf.readVarInt(), buf.readVarInt(), rates(buf)));
	}

	private static void rates(FriendlyByteBuf buf, PowerRates rates) {
		buf.writeDouble(rates.fePerStress());
		buf.writeDouble(rates.dynamoEfficiency());
		buf.writeVarInt(rates.generatorFe());
		buf.writeVarInt(rates.turbineFe());
		buf.writeVarInt(rates.maxStress());
		buf.writeVarInt(rates.turbineLava());
		buf.writeVarInt(rates.turbineWater());
	}

	private static PowerRates rates(FriendlyByteBuf buf) {
		return new PowerRates(buf.readDouble(), buf.readDouble(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
	}

	public static byte[] splitter(Splitter state, RegistryAccess registries) {
		return write(registries, buf -> {
			SplitterInfoPayload.STREAM_CODEC.encode(buf, state.info());
			buf.writeByteArray(state.priorities());
		});
	}

	public static Splitter readSplitter(byte[] data, RegistryAccess registries) {
		return read(data, registries, buf -> new Splitter(SplitterInfoPayload.STREAM_CODEC.decode(buf), buf.readByteArray(6)));
	}

	public static byte[] station(Station state) {
		return write(buf -> {
			buf.writeLong(state.pos());
			buf.writeVarInt(state.fullCharge());
			buf.writeVarInt(Math.max(0, state.scroll()));
		});
	}

	public static Station readStation(byte[] data) {
		return read(data, buf -> new Station(buf.readLong(), buf.readVarInt(), buf.readVarInt()));
	}

	// ---- the overlays

	public static byte[] gauge(Gauge state) {
		return write(buf -> {
			buf.writeUtf(state.item());
			buf.writeFloat(state.fill());
			buf.writeByte(Math.max(0, Arrays.asList(MODES).indexOf(state.mode() == null ? "" : state.mode())));
			buf.writeInt(state.x());
			buf.writeInt(state.y());
			buf.writeFloat(state.scale());
		});
	}

	public static Gauge readGauge(byte[] data) {
		return read(data, buf -> {
			String item = buf.readUtf();
			float fill = buf.readFloat();
			int mode = buf.readByte();
			String named = mode > 0 && mode < MODES.length ? MODES[mode] : null;
			return new Gauge(item, fill, named, buf.readInt(), buf.readInt(), buf.readFloat());
		});
	}

	public static byte[] goggles(Goggles state, RegistryAccess registries) {
		return write(registries, buf -> {
			int lines = Math.min(MAX_LINES, state.lines().size());
			buf.writeVarInt(lines);
			for (int i = 0; i < lines; i++)
				ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, state.lines().get(i));
			int trades = Math.min(MAX_TRADES, state.trades().size());
			buf.writeVarInt(trades);
			for (int i = 0; i < trades; i++)
				MerchantOffer.STREAM_CODEC.encode(buf, state.trades().get(i));
			buf.writeVarInt(Math.max(0, Math.min(FADE_TICKS, state.hoverTicks())));
		});
	}

	public static Goggles readGoggles(byte[] data, RegistryAccess registries) {
		return read(data, registries, buf -> {
			int lines = Math.min(MAX_LINES, buf.readVarInt());
			List<Component> text = new ArrayList<>(lines);
			for (int i = 0; i < lines; i++)
				text.add(ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf));
			int trades = Math.min(MAX_TRADES, buf.readVarInt());
			List<MerchantOffer> offers = new ArrayList<>(trades);
			for (int i = 0; i < trades; i++)
				offers.add(MerchantOffer.STREAM_CODEC.decode(buf));
			return new Goggles(text, offers, buf.readVarInt());
		});
	}

	public static byte[] hiddenLines(HiddenLines state) {
		return write(buf -> {
			long[] positions = state.positions();
			int count = Math.min(MAX_HIDDEN, positions.length);
			buf.writeVarInt(count);
			for (int i = 0; i < count; i++)
				buf.writeLong(positions[i]);
		});
	}

	public static HiddenLines readHiddenLines(byte[] data) {
		return read(data, buf -> {
			long[] positions = new long[Math.min(MAX_HIDDEN, buf.readVarInt())];
			for (int i = 0; i < positions.length; i++)
				positions[i] = buf.readLong();
			return new HiddenLines(positions);
		});
	}

	public static byte[] status(Status state, RegistryAccess registries) {
		return write(registries, buf -> {
			ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, state.line());
			buf.writeVarInt(Math.max(0, state.ticksLeft()));
		});
	}

	public static Status readStatus(byte[] data, RegistryAccess registries) {
		return read(data, registries, buf -> new Status(ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf), buf.readVarInt()));
	}

	// ---- bytes

	private interface Writer<B> {
		void write(B buf);
	}

	private interface Reader<B, T> {
		T read(B buf);
	}

	private static byte[] write(Writer<FriendlyByteBuf> writer) {
		ByteBuf raw = Unpooled.buffer();
		try {
			writer.write(new FriendlyByteBuf(raw));
			return bytes(raw);
		} finally {
			raw.release();
		}
	}

	private static byte[] write(RegistryAccess registries, Writer<RegistryFriendlyByteBuf> writer) {
		ByteBuf raw = Unpooled.buffer();
		try {
			writer.write(new RegistryFriendlyByteBuf(raw, registries, ConnectionType.NEOFORGE));
			return bytes(raw);
		} finally {
			raw.release();
		}
	}

	private static byte[] bytes(ByteBuf raw) {
		byte[] bytes = new byte[raw.readableBytes()];
		raw.getBytes(raw.readerIndex(), bytes);
		return bytes;
	}

	private static <T> T read(byte[] data, Reader<FriendlyByteBuf, T> reader) {
		ByteBuf raw = Unpooled.wrappedBuffer(data);
		try {
			return reader.read(new FriendlyByteBuf(raw));
		} finally {
			raw.release();
		}
	}

	private static <T> T read(byte[] data, RegistryAccess registries, Reader<RegistryFriendlyByteBuf, T> reader) {
		ByteBuf raw = Unpooled.wrappedBuffer(data);
		try {
			return reader.read(new RegistryFriendlyByteBuf(raw, registries, ConnectionType.NEOFORGE));
		} finally {
			raw.release();
		}
	}
}
