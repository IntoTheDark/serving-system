package dev.servingsystem.mixin;

import dev.servingsystem.api.ServingPlacementApi;
import dev.servingsystem.api.ServingPlacementEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
abstract class ServingRemovalMixin {
	@Inject(method = "setBlockState", at = @At("RETURN"))
	private void servingSystem$removed(BlockPos pos, BlockState next, int flags, CallbackInfoReturnable<BlockState> result) {
		BlockState previous = result.getReturnValue();
		if (previous == null || previous.is(next.getBlock()) || !ServingPlacementApi.isServingBlock(previous)) return;
		if (((LevelChunk) (Object) this).getLevel() instanceof ServerLevel server) {
			ServingPlacementEvents.AFTER_REMOVE.invoker().afterRemove(server, pos.immutable(), previous);
		}
	}
}
