package dev.servingsystem.block;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import vectorwing.farmersdelight.common.block.RotatedFeastBlock;

public final class MealBlock extends RotatedFeastBlock {
	public static final VoxelShape GLASS = Shapes.or(box(4.5, 1, 4.5, 11.5, 7, 11.5),
		box(5.5, 0, 5.5, 10.5, 9, 10.5), box(4.5, 9, 4.5, 11.5, 10, 11.5),
		box(1.5, 3.5, 7.5, 4.5, 8.5, 8.5));
	private final Supplier<Item> meal;
	public final int kind;

	public MealBlock(Properties properties, Supplier<Item> meal, int kind, VoxelShape shape) {
		super(properties, meal, true, new VoxelShape[]{shape, shape, shape, shape}, shape);
		this.meal = meal;
		this.kind = kind;
	}

	public int servings(BlockState state) {
		return state.getValue(getServingsProperty());
	}

	public BlockState withServings(BlockState state, int count) {
		return state.setValue(getServingsProperty(), count);
	}

	@Override
	protected InteractionResult takeServing(LevelAccessor level, BlockPos pos, BlockState state, Player player, InteractionHand hand) {
		if (level instanceof ServerLevel server) {
			int remaining = servings(state);
			if (remaining == 0) {
				server.destroyBlock(pos, true);
			} else if (server.setBlock(pos, withServings(state, remaining - 1), 3) && remaining == 1) {
				// Apply the original meal once. The empty container stays on the table.
				new ItemStack(meal.get()).finishUsingItem(server, player);
			}
		}
		return InteractionResult.SUCCESS;
	}
}
