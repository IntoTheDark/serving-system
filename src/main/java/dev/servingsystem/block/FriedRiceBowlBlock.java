package dev.servingsystem.block;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import vectorwing.farmersdelight.common.block.RotatedFeastBlock;
import vectorwing.farmersdelight.common.registry.ModItems;

public final class FriedRiceBowlBlock extends RotatedFeastBlock {
	private static final VoxelShape BOWL_SHAPE = join(
		Block.box(2, 0, 2, 14, 1, 14),
		Block.box(2, 1, 1, 14, 5, 2),
		Block.box(2, 1, 14, 14, 5, 15),
		Block.box(1, 1, 2, 2, 5, 14),
		Block.box(14, 1, 2, 15, 5, 14)
	);
	private static final VoxelShape RICE_BASE = Block.box(3, 1, 3, 13, 2, 13);
	private static final VoxelShape NORTHWEST = Block.box(4, 2, 4, 8, 4, 8);
	private static final VoxelShape NORTHEAST = Block.box(8, 2, 4, 12, 4, 8);
	private static final VoxelShape SOUTHWEST = Block.box(4, 2, 8, 8, 4, 12);
	private static final VoxelShape SOUTHEAST = Block.box(8, 2, 8, 12, 4, 12);
	private static final VoxelShape CENTER = join(
		Block.box(6, 4, 6, 10, 5, 10),
		Block.box(6, 5, 6, 7, 6, 7),
		Block.box(9, 5, 6, 10, 6, 7),
		Block.box(6, 5, 9, 7, 6, 10),
		Block.box(9, 5, 9, 10, 6, 10)
	);
	private static final VoxelShape[] SHAPES = {
		RICE_BASE,
		join(RICE_BASE, NORTHWEST, SOUTHEAST),
		join(RICE_BASE, NORTHWEST, NORTHEAST, SOUTHWEST, SOUTHEAST),
		join(RICE_BASE, NORTHWEST, NORTHEAST, SOUTHWEST, SOUTHEAST, CENTER)
	};

	public FriedRiceBowlBlock(Properties properties) {
		super(properties, ModItems.FRIED_RICE::get, true, SHAPES, BOWL_SHAPE);
	}

	public int servings(BlockState state) {
		return state.getValue(getServingsProperty());
	}

	public BlockState withServings(BlockState state, int count) {
		return state.setValue(getServingsProperty(), count);
	}

	private static VoxelShape join(VoxelShape... shapes) {
		return Arrays.stream(shapes).reduce((first, second) -> Shapes.join(first, second, BooleanOp.OR)).orElseThrow();
	}

	@Override
	protected InteractionResult takeServing(LevelAccessor level, BlockPos pos, BlockState state, Player player, InteractionHand hand) {
		int servings = state.getValue(getServingsProperty());
		if (servings == 0) {
			SoundEvents.WOOD.breakSound().ifPresent(sound -> level.playSound(null, pos, sound, SoundSource.PLAYERS, 0.8F, 0.8F));
			level.destroyBlock(pos, true);
			return InteractionResult.SUCCESS;
		}

		ItemStack serving = getServingItem(state);
		FoodProperties food = serving.get(DataComponents.FOOD);
		Consumable consumable = serving.get(DataComponents.CONSUMABLE);
		if (food == null || !player.canEat(food.canAlwaysEat())) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}

		level.setBlock(pos, state.setValue(getServingsProperty(), servings - 1), 3);
		if (level instanceof ServerLevel serverLevel) {
			int nutrition = Math.round(food.nutrition() * servings / 4.0F) - Math.round(food.nutrition() * (servings - 1) / 4.0F);
			float saturation = food.saturation() * servings / 4.0F - food.saturation() * (servings - 1) / 4.0F;
			FoodProperties portion = new FoodProperties(nutrition, saturation, food.canAlwaysEat());
			if (consumable == null) {
				player.getFoodData().eat(portion);
			} else {
				ItemStack bite = serving.copy();
				bite.set(DataComponents.FOOD, portion);
				consumable.onConsume(serverLevel, player, bite);
			}
		}
		return InteractionResult.SUCCESS;
	}
}
