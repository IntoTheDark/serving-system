package dev.servingsystem.api;

import dev.servingsystem.item.ServingPlacementHandler;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

public final class ServingPlacementApi {
	private ServingPlacementApi() {}

	private record Rule(Identifier id, int priority, ServingPlacementProvider provider) {}
	private record Dish(Block block, BiFunction<BlockPlaceContext, BlockState, BlockState> prepare) {}
	private static volatile List<Rule> rules = List.of();
	private static final Map<Item, Dish> items = new ConcurrentHashMap<>();
	private static final Map<Block, Integer> offsets = new ConcurrentHashMap<>();

	/** Higher priority runs first, then ascending namespace:path. */
	public static synchronized void register(Identifier id, int priority, ServingPlacementProvider provider) {
		Objects.requireNonNull(id);
		if (rules.stream().anyMatch(r -> r.id.equals(id))) throw new IllegalArgumentException("Duplicate provider " + id);
		var next = new ArrayList<>(rules);
		next.add(new Rule(id, priority, Objects.requireNonNull(provider)));
		next.sort(Comparator.comparingInt(Rule::priority).reversed().thenComparing(r -> r.id.toString()));
		rules = List.copyOf(next);
	}

	public static synchronized boolean unregister(Identifier id) {
		int size = rules.size();
		rules = rules.stream().filter(r -> !r.id.equals(id)).toList();
		return rules.size() != size;
	}

	public static ServingPlacementDecision resolve(ServingPlacementContext context) {
		for (Rule rule : rules) {
			var decision = Objects.requireNonNull(rule.provider.resolve(context.snapshot()), rule.id.toString());
			if (decision.status() != ServingPlacementStatus.PASS) return decision;
		}
		return ServingPlacementDecision.pass();
	}

	public static void registerItem(Item item, Block block, int offsetDegrees) {
		registerItem(item, block, offsetDegrees, (context, state) -> state);
	}

	/** prepare restores item-specific properties before providers see the state. */
	public static synchronized void registerItem(Item item, Block block, int offsetDegrees,
			BiFunction<BlockPlaceContext, BlockState, BlockState> prepare) {
		Objects.requireNonNull(prepare);
		if (items.containsKey(item)) throw new IllegalArgumentException("Duplicate serving item");
		if (offsetDegrees < 0 || offsetDegrees > 270 || offsetDegrees % 90 != 0)
			throw new IllegalArgumentException("Expected 0, 90, 180 or 270");
		Integer previous = offsets.putIfAbsent(block, offsetDegrees);
		if (previous != null && previous != offsetDegrees) throw new IllegalArgumentException("Inconsistent block offset");
		items.put(item, new Dish(block, prepare));
	}

	public static boolean isSupportedServingItem(ItemStack stack) {
		return !stack.isEmpty() && items.containsKey(stack.getItem());
	}

	public static boolean isServingBlock(BlockState state) {
		return state != null && offsets.containsKey(state.getBlock());
	}

	public static Optional<BlockState> getServingBlockState(ServingPlacementContext context) {
		return Optional.of(context.level().getBlockState(context.placementPos())).filter(ServingPlacementApi::isServingBlock);
	}

	public static BlockState originalState(BlockPlaceContext context) {
		var dish = items.get(context.getItemInHand().getItem());
		if (dish == null) return null;
		var state = dish.block.getStateForPlacement(context);
		if (state == null) return null;
		state = dish.prepare.apply(context, state);
		return state != null && state.is(dish.block) ? state : null;
	}

	public static ServingPlacementPreview getPlacementPreview(Player player, InteractionHand hand, BlockHitResult hit) {
		return ServingPlacementHandler.preview(player, hand, hit);
	}

	private static Direction rotate(Direction direction, int degrees) {
		return switch (Math.floorMod(degrees, 360)) {
			case 90 -> direction.getClockWise();
			case 180 -> direction.getOpposite();
			case 270 -> direction.getCounterClockWise();
			default -> direction;
		};
	}

	/** Offset describes the visual front clockwise from the stored facing. */
	public static BlockState orient(BlockState state, Direction front) {
		if (front == null || front.getAxis() == Direction.Axis.Y || !state.hasProperty(HORIZONTAL_FACING)) return state;
		return state.setValue(HORIZONTAL_FACING, rotate(front, -offsets.getOrDefault(state.getBlock(), 0)));
	}

	public static Direction front(BlockState state) {
		return state.hasProperty(HORIZONTAL_FACING)
			? rotate(state.getValue(HORIZONTAL_FACING), offsets.getOrDefault(state.getBlock(), 0)) : null;
	}
}
