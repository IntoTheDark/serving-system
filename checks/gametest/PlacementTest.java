package checks;

import dev.servingsystem.api.*;
import dev.servingsystem.item.ServingPlacementHandler;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import vectorwing.farmersdelight.common.registry.ModItems;
import java.util.UUID;
import static dev.servingsystem.ServingSystemMod.*;
import static dev.servingsystem.api.ServingPlacementApi.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

public class PlacementTest {
	@GameTest
	public void placement(GameTestHelper test) {
		var level = test.getLevel();
		var table = test.absolutePos(new BlockPos(1, 1, 1));
		var pos = table.above();
		level.setBlock(table, Blocks.STONE.defaultBlockState(), 3);
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		player.setPos(table.getX() + 0.5, table.getY() + 1, table.getZ() + 2.5);
		var hand = InteractionHand.MAIN_HAND;
		var hit = new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, table, false);
		var slot = UUID.randomUUID();
		var defaultRice = new ItemStack(ModItems.FRIED_RICE.get());
		player.setItemInHand(hand, defaultRice);
		var defaultPlan = getPlacementPreview(player, hand, hit);
		ServingPlacementHandler.onUseBlock(player, level, hand, hit);
		test.assertTrue(defaultRice.isEmpty() && defaultPlan.originalState() == level.getBlockState(pos)
			&& defaultPlan.facing() == player.getDirection().getOpposite(), "standalone placement");
		level.removeBlock(pos, false);
		int[] events = {0, 0};
		ServingPlacementEvents.AFTER_PLACE.register((world, who, at, state, before, uuid) -> {
			if (who == player && pos.equals(at)) {
				test.assertTrue(!before.isEmpty() && slot.equals(uuid), "snapshot and slot");
				events[0]++;
			}
		});
		ServingPlacementEvents.AFTER_REMOVE.register((world, at, previous) -> {
			if (world == level && pos.equals(at)) events[1]++;
		});
		var rice = new ItemStack(ModItems.FRIED_RICE.get());
		player.setItemInHand(hand, rice);
		var initial = getPlacementPreview(player, hand, hit);
		test.assertTrue(initial.allowed() && pos.equals(initial.placementPos()) &&
			initial.originalState() == initial.finalState(), "default placement");
		var a = id("test_a");
		var b = id("test_b");
		var c = id("test_c");
		register(b, 10, ctx -> ServingPlacementDecision.deny(null));
		register(c, 20, ctx -> ServingPlacementDecision.deny(null));
		register(a, 10, ctx -> ServingPlacementDecision.pass());
		try {
			boolean duplicate = false;
			try { register(a, 1, ctx -> ServingPlacementDecision.pass()); }
			catch (IllegalArgumentException expected) { duplicate = true; }
			test.assertTrue(duplicate, "duplicate rejected");
			unregister(a);
			register(a, 10, ctx -> ServingPlacementDecision.allow(Direction.WEST));
			var tray = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(id("large_tray")));
			player.setItemInHand(hand, tray);
			((BlockItem) tray.getItem()).useOn(new UseOnContext(player, hand, hit));
			test.assertTrue(level.isEmptyBlock(pos) && !tray.isEmpty() && events[0] == 0, "tray deny");
			player.setItemInHand(hand, rice);
			ServingPlacementHandler.onUseBlock(player, level, hand, hit);
			test.assertTrue(level.isEmptyBlock(pos) && rice.getCount() == 1 && events[0] == 0, "deny");
			unregister(c);
			unregister(a);
			register(a, 10, ctx -> ServingPlacementDecision.pass());
			unregister(b);
			test.assertTrue(getPlacementPreview(player, hand, hit).finalState() == initial.originalState(), "pass");
			register(b, 10, ctx -> ServingPlacementDecision.deny(null));
			int count = 0;
			for (var face : Direction.Plane.HORIZONTAL) {
				unregister(a);
				register(a, 10, ctx -> ServingPlacementDecision.allow(face, slot));
				for (var look : Direction.Plane.HORIZONTAL) {
					player.setYRot(look.toYRot());
					var cases = new java.util.ArrayList<>(java.util.List.of("rice_portion_2", "small_tray", "medium_tray", "large_tray", "full"));
					int index = 0;
					for (var meal : dev.servingsystem.tray.MealCatalog.names()) {
						cases.add(meal + "_portion_" + (1 + index++ % 3));
					}
					for (String name : cases) {
						ItemStack stack = name.equals("full") ? new ItemStack(ModItems.FRIED_RICE.get())
							: new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(id(name)));
						player.setItemInHand(hand, stack);
						var plan = getPlacementPreview(player, hand, hit);
						test.assertTrue(plan.allowed() && plan.facing() == face && plan.diningSlotId().equals(slot)
							&& events[0] == count && level.isEmptyBlock(pos) && stack.getCount() == 1, "preview " + name);
						if (stack.getItem() instanceof BlockItem item) item.useOn(new UseOnContext(player, hand, hit));
						else ServingPlacementHandler.onUseBlock(player, level, hand, hit);
						count++;
						var actual = level.getBlockState(pos);
						test.assertTrue(actual == plan.finalState() && stack.isEmpty() && events[0] == count, "placed " + name);
						if (actual.getBlock() instanceof dev.servingsystem.block.MealBlock drink) {
							int remaining = drink.servings(actual);
							test.assertTrue(remaining == Character.digit(name.charAt(name.length() - 1), 10), "drink portions");
							drink.useItemOn(ItemStack.EMPTY, actual, level, pos, player, hand, hit);
							test.assertTrue(drink.servings(level.getBlockState(pos)) == remaining - 1, "sip");
						}
						if (actual.is(FRIED_RICE_BOWL)) {
							test.assertTrue(FRIED_RICE_BOWL.servings(actual) == (name.equals("full") ? 4 : 2), "servings");
							player.getFoodData().setFoodLevel(5);
							FRIED_RICE_BOWL.useItemOn(ItemStack.EMPTY, actual, level, pos, player, hand,
								new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
							test.assertTrue(FRIED_RICE_BOWL.servings(level.getBlockState(pos))
								== FRIED_RICE_BOWL.servings(actual) - 1 && events[1] == count - 1, "bite");
						}
						level.setBlock(pos, actual.setValue(HORIZONTAL_FACING, face.getOpposite()), 3);
						test.assertTrue(events[1] == count - 1, "stage or rotation is not removal");
						if (name.equals("full")) {
							var empty = FRIED_RICE_BOWL.withServings(actual, 0);
							level.setBlock(pos, empty, 3);
							FRIED_RICE_BOWL.useItemOn(ItemStack.EMPTY, empty, level, pos, player, hand,
								new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
							test.assertTrue(level.isEmptyBlock(pos), "empty bowl removed");
						}
						if (name.equals("small_tray")) {
							level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
						}
						level.removeBlock(pos, false);
						test.assertTrue(events[1] == count, "remove exactly once");
					}
				}
			}
			var stone = Blocks.STONE.defaultBlockState();
			test.assertTrue(orient(stone, Direction.WEST) == stone && front(stone) == null, "no facing");
			registerItem(Items.FURNACE, Blocks.FURNACE, 90);
			var offset = orient(Blocks.FURNACE.defaultBlockState(), Direction.NORTH);
			test.assertTrue(offset.getValue(HORIZONTAL_FACING) == Direction.WEST
				&& front(offset) == Direction.NORTH, "clockwise model offset");
			test.succeed();
		} finally {
			unregister(a);
			unregister(b);
			unregister(c);
		}
	}
}
