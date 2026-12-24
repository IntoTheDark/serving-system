package example;

import dev.servingsystem.api.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

public final class RestaurantBridge {
	private record Position(ResourceKey<Level> dimension, BlockPos pos) {}
	// Example only. Replace this fixed table with your own read-only lookup.
	private static final Position TABLE = new Position(Level.OVERWORLD, new BlockPos(10, 65, 20));
	private static final UUID SLOT = UUID.fromString("ea824875-a825-48e0-95ce-4185b6354642");
	private static final Map<Position, UUID> occupied = new HashMap<>();

	public static void install() {
		ServingPlacementApi.register(Identifier.fromNamespaceAndPath("example", "table"), 100, context -> {
			var key = new Position(context.level().dimension(), context.placementPos());
			if (!TABLE.equals(key)) return ServingPlacementDecision.pass();
			if (context.player().isShiftKeyDown())
				return ServingPlacementDecision.deny(Component.literal("示例餐位禁止潜行上菜"));
			return ServingPlacementDecision.allow(Direction.SOUTH, SLOT);
		});
		ServingPlacementEvents.AFTER_PLACE.register((level, player, pos, state, before, slot) -> {
			if (SLOT.equals(slot)) occupied.put(new Position(level.dimension(), pos), slot);
		});
		ServingPlacementEvents.AFTER_REMOVE.register((level, pos, previous) ->
			occupied.remove(new Position(level.dimension(), pos)));
	}

	// Call from a client tick with the current vanilla block hit.
	public static Optional<ServingPlacementPreview> preview(Player player, InteractionHand hand, BlockHitResult hit) {
		var result = ServingPlacementApi.getPlacementPreview(player, hand, hit);
		if (!result.supported() || !result.allowed()) return Optional.empty();
		// Render result.finalState() at result.placementPos(), without applying another rotation.
		return Optional.of(result);
	}
}
