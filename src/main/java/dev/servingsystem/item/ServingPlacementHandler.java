package dev.servingsystem.item;

import dev.servingsystem.ServingSystemMod;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import vectorwing.farmersdelight.common.registry.ModItems;

public final class ServingPlacementHandler {
	private ServingPlacementHandler() {
	}

	public static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hitResult) {
		ItemStack stack = player.getItemInHand(hand);
		if (!stack.is(ModItems.FRIED_RICE.get())) {
			return InteractionResult.PASS;
		}

		BlockPlaceContext context = new BlockPlaceContext(player, hand, stack, hitResult);
		if (!context.canPlace()) {
			return InteractionResult.PASS;
		}

		BlockPos pos = context.getClickedPos();
		BlockState state = ServingSystemMod.FRIED_RICE_BOWL.getStateForPlacement(context);
		if (state == null || !state.canSurvive(level, pos)) {
			return InteractionResult.FAIL;
		}
		if (!level.setBlock(pos, state, 3)) {
			return InteractionResult.FAIL;
		}

		state = level.getBlockState(pos);
		state.getBlock().setPlacedBy(level, pos, state, player, stack);
		BlockSoundSet sounds = state.getSounds(level);
		sounds.placeSound().ifPresent(sound -> level.playSound(
			player,
			pos,
			sound,
			SoundSource.BLOCKS,
			(sounds.volume() + 1.0F) / 2.0F,
			sounds.pitch() * 0.8F
		));
		level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(player, state));
		stack.consume(1, player);
		return InteractionResult.SUCCESS;
	}
}
