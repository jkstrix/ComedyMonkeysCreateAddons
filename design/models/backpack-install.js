// Installs the Backpack's data (backpack spec, phase 1): the upgrade item models from their ModelMaker exports, the
// five tiers' blockstates, item models and loot tables, the particle model, lang lines and tags.
// Usage: node backpack-install.js <upgrade export folder> <mod resources folder>
const fs = require('fs');
const path = require('path');

const [UPGRADES, RES] = process.argv.slice(2);
const NS = 'comedymonkeysaddons';
const A = path.join(RES, 'assets', NS), D = path.join(RES, 'data', NS);
const write = (file, data) => {
	fs.mkdirSync(path.dirname(file), { recursive: true });
	fs.writeFileSync(file, typeof data === 'string' ? data : JSON.stringify(data, null, 2) + '\n');
};

// ---------------------------------------------------------------- upgrade items: the model's elements as the item model
const UPGRADE_IDS = ['upgrade_base', 'crafting_upgrade', 'feeding_upgrade', 'magnet_upgrade', 'tool_holder_upgrade', 'water_tank_upgrade',
	'lava_tank_upgrade', 'stack_upgrade_1', 'stack_upgrade_2', 'refill_upgrade', 'deposit_upgrade', 'void_upgrade',
	'compacting_upgrade', 'bedroll_upgrade', 'led_light_upgrade'];
const src = path.join(UPGRADES, 'assets', NS);
for (const id of UPGRADE_IDS) {
	const model = JSON.parse(fs.readFileSync(path.join(src, 'models/block', id + '.json'), 'utf8'));
	const tex = `${NS}:item/backpack/${id}`;
	for (const key of Object.keys(model.textures)) model.textures[key] = tex;
	write(path.join(A, 'models/item', id + '.json'), model);
	for (const map of ['', '_n', '_s']) {
		const from = path.join(src, 'textures/block', id + map + '.png');
		if (fs.existsSync(from)) {
			fs.mkdirSync(path.join(A, 'textures/item/backpack'), { recursive: true });
			fs.copyFileSync(from, path.join(A, 'textures/item/backpack', id + map + '.png'));
		}
	}
}

// ---------------------------------------------------------------- the five tiers
const TIERS = [['plain', 'backpack', 'Backpack'], ['andesite', 'andesite_backpack', 'Andesite Backpack'],
	['copper', 'copper_backpack', 'Copper Backpack'], ['brass', 'brass_backpack', 'Brass Backpack'],
	['netherite', 'netherite_backpack', 'Netherite Backpack']];
// drawn by its renderer: the block model only gives the particles
write(path.join(A, 'models/block/backpack/particle.json'), { textures: { particle: `${NS}:block/backpack/placed` } });
// the item: the renderer draws the bare placed pack; the display is a block's, a little larger in the hand
const ITEM = {
	parent: 'minecraft:builtin/entity',
	gui_light: 'side',
	textures: { particle: `${NS}:block/backpack/placed` },
	display: {
		gui: { rotation: [30, 225, 0], translation: [0, 0, 0], scale: [0.75, 0.75, 0.75] },
		ground: { rotation: [0, 0, 0], translation: [0, 3, 0], scale: [0.4, 0.4, 0.4] },
		fixed: { rotation: [0, 180, 0], translation: [0, 0, 0], scale: [0.75, 0.75, 0.75] },
		head: { rotation: [0, 0, 0], translation: [0, 0, 0], scale: [1, 1, 1] },
		thirdperson_righthand: { rotation: [75, 45, 0], translation: [0, 2.5, 0], scale: [0.45, 0.45, 0.45] },
		thirdperson_lefthand: { rotation: [75, 45, 0], translation: [0, 2.5, 0], scale: [0.45, 0.45, 0.45] },
		firstperson_righthand: { rotation: [0, 45, 0], translation: [0, 0, 0], scale: [0.5, 0.5, 0.5] },
		firstperson_lefthand: { rotation: [0, 225, 0], translation: [0, 0, 0], scale: [0.5, 0.5, 0.5] },
	},
};
for (const [, id] of TIERS) {
	write(path.join(A, 'blockstates', id + '.json'), { variants: { '': { model: `${NS}:block/backpack/particle` } } });
	write(path.join(A, 'models/item', id + '.json'), ITEM);
	// never lost to a blast: its contents live under its id (no survives_explosion)
	write(path.join(D, 'loot_table/blocks', id + '.json'), {
		type: 'minecraft:block',
		random_sequence: `${NS}:blocks/${id}`,
		pools: [{
			rolls: 1, bonus_rolls: 0,
			entries: [{
				type: 'minecraft:item', name: `${NS}:${id}`,
				functions: [{
					function: 'minecraft:copy_components', source: 'block_entity',
					include: [`${NS}:backpack_id`, `${NS}:backpack_dye`, `${NS}:backpack_look`, 'minecraft:custom_name'],
				}],
			}],
		}],
	});
}
write(path.join(D, 'tags/item/backpacks.json'), { values: TIERS.map(([, id]) => `${NS}:${id}`) });
write(path.join(D, 'tags/item/backpack_upgrades.json'), { values: UPGRADE_IDS.slice(1).map((id) => `${NS}:${id}`) });

// ---------------------------------------------------------------- lang
const LANG = {};
for (const [tier, id, name] of TIERS) {
	LANG[`block.${NS}.${id}`] = name;
	LANG[`item.${NS}.${id}`] = name;
	LANG[`${NS}.backpack.tier.${tier}`] = name;
}
const NAMES = {
	upgrade_base: 'Upgrade Base', crafting_upgrade: 'Crafting Upgrade', feeding_upgrade: 'Feeding Upgrade', magnet_upgrade: 'Magnet Upgrade',
	tool_holder_upgrade: 'Tool Holder Upgrade', water_tank_upgrade: 'Water Tank Upgrade', lava_tank_upgrade: 'Lava Tank Upgrade',
	stack_upgrade_1: 'Stack Upgrade I', stack_upgrade_2: 'Stack Upgrade II', refill_upgrade: 'Refill Upgrade', deposit_upgrade: 'Deposit Upgrade',
	void_upgrade: 'Void Upgrade', compacting_upgrade: 'Compacting Upgrade', bedroll_upgrade: 'Bedroll Upgrade', led_light_upgrade: 'LED Light Upgrade',
};
for (const [id, name] of Object.entries(NAMES)) LANG[`item.${NS}.${id}`] = name;
const TOOLTIPS = {
	crafting: 'A 3x3 crafting grid on the backpack screen that keeps its items',
	feeding: 'Eats from the backpack when a food\'s whole value fits. Skips harmful food',
	magnet: 'Pulls dropped items nearby into the backpack. Never takes from Create machines or belts',
	tool_holder: 'Holds 6 tools and swaps in the best one when you mine or fight',
	water_tank: 'A water tank, filled and emptied with buckets on the screen',
	lava_tank: 'A lava tank, filled and emptied with buckets on the screen',
	stack_1: 'Stacks in the backpack hold twice as much',
	stack_2: 'Stacks in the backpack hold four times as much',
	refill: 'Refills a hotbar stack from the backpack when it runs out',
	deposit: 'Sneak-click a chest with the backpack to unload what it already holds',
	void: 'Destroys items that pass its filter as they come in',
	compacting: 'Squeezes nuggets into ingots and ingots into blocks as they come in',
	bedroll: 'Sleep anywhere at night, without setting your spawn',
	led_light: 'A light on the backpack that follows you',
};
for (const [kind, text] of Object.entries(TOOLTIPS)) LANG[`${NS}.backpack.upgrade.${kind}.tooltip`] = text;
Object.assign(LANG, {
	[`${NS}.backpack.upgrade.min_tier`]: 'Fits a %s or better',
	[`${NS}.backpack.slots`]: '%s slots, %s upgrade slots',
	[`${NS}.backpack.gui.search`]: 'Search…',
	[`${NS}.backpack.gui.switch_on`]: 'On: click to switch off',
	[`${NS}.backpack.gui.switch_off`]: 'Off: click to switch on',
	[`${NS}.backpack.gui.open_settings`]: 'Settings',
	[`${NS}.backpack.gui.close_settings`]: 'Close settings',
});
const langFile = path.join(A, 'lang/en_us.json');
let lang = fs.readFileSync(langFile, 'utf8');
const existing = JSON.parse(lang);
const lines = Object.entries(LANG).filter(([k]) => !(k in existing)).map(([k, v]) => `  ${JSON.stringify(k)}: ${JSON.stringify(v)}`);
if (lines.length) {
	lang = lang.replace(/\s*\}\s*$/, ',\n' + lines.join(',\n') + '\n}\n');
	fs.writeFileSync(langFile, lang);
}
console.log(`installed ${UPGRADE_IDS.length} upgrade models, ${TIERS.length} tiers, ${lines.length} lang lines`);
