package dev.servingsystem.block;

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
import net.minecraft.world.level.block.state.BlockState;
import vectorwing.farmersdelight.common.block.RotatedFeastBlock;
import vectorwing.farmersdelight.common.registry.ModItems;

public final class FriedRiceBowlBlock extends RotatedFeastBlock {
	public FriedRiceBowlBlock(Properties properties) {
		super(properties, ModItems.FRIED_RICE::get, true, BowlGeometry.FOOD, BowlGeometry.BOWL);
	}

	public int servings(BlockState state) {
		return state.getValue(getServingsProperty());
	}

	public BlockState withServings(BlockState state, int count) {
		return state.setValue(getServingsProperty(), count);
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
