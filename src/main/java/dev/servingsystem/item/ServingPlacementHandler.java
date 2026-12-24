package dev.servingsystem.item;

import dev.servingsystem.api.*;
import dev.servingsystem.tray.TrayBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import static dev.servingsystem.api.ServingPlacementApi.*;
import static dev.servingsystem.api.ServingPlacementPreview.rejected;

public final class ServingPlacementHandler {
	private ServingPlacementHandler() {}

	// Copying a UseOnContext retains its exact hit, including replaceable blocks.
	private static final class Hit extends BlockPlaceContext {
		Hit(BlockPlaceContext context) { super(context); }
		BlockHitResult hit() { return getHitResult(); }
	}

	public static ServingPlacementPreview preview(Player player, InteractionHand hand, BlockHitResult hit) {
		ItemStack stack = player.getItemInHand(hand);
		if (!isSupportedServingItem(stack)) return rejected(false, null, null, null);
		var context = new BlockPlaceContext(player, hand, stack.copy(), hit);
		// Trays.use handles loading or unloading before the placement callback.
		var clicked = player.level().getBlockState(hit.getBlockPos());
		if (clicked.getBlock() instanceof TrayBlock ||
				(stack.getItem() instanceof ServingTrayItem && isServingBlock(clicked))) {
			return rejected(true, context.getClickedPos(), null, null);
		}
		return evaluate(context, hit);
	}

	private static ServingPlacementPreview evaluate(BlockPlaceContext context, BlockHitResult hit) {
		Player player = context.getPlayer();
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos().immutable();
		ItemStack stack = context.getItemInHand();
		if (player == null || player.isSpectator() || !context.canPlace() || !level.isInWorldBounds(pos)
				|| !level.getWorldBorder().isWithinBounds(pos) || !level.mayInteract(player, pos)
				|| !player.isWithinBlockInteractionRange(hit.getBlockPos(), 1.0)
				|| !player.mayUseItemAt(pos, hit.getDirection(), stack)) {
			return rejected(true, pos, null, null);
		}
		BlockState original = originalState(context);
		if (original == null) return rejected(true, pos, null, null);
		var decision = resolve(new ServingPlacementContext(level, player, context.getHand(), stack, hit, pos, original));
		if (decision.status() == ServingPlacementStatus.DENY) return rejected(true, pos, original, decision.message());
		var state = orient(original, decision.facing());
		if (!state.canSurvive(level, pos) || !level.isUnobstructed(state, pos, CollisionContext.of(player))) {
			return rejected(true, pos, original, null);
		}
		return new ServingPlacementPreview(true, pos, original, state, front(state), true, decision.diningSlotId(), null);
	}

	public static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		var stack = player.getItemInHand(hand);
		// Let normal block interactions run before a tray's BlockItem.place.
		if (player.isSpectator() || !isSupportedServingItem(stack) || stack.getItem() instanceof ServingTrayItem)
			return InteractionResult.PASS;
		var context = new BlockPlaceContext(player, hand, stack, hit);
		if (!context.canPlace()) return InteractionResult.PASS;
		return place(context, hit);
	}

	static InteractionResult placeTray(BlockPlaceContext context) {
		return place(context, new Hit(context).hit());
	}

	private static InteractionResult place(BlockPlaceContext context, BlockHitResult hit) {
		// SUCCESS forwards the vanilla interaction packet. Only the server writes or consumes.
		if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
		Player player = context.getPlayer();
		ItemStack stack = context.getItemInHand();
		if (player == null || player.getItemInHand(context.getHand()) != stack) return InteractionResult.FAIL;
		var plan = evaluate(context, hit);
		if (!plan.allowed()) {
			if (plan.message() != null) player.sendOverlayMessage(plan.message());
			return InteractionResult.FAIL;
		}
		var before = stack.copy();
		var pos = plan.placementPos();
		if (!level.setBlock(pos, plan.finalState(), 3)) return InteractionResult.FAIL;
		var state = level.getBlockState(pos);
		if (!state.is(plan.finalState().getBlock())) return InteractionResult.FAIL;
		state.getBlock().setPlacedBy(level, pos, state, player, stack);
		var sounds = state.getSounds(level);
		sounds.placeSound().ifPresent(sound -> level.playSound(null, pos, sound, SoundSource.BLOCKS,
			(sounds.volume() + 1.0F) / 2.0F, sounds.pitch() * 0.8F));
		level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(player, state));
		stack.consume(1, player);
		ServingPlacementEvents.AFTER_PLACE.invoker().afterPlace(level, player, pos, state, before, plan.diningSlotId());
		return InteractionResult.SUCCESS;
	}
}
