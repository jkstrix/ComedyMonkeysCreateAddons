# Make ModelMaker's PBR preview show what Aetheris shows

Work in `E:/Repos/ModelMaker`. The goal is that a set of LabPBR maps looks the same in ModelMaker's PBR preview as it does in the game under Aetheris: the viewport with PBR lighting, and `screenshot render {lighting: pbr, relief}`. Then a look approved in ModelMaker still holds in the game.

## Why

The Crafting Barrel's `_s` / `_n` maps were approved piece by piece in ModelMaker's PBR preview. In the game under Aetheris the same maps came out **far too bumpy**, and the **metals weren't shiny enough**. A fix was then made by eye in the game:
- height depth × 0.4;
- metal roughness down to about 0.2–0.3.

ModelMaker's preview therefore flatters the bumpiness and the shine. Today it is not a reliable judge.

## Ground truth: Aetheris's own source

Aetheris is the same owner's renderer. Its source is `E:/Repos/WorldRender`; read it there and port it, don't guess. Ignore `.claude/worktrees`. The files:

- `src/main/resources/assets/aetheris/shaders/terrain/gbuffer.frag` covers how the maps are read:
  - relief (parallax);
  - relief self-shadowing;
  - the normal boost;
  - roughness widening.
- `src/main/resources/assets/aetheris/shaders/lib/lighting.glsl` covers the shading:
  - `reflectance` (LabPBR F0 and metal ids);
  - `surroundings` (the sky stand-in that rough and smooth surfaces mirror);
  - `surfaceLight` (sun GGX, the light from all round, mirror strength);
  - `toScreen` (exposure and the curve).
- `lib/reflection.glsl` and `terrain/resolve.frag` cover the reflected scene.
- `config/aetheris-client.toml` settings in use:
  - `parallax = true`, `parallaxShadows = true`, `parallaxDepth = 100`;
  - `builtInPbr = true`;
  - `reflections = true`, `tracedReflections = true`;
  - `autoExposure = true`.

## What ModelMaker does differently today

ModelMaker's preview is `src/renderer/src/viewport/scene.ts` `aetherisMaterial`, plus `texture/pbr.ts`, `viewport/snapshot.ts` and `components/Viewport.tsx`. Confirm each point in the code before changing anything.

1. **No height at all.** ModelMaker draws relief only through the normal map. Aetheris reads the `_n` alpha as height and draws real parallax occlusion:
   - `RELIEF_DEPTH = 0.25`: alpha 0 sits a quarter of a block (4 px) below the face, depth = 1 − A;
   - 32 steps plus 6 refining steps;
   - faded out over the last two fifths of 48 blocks;
   - eased away at grazing angles (`smoothstep(0.06, 0.32, view.z)`), with the line of sight held to a least steepness of 0.2;
   - relief self-shadowing from the sun, 16 steps.

   This is the main reason maps looked fine in ModelMaker but lumpy in game.
2. **Normal boost cap.** Aetheris multiplies the tilt by 1.6 but caps the lean at `max(own lean, 0.8)`. ModelMaker uses `normalScale 1.6` with no cap.
3. **Roughness widening.** At a distance, where a pixel covers a texel or more of the map, Aetheris adds the normal's screen-space change to GGX roughness (`spread`, capped at 0.2; the `ROUGHNESS_AS_GIVEN` comment). Bumpy normals make metals duller in game.
4. **What metals reflect.**
   - ModelMaker uses three.js's `RoomEnvironment`, a bright indoor studio.
   - Aetheris mirrors its sky / horizon / ground stand-in (`surroundings`, the ground a dull green-grey) or the traced scene, scaled by smoothness² and Karis's edge-on fit.
   - The studio makes metals look much shinier in ModelMaker than in game.
5. **Light balance and curve.**
   - ModelMaker: key, fill and ambient 1.35 lights, `NeutralToneMapping`.
   - Aetheris: the sun's GGX and diffuse with a 0.9 metal scatter. The light from all round is set by the lightmap and `SKY_FILL`, with 0.78 for sideways faces, 1.0 up, 0.55 down. Ambient is darkened where the normal tilts away (`mix(1, tilted², 0.7)`).
   - Aetheris's curve is `1 − exp(−c·EXPOSURE)`, then gamma, then `lookGrade`.
   - Match the sun's direction and the ratio of sun to fill for a clear day.

## Reference set (in the mod repo)

`E:/Repos/Flight Goggles Compat/design/pbr/aetheris-reference/` holds:

- **`albedo/`**: the 27 barrel textures (Crafting Barrel and Upgraded Barrel, every tier).
- **`A-maps/`**: the maps ModelMaker approved, which looked too bumpy and dull in game.
- **`B-maps/`**: the maps after the in-game fix (height × 0.4, smoother metals), which the owner approved in game.
- **`ingame-A-*.png` / `ingame-B-*.png`**: Aetheris screenshots of each set.
  - Scene: a flat superflat world, clear weather, `time set 3000` (sun about 45° up in the east).
  - Barrels in a row along +x facing south (z+).
  - Close shots from about 1.7 blocks away, looking at 151° yaw and 36° pitch.
  - `plain` = plain Crafting Barrel, `gold` = Gold Crafting Barrel, `row` = all of them.

## What done looks like

- Load the plain and gold Crafting Barrel with the A maps and with the B maps. Light them like the reference: same sun angle, from the same direction and distance.
- A must read as bumpy and dull as `ingame-A`, and B as flat and shiny as `ingame-B`. Put each ModelMaker render beside its in-game shot for the owner to judge.
- Ported pieces are tested where they can be: the height-to-depth sum, the tilt cap, the LabPBR decode, and the mirror strength.
- An Aetheris-matched preset is the default for `lighting: pbr`. Any studio look stays available under another name.
- The changelog and the MCP tool descriptions say what changed.

The owner previews changes before they're final: show the side-by-side renders and wait for their OK.
