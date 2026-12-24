package dev.servingsystem.api;

/** Must be pure, fast and safe for repeated preview queries. */
@FunctionalInterface
public interface ServingPlacementProvider {
	ServingPlacementDecision resolve(ServingPlacementContext context);
}
