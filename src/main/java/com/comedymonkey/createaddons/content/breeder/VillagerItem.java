package com.comedymonkey.createaddons.content.breeder;

import java.util.List;
import java.util.Locale;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.registry.ModDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * A Baby Villager (from a Villager Breeder) or a jobless adult Villager, as an item (villager breeder spec D15, D19). It
 * keeps only its villager type, the biome look, which shows in its tooltip; it never ages as an item (D44). Used on a
 * block by a player, like a spawn egg, it lets out a fresh villager of that type there (D27, D28): a newborn, or a
 * jobless adult that finds its own workstation. Deployers and Dispensers do nothing with it (D43).
 */
public class VillagerItem extends Item {
	/** Vanilla's age for a newborn (AgeableMob's baby start age): grown up in twenty minutes. */
	public static final int NEWBORN_AGE = -24000;
	/** The types with their own look, in the order the item models' {@code villager_type} property numbers them. */
	public static final List<String> TYPES = List.of("plains", "desert", "jungle", "savanna", "snow", "swamp", "taiga");

	private final boolean baby;

	public VillagerItem(Properties properties, boolean baby) {
		super(properties);
		this.baby = baby;
	}

	public boolean isBaby() {
		return baby;
	}

	/**
	 * From common setup: a Dispenser does nothing with these items (D43). It keeps the item and clicks, as it does when
	 * it can't fire, rather than throwing it out as it would anything without a behaviour of its own.
	 */
	public static void registerDispensing() {
		for (var item : List.of(com.comedymonkey.createaddons.registry.ModItems.BABY_VILLAGER,
				com.comedymonkey.createaddons.registry.ModItems.VILLAGER))
			net.minecraft.world.level.block.DispenserBlock.registerBehavior(item.get(), (source, stack) -> {
				source.level().levelEvent(net.minecraft.world.level.block.LevelEvent.SOUND_DISPENSER_FAIL, source.pos(), 0);
				return stack;
			});
	}

	/** This item holding a villager of {@code type}. */
	public static ItemStack of(Item item, VillagerType type) {
		ItemStack stack = new ItemStack(item);
		stack.set(ModDataComponents.VILLAGER_TYPE.get(), BuiltInRegistries.VILLAGER_TYPE.getKey(type));
		return stack;
	}

	/** Its villager type; Plains if it has none or one that isn't registered. */
	public static VillagerType typeOf(ItemStack stack) {
		ResourceLocation id = stack.get(ModDataComponents.VILLAGER_TYPE.get());
		if (id == null)
			return VillagerType.PLAINS;
		VillagerType type = BuiltInRegistries.VILLAGER_TYPE.get(id);
		return type == null ? VillagerType.PLAINS : type;
	}

	/** Which of the seven looks it's drawn with (0 Plains, for any other type too). */
	public static int lookIndex(ItemStack stack) {
		ResourceLocation id = stack.get(ModDataComponents.VILLAGER_TYPE.get());
		if (id == null || !id.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE))
			return 0;
		for (int i = 0; i < TYPES.size(); i++)
			if (TYPES.get(i).equals(id.getPath()))
				return i;
		return 0;
	}

	/** "Taiga", or a modded type's name made from its id. */
	public static Component typeName(VillagerType type) {
		ResourceLocation id = BuiltInRegistries.VILLAGER_TYPE.getKey(type);
		String path = id.getPath();
		String fallback = path.isEmpty() ? path : path.substring(0, 1).toUpperCase(Locale.ROOT) + path.substring(1).replace('_', ' ');
		return Component.translatableWithFallback(ComedyMonkeysCreateAddons.MOD_ID + ".villager_type." + id.getNamespace() + "." + path, fallback);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		tooltip.add(typeName(typeOf(stack)).copy().withStyle(ChatFormatting.GRAY));
	}

	/** Lets a fresh villager of its type out onto the clicked block, for a player only (D43). */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		// Deployers (and any other machine's fake player) and Dispensers do nothing with it
		if (player == null || player instanceof FakePlayer)
			return InteractionResult.PASS;
		Level level = context.getLevel();
		if (!(level instanceof ServerLevel server))
			return InteractionResult.SUCCESS;
		Villager villager = EntityType.VILLAGER.create(server);
		if (villager == null)
			return InteractionResult.FAIL;
		// Fresh: no job, trades, XP, gossip or name; only the type comes with it (D28)
		villager.setVillagerData(villager.getVillagerData().setType(typeOf(context.getItemInHand()))
			.setProfession(VillagerProfession.NONE).setLevel(1));
		if (baby)
			villager.setAge(NEWBORN_AGE);
		else
			villager.setAge(Math.max(0, context.getItemInHand().getOrDefault(
				com.comedymonkey.createaddons.registry.ModDataComponents.BREEDING_WAIT.get(), 0)));
		BlockPos clicked = context.getClickedPos();
		// as a spawn egg: into the clicked block if it's open (grass, snow layers), else in front of the face
		BlockPos at = level.getBlockState(clicked).getCollisionShape(level, clicked).isEmpty() ? clicked
			: clicked.relative(context.getClickedFace());
		villager.moveTo(Vec3.atBottomCenterOf(at), player.getYRot() + 180, 0);
		villager.yHeadRot = villager.yBodyRot = villager.getYRot();
		server.addFreshEntity(villager);
		level.gameEvent(player, GameEvent.ENTITY_PLACE, at);
		if (!player.getAbilities().instabuild)
			context.getItemInHand().shrink(1);
		return InteractionResult.CONSUME;
	}
}
