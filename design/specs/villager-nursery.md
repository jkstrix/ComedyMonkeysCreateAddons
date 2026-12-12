# Villager Nursery: Systems Spec

Status: ready for development  ·  Related: [Villager Breeder spec](villager-breeder.md) (D15, D17–D19, D44 there), brief to come at `../briefs/villager-nursery.md`

## Concept
User, 2026-12-12: "nursery one block, turns babies into adults, follows vanilla growing up rules, can be fed babies via hoppers and chutes etc, has a item storage of 6 (total used for babies and adults) items can be taken by right clicking, or by chute and hopper etc".

Clarified: the **Villager Nursery** is the raising block the Villager Breeder spec parked (Breeder D17). Baby Villager items go in, they grow up at vanilla's pace while a shaft turns, and jobless adult **Villager** items come out, for trading halls, the Trade Bot and Trade Master, or back into a Breeder as parents.

## Decisions
| # | Area | Decision | Source |
|---|---|---|---|
| D1 | Name and size | **Villager Nursery**, a single block | user, 2026-12-12 ("nursery one block") |
| D2 | Purpose | Turns **Baby Villager** items into **Villager** items (jobless adults); the items are the Breeder's (Breeder D15, D19) | user, 2026-12-12; Breeder D17 |
| D3 | Growing | **Vanilla's growing-up rules**: a baby villager grows up in **24,000 ticks (20 minutes)** of growing time. Vanilla villagers can't be fed to grow faster, so nothing speeds it up | user, 2026-12-12 ("follows vanilla growing up rules") |
| D4 | Storage | **6 slots in all, shared by babies and adults**: each slot holds one Baby Villager or one Villager (the items don't stack, Breeder D15). A baby grows into an adult in its own slot | user, 2026-12-12 ("item storage of 6 (total used for babies and adults)") |
| D5 | Babies in | By **hoppers, chutes and the like**, and by hand | user, 2026-12-12 ("can be fed babies via hoppers and chutes etc") |
| D6 | Adults out | By **right-clicking** (the screen, D10), or by **chutes, hoppers and the like** (adults only, D11) | user, 2026-12-12 ("items can be taken by right clicking, or by chute and hopper etc") |
| D7 | Type | The adult keeps the baby's biome type (Breeder D18) | Breeder spec |
| D8 | Items stay items | Babies only grow inside a Nursery; as items anywhere else they never grow (Breeder D44) | Breeder D44 |
| D9 | Power | **A turning shaft, fixed stress**, like the Breeder and the pens: the same SU at any speed above zero, and babies grow only while it turns (the clocks pause when it stops). Speed never makes them grow faster | user, round 1 |
| D10 | Right-click | **Opens it like a chest**: a screen with the 6 slots and each baby's growth. Using a Baby Villager on it puts it straight in, as on the Breeder | user, round 1 |
| D11 | Automation out | **Adults only**: hoppers, chutes, funnels and the rest take only grown Villagers out. Babies stay until they've grown, so a hopper underneath never pulls one back out | user, round 1 |
| D12 | Half-grown | A baby taken out before it's grown (by a player, in the screen) **loses its growth**: it comes out a fresh newborn and starts over in any Nursery. The Baby Villager item holds no growth | user, round 1 |
| D13 | Growing together | **Every baby inside grows at once**, each on its own 20-minute clock from when it went in, as vanilla babies do | user, round 2 |
| D14 | Stress | **256 SU**, fixed at any speed (as the Breeder and the Animal Pen), while at least one baby is growing; **0 when empty or holding only adults** | user, round 2; defaults approved round 2 |
| D15 | Night | **Babies keep growing through the night** (vanilla). Inside, they're drawn **asleep** at night and the room dims, matching the Breeder's night (vanilla villager hours, Breeder D38, Overworld clock in every dimension, Breeder D39) | user, round 2 |
| D16 | Refusals | Only Baby Villager items go in. **Villager items, Capture Bottles and anything else are refused**, by hand with a hint, by automation simply not accepted | defaults approved, round 2 |
| D17 | Breaking | Drops the Nursery, every **baby as a fresh newborn** (D12) and every adult as a Villager | defaults approved, round 2 |
| D18 | Info | **Comparator**: how many of the 6 slots hold grown adults (0–15). **Goggles**: babies growing, adults ready, the next one's time left, status. **Display Links**: adults ready, and status | defaults approved, round 2 |
| D19 | Moving, unloaded | Pistons, contraptions and Carry On keep its contents. **Nothing grows while it's moving or unloaded** (no catch-up), as vanilla babies don't age in unloaded chunks | defaults approved, round 2 |
| D20 | No speed-ups | **No config key for the 20 minutes** (vanilla's, fixed, as the Breeder's cooldown); stress is a `CMConfig` key. **No enchantment fits it** | defaults approved, round 2 |
| D21 | Sounds | **No sound at all**: no ambient, no sound at a grow-up, nothing asleep (the cradles rock silently). *Replaces the approved default of vanilla baby-villager sounds* | user, 2026-12-12 ("doesn't require any sound at all") |
| D22 | Teaching | **One Ponder scene**, **JEI info**, and an advancement for the first grown Villager: **"All Grown Up"**, "Raise a Baby Villager into a Villager in a Nursery. They grow up so fast" (child of the Breeder's "Baby Boom") | defaults approved round 2; name user, round 3 |
| D23 | Recipe | Shaped: **Lantern** top, **any Wool** left and right, **Andesite Casing** centre, **any Bed** bottom, **Andesite Alloy** corners | user, round 3 |
| D25 | Adults out in the world | A Villager item is **placed like a spawn egg** (a player using it on a block lets out a jobless adult), and once out it **can only be picked back up with a Capture Bottle** (which keeps it whole as a bottled villager). Nothing turns a villager back into a Villager item. As built for the Breeder (Breeder D20, D27, D43) | user, 2026-12-12 ("adult villagers can be placed like spawn eggs, can only be picked back up with bottles") |
| D26 | Rocking | Each slot is a **rocking cradle**; a cradle **rocks only while it holds a baby**. Empty cradles and cradles holding a grown Villager stand still. Babies always lie down in them (brief) | user, 2026-12-12 ("cradles shouldn't rock unless there is a baby in it") |
| D24 | Look | Left to the art stage (voxel-art-director brief, ModelMaker preview): a pen-family box with a window, babies visible inside, drawn asleep at night (D15). Same family as the Breeder | defaults approved, round 2 |

## Open Questions
None. Every gap was answered by the user or with approved defaults (rounds 1–3, 2026-12-12).

## Core Loop
1. A Breeder's babies come out by chute or hopper into the Nursery below or beside it (or a player puts them in).
2. With a shaft turning, every baby inside grows on its own clock; 20 minutes later each is a jobless adult Villager item in the same slot.
3. A hopper or chute takes the adults out (only adults), to a trading hall, a Trade Bot's chest, a package or back into a Breeder as parents; or a player opens it and takes them.
4. Six slots in all: with adults left waiting, there's less room for babies, so a working Nursery keeps its output moving.

At most 6 every 20 minutes: **up to 18 Villagers an hour**, roughly matching what a Breeder feeding it makes (about 2 a day-cycle each), so one Nursery keeps up with several Breeders.

## Behaviour / Rules
1. **Slots.** Six single-item slots, shared. A slot holds a Baby Villager (growing) or a Villager (grown).
2. **In.** A Baby Villager goes into the first free slot, by hand (using it on the Nursery) or by any automation, on every face but the back (the shaft). Anything else is refused (D16).
3. **Growing.** Each baby keeps its own growth ticks, 0 to 24,000. Every tick the Nursery turns (speed above zero and not overstressed), each baby's count goes up by one, day and night. When a count reaches 24,000, that slot's Baby Villager becomes a Villager of the same type, with a few happy-villager sparkles and no sound (D21).
4. **Paused.** Stopped, overstressed, moving on a contraption or unloaded: nothing grows; the counts are kept (saved with the block).
5. **Out.** Automation can extract only Villager items (D11). In the screen, a player can take anything; a Baby Villager taken out comes out fresh (D12).
6. **Stress.** 256 SU (config) while any baby is in it, at any speed; 0 when empty or holding only adults (D14).
7. **Night.** Growing doesn't change at night (D15); the look does: the babies are drawn asleep, by vanilla villager hours on the Overworld's clock.
8. **Breaking.** Drops everything (D17); babies as fresh newborns.
9. **Items.** The Breeder's items are used unchanged: a Villager let out by a player is a fresh jobless adult of its type, and as items neither ever grows (Breeder D27, D44).

## Progression
**Mid game, alongside the Villager Breeder.** It needs Andesite Casing (Create's first casing) and the Breeder's babies to be useful. It unlocks hands-off villager supply: babies to adults to a Trade Bot or Trade Master's trading hall, or more parents for more Breeders, without ever handling a loose baby.

## Balance
- **Rate**: vanilla's 20 minutes exactly; no speed-ups (D3, D20). Six at once matches letting six babies out in a field, so it's a convenience and logistics win, not a faster villager source.
- **Cost**: a mid-tier recipe and 256 SU while growing.
- **Exploits checked**:
  - *Take a baby out and back to reset or skip*: taking one out only loses growth (D12); nothing skips it.
  - *Duplication by breaking mid-growth*: each slot drops exactly the one item it holds (D17).
  - *Catch-up after unloading*: none (D19).
  - *Grown adults straight into a Breeder*: intended. A Villager item can be a parent (Breeder D40); the Breeder's vanilla 5-minute wait still applies.
- **Useless check**: without it, babies have to be let out and wait 20 minutes in the world, then caught again with Capture Bottles. The Nursery keeps the whole chain as items.

## Create Integration
| System | Interaction | Notes |
|---|---|---|
| Shafts and gears | Yes: shaft in the back, 256 SU fixed | Speed doesn't matter (D9) |
| Belts and depots | Through funnels | Babies in, adults out |
| Chutes, hoppers, funnels, smart chutes | Yes | Babies in on any face but the back; only adults out (D11) |
| Mechanical arms | Yes | Same rules as funnels |
| Deployers | No use | It has no tool use; Deployers can't let the items out either (Breeder D43) |
| Contraptions | Rides along without growing; keeps its contents | D19 |
| Logistics and packages | Indirectly | Adults are items: they travel in packages and on trains |
| Vaults | Indirectly | Adults store anywhere and never grow up or change (Breeder D44) |
| Comparators, Display Links | Yes | D18 |
| Goggles | Yes | D18 |
| Ponder | Yes, one scene | D22 |

## Technical Notes
- **Classes:** `VillagerNurseryBlock` (kinetic, facing, back shaft) and its block entity, sharing the Breeder's helpers (`FixedStress`, the GUI kit and quick-move menu, `BreederStage`-style client scene for the look). Six slots in one `ItemStackHandler` (limit 1), a per-slot growth int array.
- **Growth:** an int per slot (0–24,000), counted only while `isRunning()`. Reaching 24,000 swaps the slot's stack for `VillagerItem.of(VILLAGER, typeOf(baby))`.
- **Automation handler:** insert only Baby Villager items; extract only Villager items (D11). No handler on the back.
- **Screen handler:** the player can take anything; taking a baby resets that slot's growth (D12). Quick moves (`QuickTransferMenu`) on all six slots.
- **Saving:** the six stacks and six growth counts.
- **Sync:** each slot's item and growth fraction, and the asleep state for the renderer.
- **Config (`CMConfig`, server):** `nurseryStress` 256. No growth-time key (D20).
- **Data:** recipe (D23), loot table (drops itself; contents drop from the block entity), the advancement "All Grown Up" (child of "Baby Boom"), lang (name, tooltip, goggles, statuses, refusal hints, JEI, Ponder, advancement), pickaxe tag. No enchantable tags.
- **Sounds:** none (D21). No sound events, no playSound calls.
- **Tests (game tests):** a baby becomes an adult of its type after exactly 24,000 turning ticks; six grow at once; nothing grows when stopped, overstressed or holding only adults (and then no stress); the growth carries on through the night; a hopper takes only adults; automation can't put adults or Capture Bottles in; a player taking a half-grown baby out gets a fresh one, and putting it back starts at 0; breaking drops each item once (babies fresh); 256 SU while growing, 0 with only adults; right-click opens the screen; config default; no enchantment fits.

# ONE MINUTE UNDERSTANDING

The Villager Nursery is the Villager Breeder's partner. Babies from a Breeder go in, by chute, hopper or hand. With a shaft turning (256 SU) every baby inside grows up at vanilla's pace, 20 minutes, all six at once and right through the night. Each one turns into a jobless adult **Villager** item in its slot, and hoppers and chutes take only the adults out. Six slots in all, shared by babies and adults. Right-click opens it like a chest; a baby taken out early starts over.

# WHAT IT IS
A single-block, shaft-powered machine that grows Baby Villager items into jobless adult Villager items at vanilla's pace. It's the Villager Breeder's partner in the farm family.

# WHY IT EXISTS
- Turns the Breeder's babies into usable adults without ever letting one loose.
- Keeps villager supply as items, so Create logistics carry it end to end.
- Feeds trading halls, Trade Bots, Trade Masters and more Breeders.

# HOW PLAYERS USE IT
- Put it where a Breeder's chute or hopper can feed it.
- Turn a shaft in its back (256 SU at any speed).
- Babies grow up in 20 minutes, all at once.
- A hopper or chute below takes the grown Villagers out.
- Or right-click it, like a chest, and take them.

# HOW IT FITS CREATE
- Rotation in the back; fixed stress at any speed.
- Chutes, hoppers, funnels and arms: babies in, adults out.
- Adults are items: packages, vaults, trains, belts.
- Comparator, goggles and Display Links read it.
- One Ponder scene teaches it.

# IMPORTANT RULES
- Vanilla's 20 minutes, never faster.
- Grows only while the shaft turns.
- Every baby inside grows at once, on its own clock.
- Six slots, shared by babies and adults.
- Automation takes only adults out.
- Only Baby Villager items go in.
- A baby taken out early loses its growth.
- Keeps growing at night (drawn asleep).
- Nothing grows while unloaded or moving.
- Adults keep the baby's biome type.

# EDGE CASES
- Full of adults: no room for new babies until some are taken.
- Shaft stops mid-growth: growth pauses and carries on later.
- Broken mid-growth: babies drop as fresh newborns, adults as Villagers.
- Overstressed: like stopped.
- Chunk unloaded: no growth, no catch-up.
- On a contraption: rides along, keeps its contents, doesn't grow.
- A hopper underneath with only babies inside: takes nothing.
- A Villager item or Capture Bottle offered: refused with a hint.
- Night in the Nether or End: follows the Overworld's clock for the look only.
- Two players at once: one shared inventory, as a chest.

# DEVELOPMENT CHECKLIST
- [ ] `VillagerNurseryBlock` + block entity (kinetic, facing, back-only shaft, fixed 256 SU while a baby grows)
- [ ] Six shared single slots; per-slot growth counts; growth only while turning
- [ ] Baby → Villager of the same type at 24,000 ticks, with sound and sparkles
- [ ] Automation: babies in only, adults out only; nothing on the back
- [ ] Right-click screen (GUI kit, quick moves, growth gauges) and menu; a baby taken out comes out fresh
- [ ] Using a Baby Villager on it puts it in; refusal hints for Villagers, bottles, anything else
- [ ] Renderer: babies visible inside, asleep at night (see the brief)
- [ ] Goggles, comparator, Display Link source
- [ ] Saving and sync of every field
- [ ] `nurseryStress` in `CMConfig`
- [ ] Recipe, loot table, pickaxe tag, lang
- [ ] No enchantment fits it
- [ ] Ponder scene; JEI info; "All Grown Up" advancement
- [ ] Game tests (Technical Notes list)
- [ ] Look: voxel-art-director brief → ModelMaker preview → export
- [x] Sounds: none (D21)

# "IDIOT TEST"
- Babies in, grown Villagers out.
- Twenty minutes, vanilla's time, never faster.
- Shaft in the back, 256 SU, any speed.
- All babies inside grow at once.
- Six slots for babies and adults together.
- Hoppers and chutes take only adults.
- Right-click opens it like a chest.
- A baby taken out early starts over.
- Keeps growing at night, drawn asleep.
- No growing while unloaded or moving.

# COMPLETENESS SCORE
Gameplay: 100% · World Integration: 100% · Balance: 95% · Progression: 95% · Automation: 100% · Edge Cases: 95% · **Overall Design Readiness: 95%**

- Gameplay 100%: every rule decided.
- World Integration 100%: night, dimensions, unloading and moving decided.
- Balance 95%: matches vanilla; how many Nurseries a Breeder farm wants to be confirmed in play-testing.
- Progression 95%: placed beside the Breeder; its Ponder and JEI wording not yet written.
- Automation 100%: in, out and refusals decided per face.
- Edge Cases 95%: the look at night depends on the art brief.
