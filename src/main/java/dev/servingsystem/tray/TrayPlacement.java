package dev.servingsystem.tray;

import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;

/** Placement options belong to one interaction, never to the shared block or stack. */
public final class TrayPlacement extends BlockPlaceContext {
	final Direction front;

	private TrayPlacement(UseOnContext context, Direction front) {
		super(context);
		this.front = front;
	}

	/** The front is the side facing the diner. Normal placement ignores direction. */
	public static InteractionResult place(UseOnContext context, boolean serving, Direction direction) {
		if (!(context.getItemInHand().getItem() instanceof BlockItem item)
				|| !(item.getBlock() instanceof TrayBlock)) return InteractionResult.PASS;
		if (!serving) return item.place(new BlockPlaceContext(context));
		if (direction == null || direction.getAxis() == Direction.Axis.Y) return InteractionResult.FAIL;
		return item.place(new TrayPlacement(context, direction));
	}
}
