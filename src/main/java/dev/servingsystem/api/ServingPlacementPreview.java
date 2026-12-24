package dev.servingsystem.api;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

/** Optional fields are nullable. Only an allowed preview has a usable finalState. */
public record ServingPlacementPreview(boolean supported, BlockPos placementPos, BlockState originalState,
		BlockState finalState, Direction facing, boolean allowed, UUID diningSlotId, Component message) {
	public static ServingPlacementPreview rejected(boolean supported, BlockPos pos, BlockState original, Component reason) {
		return new ServingPlacementPreview(supported, pos, original, null, null, false, null, reason);
	}
}
