package com.comedymonkey.createaddons.content.breeder;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import com.comedymonkey.createaddons.content.tradebot.clip.Clip;
import com.comedymonkey.createaddons.content.tradebot.clip.ClipLibrary;
import com.comedymonkey.createaddons.content.tradebot.clip.Track;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.level.Level;

/**
 * What a Villager Breeder's window shows (client only): which of the six approved clips the parents are in
 * ({@code assets/comedymonkeysaddons/villager_breeder/clips.json}, design/briefs/villager-breeder.md), how far in, and
 * the two villager entities it moves. The server sends only the state (asleep, courting, a birth's time); the scene
 * follows from it, so a player who arrives late sees the right moment and one who loads the chunk at night sees them
 * already in bed. The clip clock stands still while the shaft does ("they stand still where they are"), and a new
 * clip blends in from the last over half a second.
 */
public final class BreederStage {
	public static final String CLIPS = "/assets/comedymonkeysaddons/villager_breeder/clips.json";
	/** Ticks to blend from one clip into the next. */
	private static final float FADE_TICKS = 10;
	/** The parents' bones in the clips, and their feet at rest (model pixels, window to the north). */
	private static final String[] BODY = {"villager_a", "villager_b"}, HEAD = {"head_a", "head_b"};
	public static final float[] REST_X = {6, 10};
	public static final float REST_Y = 2.5f, REST_Z = 7;
	/** The hearts of the approved preview: three while courting, six at a birth, each at its middle (model pixels). */
	public static final String[] HEARTS = {"heart_a1", "heart_a2", "heart_a3", "heart_b1", "heart_b2", "heart_b3", "heart_b4",
		"heart_b5", "heart_b6"};
	public static final float[][] HEART_AT = {{7.6f, 9, 7}, {8.4f, 9, 7}, {8, 9, 7}, {6, 9.5f, 6}, {10, 9.5f, 6}, {8, 10.5f, 6.5f},
		{5, 6, 3}, {11, 6, 3}, {8, 5.5f, 2.5f}};

	public enum Scene {
		NONE("day_idle"), IDLE("day_idle"), COURT("breeding"), BIRTH("birth"), TO_SLEEP("going_to_sleep"),
		SLEEP("sleeping"), WAKE("waking");

		final String clip;

		Scene(String clip) {
			this.clip = clip;
		}
	}

	/** One parent's pose: feet offset (clip pixels, x mirrored as Blockbench keys it), body and head turn, scale. */
	public static final class Pose {
		public final Vector3f position = new Vector3f(), rotation = new Vector3f(), scale = new Vector3f(1), head = new Vector3f();

		void set(Pose other) {
			position.set(other.position);
			rotation.set(other.rotation);
			scale.set(other.scale);
			head.set(other.head);
		}

		void blend(Pose from, float t) {
			position.set(Mth.lerp(t, from.position.x, position.x), Mth.lerp(t, from.position.y, position.y), Mth.lerp(t, from.position.z, position.z));
			// turns take the short way round (the idle walk ends a full turn on)
			rotation.set(Mth.rotLerp(t, from.rotation.x, rotation.x), Mth.rotLerp(t, from.rotation.y, rotation.y),
				Mth.rotLerp(t, from.rotation.z, rotation.z));
			scale.set(Mth.lerp(t, from.scale.x, scale.x), Mth.lerp(t, from.scale.y, scale.y), Mth.lerp(t, from.scale.z, scale.z));
			head.set(Mth.rotLerp(t, from.head.x, head.x), Mth.rotLerp(t, from.head.y, head.y), Mth.rotLerp(t, from.head.z, head.z));
		}
	}

	private Scene scene = Scene.NONE;
	private float ticks, prevTicks;
	@Nullable
	private Scene fadeFrom;
	private float fadeFromTicks;
	private float fade = FADE_TICKS, prevFade = FADE_TICKS;
	private final Villager[] villagers = new Villager[2];
	private final VillagerData[] shown = new VillagerData[2];
	private final Pose scratch = new Pose(), scratchFrom = new Pose(), scratchWas = new Pose();
	private final Vector3f vector = new Vector3f();

	private static Clip clip(Scene scene) {
		return ClipLibrary.of(CLIPS).clip(scene.clip);
	}

	private static float lengthTicks(Scene scene) {
		return clip(scene).length() * 20;
	}

	public Scene scene() {
		return scene;
	}

	/** The villager drawn for this parent slot, or null for an empty one. */
	@Nullable
	public Villager villager(int slot) {
		return villagers[slot];
	}

	void tick(VillagerBreederBlockEntity be, Level level) {
		// The villagers drawn: made again when a parent changes
		for (int i = 0; i < 2; i++) {
			VillagerData look = be.parentLook(i);
			if (look == null) {
				villagers[i] = null;
				shown[i] = null;
			} else if (villagers[i] == null || !sameLook(look, shown[i])) {
				Villager made = EntityType.VILLAGER.create(level);
				if (made != null)
					made.setVillagerData(look);
				villagers[i] = made;
				shown[i] = look;
			}
		}

		long now = level.getGameTime();
		Scene want = wanted(be, now);
		prevTicks = ticks;
		prevFade = fade;
		if (want != scene) {
			if (scene != Scene.NONE && want != Scene.NONE) {
				fadeFrom = scene;
				fadeFromTicks = ticks;
				fade = prevFade = 0;
			}
			scene = want;
			ticks = prevTicks = startTicks(be, want, now);
		} else if (scene == Scene.COURT) {
			ticks = be.courtTicks();
		} else if (be.isRunning()) {
			ticks++;
		}
		if (fade < FADE_TICKS)
			fade++;

		for (int i = 0; i < 2; i++)
			if (villagers[i] != null)
				moveVillager(i, villagers[i]);
	}

	/** VillagerData has no equals(): every sync parses a new one, so compare what it holds. */
	private static boolean sameLook(VillagerData a, @Nullable VillagerData b) {
		return b != null && a.getType() == b.getType() && a.getProfession() == b.getProfession() && a.getLevel() == b.getLevel();
	}

	/** Which clip the state calls for, given the one playing (it finishes waking, a birth, going to bed). */
	private Scene wanted(VillagerBreederBlockEntity be, long now) {
		if (be.parentCount() == 0)
			return Scene.NONE;
		long sinceSleep = now - be.sleepChangedAt();
		if (be.isAsleep()) {
			if (scene == Scene.SLEEP)
				return Scene.SLEEP;
			if (scene == Scene.TO_SLEEP)
				return ticks >= lengthTicks(Scene.TO_SLEEP) ? Scene.SLEEP : Scene.TO_SLEEP;
			return sinceSleep < lengthTicks(Scene.TO_SLEEP) && scene != Scene.NONE ? Scene.TO_SLEEP : Scene.SLEEP;
		}
		if (scene == Scene.WAKE && ticks < lengthTicks(Scene.WAKE))
			return Scene.WAKE;
		if ((scene == Scene.SLEEP || scene == Scene.TO_SLEEP || scene == Scene.NONE) && sinceSleep >= 0
			&& sinceSleep < lengthTicks(Scene.WAKE))
			return Scene.WAKE;
		if (be.courtTicks() >= 0)
			return Scene.COURT;
		if (scene == Scene.BIRTH && ticks < lengthTicks(Scene.BIRTH))
			return Scene.BIRTH;
		long sinceBirth = now - be.birthAt();
		if ((scene == Scene.COURT || scene == Scene.NONE) && sinceBirth >= 0 && sinceBirth < lengthTicks(Scene.BIRTH))
			return Scene.BIRTH;
		return Scene.IDLE;
	}

	/** Where a clip starts: as far in as the server says it's been going. */
	private static float startTicks(VillagerBreederBlockEntity be, Scene scene, long now) {
		return switch (scene) {
			case TO_SLEEP, WAKE -> Mth.clamp(now - be.sleepChangedAt(), 0, lengthTicks(scene));
			case COURT -> Math.max(0, be.courtTicks());
			case BIRTH -> Mth.clamp(now - be.birthAt(), 0, lengthTicks(scene));
			default -> 0;
		};
	}

	/** Seconds into a clip at {@code clipTicks}. */
	private static float seconds(Clip clip, float clipTicks) {
		return clip.localTime(clipTicks / 20f);
	}

	/** One parent's pose at this point of the current clip, blended from the last clip while it fades in. */
	public void pose(int slot, float partialTicks, Pose out) {
		sample(scene, Mth.lerp(partialTicks, prevTicks, ticks), slot, out);
		float t = Mth.lerp(partialTicks, prevFade, fade) / FADE_TICKS;
		if (fadeFrom != null && t < 1) {
			sample(fadeFrom, fadeFromTicks, slot, scratchFrom);
			float eased = t * t * (3 - 2 * t);
			out.blend(scratchFrom, eased);
		}
	}

	private void sample(Scene scene, float clipTicks, int slot, Pose out) {
		Clip clip = clip(scene);
		float at = seconds(clip, clipTicks);
		channel(clip, BODY[slot], "position", at, out.position, 0);
		channel(clip, BODY[slot], "rotation", at, out.rotation, 0);
		channel(clip, BODY[slot], "scale", at, out.scale, 1);
		channel(clip, HEAD[slot], "rotation", at, out.head, 0);
	}

	private static void channel(Clip clip, String bone, String channel, float at, Vector3f out, float none) {
		Track track = clip.track(bone, channel);
		if (track == null)
			out.set(none);
		else
			track.sample(at, out);
	}

	/** How big the lantern's flame is drawn, 0 (dark) to about 1 (lit), from the clip's flame. */
	public float flame(float partialTicks) {
		return Math.max(0, boneScale("flame", partialTicks));
	}

	/**
	 * How big heart {@code i} is drawn now (0: not shown), with its offset from its middle in {@code offset} (clip pixels,
	 * x mirrored as Blockbench keys it). Only the clip playing counts: the hearts belong to courting and a birth.
	 */
	public float heart(int i, float partialTicks, Vector3f offset) {
		offset.set(0);
		if (scene == Scene.NONE)
			return 0;
		Clip clip = clip(scene);
		float at = seconds(clip, Mth.lerp(partialTicks, prevTicks, ticks));
		Track scale = clip.track(HEARTS[i], "scale");
		if (scale == null)
			return 0;
		float size = scale.sample(at, vector).x;
		Track position = clip.track(HEARTS[i], "position");
		if (position != null)
			position.sample(at, offset);
		return Math.max(0, size);
	}

	/** The newest baby popping into the basket in a birth (1 otherwise). */
	public float babyPop(float partialTicks) {
		return scene == Scene.BIRTH ? Math.max(0, boneScale("baby_3", partialTicks)) : 1;
	}

	private float boneScale(String bone, float partialTicks) {
		float now = channelScale(scene, Mth.lerp(partialTicks, prevTicks, ticks), bone);
		float t = Mth.lerp(partialTicks, prevFade, fade) / FADE_TICKS;
		if (fadeFrom != null && t < 1)
			return Mth.lerp(t, channelScale(fadeFrom, fadeFromTicks, bone), now);
		return now;
	}

	private float channelScale(Scene scene, float clipTicks, String bone) {
		if (scene == Scene.NONE)
			return 0;
		Clip clip = clip(scene);
		Track track = clip.track(bone, "scale");
		return track == null ? 0 : track.sample(seconds(clip, clipTicks), vector).x;
	}

	/** Turns the villager to face north (the pose turns it from there), with its head, and swings its legs while it walks. */
	private void moveVillager(int slot, Villager villager) {
		villager.tickCount++;
		// its own scratch pose: pose() blends through scratchFrom
		pose(slot, 0, scratchWas);
		float wasX = scratchWas.position.x, wasZ = scratchWas.position.z, wasHeadX = scratchWas.head.x, wasHeadY = scratchWas.head.y;
		pose(slot, 1, scratch);
		float dx = scratch.position.x - wasX, dz = scratch.position.z - wasZ;
		boolean upright = Math.abs(scratch.rotation.x) < 20 && Math.abs(scratch.rotation.z) < 20;
		boolean walking = upright && dx * dx + dz * dz > 0.03f * 0.03f;
		villager.walkAnimation.update(walking ? 0.6f : 0, 0.4f);
		villager.yBodyRotO = villager.yBodyRot = 180;
		villager.yRotO = 180;
		villager.setYRot(180);
		villager.yHeadRotO = 180 + wasHeadY;
		villager.yHeadRot = 180 + scratch.head.y;
		villager.xRotO = wasHeadX;
		villager.setXRot(scratch.head.x);
	}
}
