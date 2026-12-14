package com.comedymonkey.createaddons.content.backpack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Every backpack's contents, by id, saved with the world (on the Overworld, so it's there whatever dimension a backpack
 * is in). See {@link BackpackData}.
 */
public final class BackpackStorage extends SavedData {
	private static final String NAME = "comedymonkeysaddons_backpacks";

	private final Map<UUID, BackpackData> packs = new HashMap<>();

	public static BackpackStorage get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(
			new SavedData.Factory<>(BackpackStorage::new, BackpackStorage::load, null), NAME);
	}

	/** The backpack with this id, made empty at this tier if it's new; raised to the tier if it was lower. */
	public BackpackData get(UUID id, BackpackTier tier) {
		BackpackData data = packs.computeIfAbsent(id, key -> {
			BackpackData made = new BackpackData(key, tier);
			made.onChange(this::setDirty);
			setDirty();
			return made;
		});
		data.raiseTier(tier);
		return data;
	}

	/** The backpack with this id if it has any contents yet, else null. */
	@org.jetbrains.annotations.Nullable
	public BackpackData find(UUID id) {
		return packs.get(id);
	}

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
		CompoundTag all = new CompoundTag();
		packs.forEach((id, data) -> all.put(id.toString(), data.save(registries)));
		tag.put("Packs", all);
		return tag;
	}

	private static BackpackStorage load(CompoundTag tag, HolderLookup.Provider registries) {
		BackpackStorage storage = new BackpackStorage();
		CompoundTag all = tag.getCompound("Packs");
		for (String key : all.getAllKeys()) {
			UUID id;
			try {
				id = UUID.fromString(key);
			} catch (IllegalArgumentException e) {
				continue;
			}
			if (all.get(key) instanceof CompoundTag entry && entry.getId() == Tag.TAG_COMPOUND) {
				BackpackData data = BackpackData.load(id, entry, registries);
				data.onChange(storage::setDirty);
				storage.packs.put(id, data);
			}
		}
		return storage;
	}
}
