package dev.servingsystem.tray;

import static dev.servingsystem.ServingSystemMod.FRIED_RICE_BOWL;
import static dev.servingsystem.ServingSystemMod.id;

import dev.servingsystem.api.ServingPlacementApi;
import dev.servingsystem.item.ServingTrayItem;
import java.util.Locale;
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

	public static void register() {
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

	public static int contents(ItemStack stack) {
		return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getIntOr(KEY, 0);
	}

	private static void write(ItemStack stack, int data) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(KEY, data));
	}

	private static InteractionResult use(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		if (player.isSpectator()) return InteractionResult.PASS;
		var pos = hit.getBlockPos();
		var state = level.getBlockState(pos);
		var stack = player.getItemInHand(hand);
		if (state.is(FRIED_RICE_BOWL) && stack.getItem() instanceof BlockItem item
				&& item.getBlock() instanceof TrayBlock held) {
			int data = contents(stack);
			int slot = held.layout.firstEmpty(data);
			if (slot < 0 || !player.getAbilities().mayBuild) return InteractionResult.FAIL;
			if (!level.isClientSide() && level.removeBlock(pos, false)) {
				write(stack, held.layout.put(data, slot, FRIED_RICE_BOWL.servings(state)));
			}
			return InteractionResult.SUCCESS;
		}
		if (!(state.getBlock() instanceof TrayBlock block)) return InteractionResult.PASS;
		if (!(level.getBlockEntity(pos) instanceof TrayEntity tray) || !player.getAbilities().mayBuild) {
			return InteractionResult.FAIL;
		}
		int data = tray.getRenderData();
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
			if (!level.isClientSide()) {
				tray.update(block.layout.put(data, slot, -1));
				player.setItemInHand(hand, dish(current));
			}
			return InteractionResult.SUCCESS;
		}
		int incoming = servings(stack);
		if (incoming < 0 || current >= 0) return InteractionResult.FAIL;
		if (!level.isClientSide()) {
			tray.update(block.layout.put(data, slot, incoming));
			stack.consume(1, player);
		}
		return InteractionResult.SUCCESS;
	}
}
