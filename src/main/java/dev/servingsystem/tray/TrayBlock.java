package dev.servingsystem.tray;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.StateDefinition;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class TrayBlock extends Block implements EntityBlock {
	public final TrayLayout layout;
	private final VoxelShape shape, turned;

	public TrayBlock(Properties properties, TrayLayout layout) {
		super(properties);
		this.layout = layout;
		registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH));
		double w = (layout.columns * 5 + 1) / 2.0;
		double d = (layout.rows * 5 + 1) / 2.0;
		shape = box(8 - w, 0, 8 - d, 8 + w, 2, 8 + d);
		turned = box(8 - d, 0, 8 - w, 8 + d, 2, 8 + w);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(HORIZONTAL_FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction front = context instanceof TrayPlacement order
			? order.front : context.getHorizontalDirection().getOpposite();
		return defaultBlockState().setValue(HORIZONTAL_FACING, front);
	}

	public static int turns(BlockState state) {
		return switch (state.getValue(HORIZONTAL_FACING)) {
			case SOUTH -> 0;
			case WEST -> 1;
			case NORTH -> 2;
			case EAST -> 3;
			default -> throw new IllegalStateException("Vertical tray");
		};
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return turns(state) % 2 == 0 ? shape : turned;
	}

	@Override
	public TrayEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new TrayEntity(pos, state);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity owner, ItemStack stack) {
		super.setPlacedBy(level, pos, state, owner, stack);
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof TrayEntity tray) {
			tray.update(Trays.contents(stack));
		}
	}
}
