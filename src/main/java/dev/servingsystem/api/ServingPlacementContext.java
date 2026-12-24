package dev.servingsystem.api;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Borrowed world and player are read-only. Each provider receives a detached stack. */
public record ServingPlacementContext(Level level, Player player, InteractionHand hand, ItemStack stack,
		BlockHitResult hitResult, BlockPos placementPos, BlockState originalState) {
	ServingPlacementContext snapshot() {
		return new ServingPlacementContext(level, player, hand, stack.copy(), hitResult, placementPos.immutable(), originalState);
	}
}
