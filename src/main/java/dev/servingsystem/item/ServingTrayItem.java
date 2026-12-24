package dev.servingsystem.item;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;

public final class ServingTrayItem extends BlockItem {
	public ServingTrayItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public InteractionResult place(BlockPlaceContext context) {
		if (context.getPlayer() == null) return super.place(context);
		return ServingPlacementHandler.placeTray(context);
	}
}
