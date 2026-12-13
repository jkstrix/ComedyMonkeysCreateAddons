// The house materials' PBR, by ModelMaker preset (modelmaker-library/pbrs/<id>.json holds metal, rough, relief: the
// one source for those). This file adds what LabPBR needs that a preset doesn't say: which metal (G), and porosity (B).
//
// LabPBR 1.3 (_s): R perceptual smoothness = 1 - rough (ModelMaker's rough is perceptual); G 0-229 linear F0 (10 = 4%,
// any dielectric here) or 230 iron, 231 gold, 232 aluminium, 233 chrome, 234 copper, 235 lead, 236 platinum, 237 silver,
// 255 albedo as F0; B porosity 0-64 (wood 12) / subsurface 65-255; A emission 0-254, 255 none.
// (_n): DirectX normal in RG (green points down), B ambient occlusion (255 none), A height (255 the surface, min 1).
// palette: the material's shades (design/visual-language.md), for telling it apart by colour where one region is
// painted with several materials.
const DIELECTRIC = 10;
module.exports = {
  // steel is painted / blued: a dielectric coating (F0 40, in the preset), not bare metal: as bare iron it mirrored the
  // sky and washed out to light grey (user picked painted, 2026-12-13, on the Catapult Base)
  house_steel: { f0: 230, porosity: 0, palette: ['#2f343b', '#3c424a', '#4a5059'] },
  house_steel_recess: { f0: 230, porosity: 0, palette: ['#1f2327', '#2a2f35', '#2f343b'] },
  house_worked_iron: { f0: 230, porosity: 0, palette: ['#5f605c', '#8a8c86', '#9a9c95'] },
  house_brass: { f0: 255, porosity: 0, palette: ['#7e6832', '#8f7638', '#a3873f', '#b08f45'] }, // no brass in LabPBR's list: its own colour as F0
  house_copper: { f0: 234, porosity: 0, palette: ['#7a4a2e', '#8a5434', '#9c5f3a', '#b87a4e'] },
  house_andesite: { f0: DIELECTRIC, porosity: 20, palette: ['#6b6e6a', '#73766f', '#7c7f79', '#8a8c86'] },
  house_walnut: { f0: DIELECTRIC, porosity: 12, palette: ['#4e3626', '#634532', '#6f4d36'] },
  house_work_board: { f0: DIELECTRIC, porosity: 12, palette: ['#8f887a', '#979080', '#9f9888'] },
  house_rubber: { f0: DIELECTRIC, porosity: 0, palette: ['#26272a', '#323337'] },
  house_paint: { f0: DIELECTRIC, porosity: 0, palette: ['#b39234'] },
  house_gold: { f0: 231, porosity: 0, palette: ['#6e5a2a', '#9c8240', '#b08f45', '#c9a75a'] },
  house_netherite: { f0: 255, porosity: 0, palette: ['#241e1f', '#31292a', '#3a3233', '#443a3b', '#5d5052'] }, // no netherite in LabPBR: its own colour as F0
  house_dark_iron: { f0: 255, porosity: 0, palette: ['#24282d', '#3c424a', '#4a5059', '#28221c', '#302c29', '#453f3b'] }, // dark bands: shiny, but their own dark colour as F0 (hard-coded iron turns them silver)
  house_diamond: { f0: 44, porosity: 0, palette: ['#4f8a96', '#6fb7c4', '#8fc8d2'] }, // a gem: diamond's F0 (IOR 2.42) is about 17%
};
