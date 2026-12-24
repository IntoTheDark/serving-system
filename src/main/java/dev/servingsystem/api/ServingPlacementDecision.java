package dev.servingsystem.api;

import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import static dev.servingsystem.api.ServingPlacementStatus.*;

public record ServingPlacementDecision(ServingPlacementStatus status, Direction facing,
		UUID diningSlotId, Component message) {
	private static final ServingPlacementDecision PASS_VALUE = new ServingPlacementDecision(PASS, null, null, null);

	public ServingPlacementDecision {
		Objects.requireNonNull(status);
		if (facing != null && facing.getAxis() == Direction.Axis.Y) throw new IllegalArgumentException("Horizontal facing required");
		if (status != ALLOW && (facing != null || diningSlotId != null)) throw new IllegalArgumentException("Expected ALLOW");
		if (status != DENY && message != null) throw new IllegalArgumentException("Expected DENY");
	}

	public static ServingPlacementDecision pass() { return PASS_VALUE; }
	public static ServingPlacementDecision allow() { return allow(null); }
	public static ServingPlacementDecision allow(Direction facing) { return allow(facing, null); }
	public static ServingPlacementDecision allow(Direction facing, UUID diningSlotId) {
		return new ServingPlacementDecision(ALLOW, facing, diningSlotId, null);
	}
	public static ServingPlacementDecision deny(Component message) {
		return new ServingPlacementDecision(DENY, null, null, message);
	}
}
