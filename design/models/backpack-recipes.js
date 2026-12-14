// Writes the Backpack's recipes (backpack spec D15, D21, D22, D48, D52, D69, D85).
// Usage: node backpack-recipes.js <mod resources folder>
const fs = require('fs');
const path = require('path');
const NS = 'comedymonkeysaddons';
const R = path.join(process.argv[2], 'data', NS, 'recipe', 'backpack');
const write = (name, data) => {
	const file = path.join(R, name + '.json');
	fs.mkdirSync(path.dirname(file), { recursive: true });
	fs.writeFileSync(file, JSON.stringify(data, null, 2) + '\n');
};
const item = (id) => ({ item: id });
const tag = (id) => ({ tag: id });
const result = (id, count = 1) => ({ id, count });

// The plain pack: day-one vanilla (D22)
write('backpack', {
	type: 'minecraft:crafting_shaped', category: 'equipment',
	pattern: ['SLS', 'LCL', 'LLL'],
	key: { S: item('minecraft:string'), L: item('minecraft:leather'), C: item('minecraft:chest') },
	result: result(`${NS}:backpack`),
});
// Tier steps: the pack wrapped in 8 ingots, keeping everything (D15, D20)
const steps = [['andesite_backpack', 'backpack', item('create:andesite_alloy')],
	['copper_backpack', 'andesite_backpack', tag('c:ingots/copper')],
	['brass_backpack', 'copper_backpack', item('create:brass_ingot')]];
for (const [to, from, ingot] of steps)
	write(to, {
		type: `${NS}:backpack_tier`, category: 'equipment',
		pattern: ['III', 'IBI', 'III'],
		key: { I: ingot, B: item(`${NS}:${from}`) },
		result: result(`${NS}:${to}`),
	});
// Netherite at a smithing table (D21): vanilla smithing keeps the components
write('netherite_backpack', {
	type: 'minecraft:smithing_transform',
	template: item('minecraft:netherite_upgrade_smithing_template'),
	base: item(`${NS}:brass_backpack`),
	addition: tag('c:ingots/netherite'),
	result: result(`${NS}:netherite_backpack`),
});
// Dyeing: any tier, a new dye replacing the old (D48)
const DYES = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan', 'purple', 'blue',
	'brown', 'green', 'red', 'black'];
for (const dye of DYES)
	write('dye/' + dye, {
		type: `${NS}:backpack_dye`, category: 'equipment', group: `${NS}:backpack_dye`,
		ingredients: [tag(`${NS}:backpacks`), tag(`c:dyes/${dye}`)],
		result: { id: `${NS}:backpack`, count: 1, components: { [`${NS}:backpack_dye`]: dye } },
	});
// Upgrades (D52, D69, D85): the Upgrade Base and one module each
write('upgrade_base', {
	type: 'minecraft:crafting_shaped', category: 'misc',
	pattern: ['AAA', 'ALA', 'AAA'],
	key: { A: item('create:andesite_alloy'), L: item('minecraft:leather') },
	result: result(`${NS}:upgrade_base`, 2),
});
const base = item(`${NS}:upgrade_base`);
const shapeless = (id, ...rest) => write(id, {
	type: 'minecraft:crafting_shapeless', category: 'misc', ingredients: [base, ...rest], result: result(`${NS}:${id}`),
});
const times = (n, x) => Array(n).fill(x);
shapeless('crafting_upgrade', item('minecraft:crafting_table'));
shapeless('feeding_upgrade', item('create:andesite_funnel'), item('minecraft:golden_carrot'));
shapeless('magnet_upgrade', ...times(2, item('create:iron_sheet')), item('minecraft:redstone'));
shapeless('tool_holder_upgrade', item('create:brass_hand'), item('minecraft:leather'));
shapeless('water_tank_upgrade', item('create:fluid_tank'));
shapeless('lava_tank_upgrade', item('create:fluid_tank'), ...times(4, item('create:copper_sheet')));
shapeless('stack_upgrade_1', ...times(4, item('create:iron_sheet')), item('minecraft:chest'));
shapeless('refill_upgrade', item('create:chute'));
shapeless('deposit_upgrade', item('create:brass_funnel'));
shapeless('void_upgrade', item('minecraft:lava_bucket'), ...times(2, item('create:iron_sheet')));
shapeless('bedroll_upgrade', tag('minecraft:beds'));
shapeless('compacting_upgrade', item('create:mechanical_press'));
shapeless('led_light_upgrade', item(`${NS}:light_strip`));
// Stack II: Stack I through sequenced assembly (D52)
const part = `${NS}:incomplete_stack_upgrade_2`;
write('stack_upgrade_2', {
	type: 'create:sequenced_assembly',
	ingredient: item(`${NS}:stack_upgrade_1`),
	loops: 1,
	results: [{ id: `${NS}:stack_upgrade_2` }],
	sequence: [
		{ type: 'create:deploying', ingredients: [item(part), item('create:brass_sheet')], results: [{ id: part }] },
		{ type: 'create:deploying', ingredients: [item(part), item('create:precision_mechanism')], results: [{ id: part }] },
		{ type: 'create:pressing', ingredients: [item(part)], results: [{ id: part }] },
	],
	transitional_item: { id: part },
});
console.log('recipes written');
