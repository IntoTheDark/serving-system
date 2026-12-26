package dev.servingsystem.tray;

import static dev.servingsystem.ServingSystemMod.FRIED_RICE_BOWL;
import static dev.servingsystem.ServingSystemMod.id;

import dev.servingsystem.api.ServingPlacementApi;
import dev.servingsystem.item.ServingTrayItem;
import java.util.Locale;
import dev.servingsystem.block.MealBlock;
import java.util.function.Supplier;
import net.minecraft.world.level.block.state.BlockState;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.BlockHitResult;
import vectorwing.farmersdelight.common.registry.ModItems;

public final class Trays {
	static final String KEY = "serving_slots";
	static BlockEntityType<TrayEntity> TYPE;
	private static final Item[] PARTIAL = new Item[3];

	private static final MealBlock[] MEALS = new MealBlock[64];
	private static final Item[][] PORTIONS = new Item[64][5];

	static void registerMeal(int kind, String name, Supplier<Item> meal, String container, double height) {
		boolean glass = container.equals("bottle");
		int inset = container.equals("plate") ? 1 : 4;
		var shape = glass ? MealBlock.GLASS : net.minecraft.world.phys.shapes.Shapes.box(
			inset / 16.0, 0, inset / 16.0, 1 - inset / 16.0, height / 16.0, 1 - inset / 16.0);
		var key = ResourceKey.create(Registries.BLOCK, id(name + "_" + container));
		var block = new MealBlock(BlockBehaviour.Properties.of().noOcclusion()
			.strength(0.4F).sound(glass ? BlockSoundSets.GLASS : BlockSoundSets.WOOD).setId(key), meal, kind, shape);
		MEALS[kind] = Registry.register(BuiltInRegistries.BLOCK, key, block);
		PORTIONS[kind][0] = glass ? Items.GLASS_BOTTLE : Items.BOWL;
		PORTIONS[kind][4] = meal.get();
		for (int i = 1; i <= 4; i++) {
			if (i < 4) {
				var itemId = id(name + "_portion_" + i);
				PORTIONS[kind][i] = Registry.register(BuiltInRegistries.ITEM, itemId,
					new Item(new Item.Properties().stacksTo(1).setId(ResourceKey.create(Registries.ITEM, itemId))));
			}
			int count = i;
			ServingPlacementApi.registerItem(PORTIONS[kind][i], block, 0,
				(context, state) -> block.withServings(state, count));
		}
	}

	public static BlockState displayState(int kind, int servings) {
		if (kind >= MealCatalog.WIDTH.length) return null;
		if (kind == 0) return FRIED_RICE_BOWL.withServings(FRIED_RICE_BOWL.defaultBlockState(), servings);
		var block = MEALS[kind];
		return block.withServings(block.defaultBlockState(), servings);
	}

	public static void register() {
		MealCatalog.register();
		TrayBlock[] blocks = new TrayBlock[TrayLayout.values().length];
		for (TrayLayout layout : TrayLayout.values()) {
			var name = id(layout.name().toLowerCase(Locale.ROOT) + "_tray");
			var key = ResourceKey.create(Registries.BLOCK, name);
			TrayBlock block = new TrayBlock(BlockBehaviour.Properties.of().noOcclusion()
				.strength(0.5F).sound(BlockSoundSets.WOOD).setId(key), layout);
			blocks[layout.ordinal()] = block;
			Registry.register(BuiltInRegistries.BLOCK, key, block);
			var properties = new Item.Properties().stacksTo(1).setId(ResourceKey.create(Registries.ITEM, name));
			var item = Registry.register(BuiltInRegistries.ITEM, name, new ServingTrayItem(block, properties));
			ServingPlacementApi.registerItem(item, block, 0);
		}
		TYPE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("tray"),
			FabricBlockEntityTypeBuilder.create(TrayEntity::new, blocks).build());

		// Partial bowls must not be edible as a full Farmer's Delight meal.
		for (int i = 0; i < PARTIAL.length; i++) {
			var name = id("rice_portion_" + (i + 1));
			var properties = new Item.Properties().stacksTo(1).setId(ResourceKey.create(Registries.ITEM, name));
			PARTIAL[i] = Registry.register(BuiltInRegistries.ITEM, name, new Item(properties));
			registerRice(PARTIAL[i], i + 1);
		}
		registerRice(ModItems.FRIED_RICE.get(), 4);
		UseBlockCallback.EVENT.register(Trays::use);
	}

	private static void registerRice(Item item, int servings) {
		ServingPlacementApi.registerItem(item, FRIED_RICE_BOWL, 0,
			(context, state) -> FRIED_RICE_BOWL.withServings(state, servings));
	}

	public static int servings(ItemStack stack) {
		if (stack.is(ModItems.FRIED_RICE.get())) return 4;
		if (stack.is(Items.BOWL)) return 0;
		for (int i = 0; i < PARTIAL.length; i++) {
			if (stack.is(PARTIAL[i])) return i + 1;
		}
		return -1;
	}

	private static ItemStack dish(int servings) {
		return switch (servings) {
			case 0 -> new ItemStack(Items.BOWL);
			case 4 -> new ItemStack(ModItems.FRIED_RICE.get());
			default -> new ItemStack(PARTIAL[servings - 1]);
		};
	}

	public static long contents(ItemStack stack) {
		return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getLongOr(KEY, 0);
	}

	private static void write(ItemStack stack, long data) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putLong(KEY, data));
	}

	private static InteractionResult use(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		if (player.isSpectator()) return InteractionResult.PASS;
		var pos = hit.getBlockPos();
		var state = level.getBlockState(pos);
		var stack = player.getItemInHand(hand);
		MealBlock meal = state.getBlock() instanceof MealBlock bottle ? bottle : null;
		if ((state.is(FRIED_RICE_BOWL) || meal != null) && stack.getItem() instanceof BlockItem item
				&& item.getBlock() instanceof TrayBlock held) {
			long data = contents(stack);
			int slot = held.layout.firstEmpty(data);
			if (slot < 0 || !player.getAbilities().mayBuild) return InteractionResult.FAIL;
			if (!level.isClientSide() && level.removeBlock(pos, false)) {
				write(stack, held.layout.put(data, slot,
					meal == null ? FRIED_RICE_BOWL.servings(state) : meal.servings(state),
					meal == null ? 0 : meal.kind));
			}
			return InteractionResult.SUCCESS;
		}
		if (!(state.getBlock() instanceof TrayBlock block)) return InteractionResult.PASS;
		if (!(level.getBlockEntity(pos) instanceof TrayEntity tray) || !player.getAbilities().mayBuild) {
			return InteractionResult.FAIL;
		}
		long data = tray.getRenderData();
		if (stack.isEmpty() && player.isShiftKeyDown()) {
			if (!level.isClientSide() && level.removeBlock(pos, false)) {
				ItemStack whole = new ItemStack(block);
				write(whole, data);
				player.setItemInHand(hand, whole);
			}
			return InteractionResult.SUCCESS;
		}
		var point = hit.getLocation();
		int slot = block.layout.hit((point.x() - pos.getX()) * 16, (point.z() - pos.getZ()) * 16, TrayBlock.turns(state));
		if (slot < 0) return InteractionResult.FAIL;
		int current = block.layout.get(data, slot);
		if (stack.isEmpty() && current >= 0) {
			if (block.layout.kind(data, slot) >= MealCatalog.WIDTH.length) return InteractionResult.FAIL;
			if (!level.isClientSide()) {
				tray.update(block.layout.put(data, slot, -1));
				int kind = block.layout.kind(data, slot);
				player.setItemInHand(hand, kind == 0 ? dish(current) : new ItemStack(PORTIONS[kind][current]));
			}
			return InteractionResult.SUCCESS;
		}
		int incoming = servings(stack);
		int kind = 0;
		for (int k = 1; k < MealCatalog.WIDTH.length && incoming < 0; k++) {
			for (int count = 1; count <= 4; count++) {
				if (stack.is(PORTIONS[k][count])) {
					kind = k;
					incoming = count;
					break;
				}
			}
		}
		if (incoming < 0 || current >= 0) return InteractionResult.FAIL;
		if (!level.isClientSide()) {
			tray.update(block.layout.put(data, slot, incoming, kind));
			stack.consume(1, player);
		}
		return InteractionResult.SUCCESS;
	}
}
