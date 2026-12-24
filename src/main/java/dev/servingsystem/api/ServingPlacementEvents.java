package dev.servingsystem.api;

import java.util.UUID;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public final class ServingPlacementEvents {
	private ServingPlacementEvents() {}

	@FunctionalInterface
	public interface AfterPlace {
		void afterPlace(ServerLevel level, Player player, BlockPos pos, BlockState state, ItemStack before, UUID diningSlotId);
	}

	@FunctionalInterface
	public interface AfterRemove {
		void afterRemove(ServerLevel level, BlockPos pos, BlockState previous);
	}

	public static final Event<AfterPlace> AFTER_PLACE = EventFactory.createArrayBacked(AfterPlace.class,
		listeners -> (level, player, pos, state, before, slot) -> {
			for (var listener : listeners) listener.afterPlace(level, player, pos, state, before.copy(), slot);
		});

	public static final Event<AfterRemove> AFTER_REMOVE = EventFactory.createArrayBacked(AfterRemove.class,
		listeners -> (level, pos, previous) -> {
			for (var listener : listeners) listener.afterRemove(level, pos, previous);
		});
}
