package dev.servingsystem.client;

import dev.servingsystem.tray.Trays;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix4f;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.item.ItemStack;


import dev.servingsystem.tray.MealCatalog;
import dev.servingsystem.tray.TrayBlock;
import dev.servingsystem.tray.TrayLayout;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.blockgetter.v2.FabricBlockGetter;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

public final class TrayModel extends WrapperBlockStateModel {


	TrayModel(BlockStateModel model) {
		super(model);
	}

	@Override
	public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
		return null; // The same block state can hold different meals.
	}

	@Override
	public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos,
			BlockState state, RandomSource random, Predicate<Direction> cull) {
		super.emitQuads(emitter, level, pos, state, random, cull);
		if (level != BlockAndTintGetter.EMPTY &&
				((FabricBlockGetter) level).getBlockEntityRenderData(pos) instanceof Long data) {
			emitDishes(emitter, ((TrayBlock) state.getBlock()).layout, data, random, TrayBlock.turns(state));
		}
	}

	public static void submitHeld(PoseStack pose, SubmitNodeCollector collector, int light,
			ItemStack stack, TrayBlock tray) {
		var mc = Minecraft.getInstance();
		var state = tray.defaultBlockState();
		var model = mc.getModelManager().getBlockStateModelSet().get(state);
		var render = new BlockModelRenderState();
		var emitter = render.setupMesh(new Matrix4f(), false);
		var random = render.scratchRandomSource(42L);
		model.emitQuads(emitter, BlockAndTintGetter.EMPTY, BlockPos.ZERO, state, random, face -> false);
		TrayModel.emitDishes(emitter, tray.layout, Trays.contents(stack), random, 0);

		pose.pushPose();
		pose.translate(-0.5F, 0, -0.5F);
		render.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
		pose.popPose();
	}

	private static void emitDishes(QuadEmitter emitter, TrayLayout layout, long data, RandomSource random, int turns) {
		var models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
		for (int slot = 0; slot < layout.capacity; slot++) {
			int count = layout.get(data, slot);
			if (count < 0) continue;
			int kind = layout.kind(data, slot);
			var bowl = Trays.displayState(kind, count);
			if (bowl == null) continue;
			float width = MealCatalog.width(kind);
			float scale = TrayLayout.DISH_WIDTH / width;
			float x = (float) TrayLayout.rotateX(layout.x(slot), layout.z(slot), turns) / 16;
			float z = (float) TrayLayout.rotateZ(layout.x(slot), layout.z(slot), turns) / 16;
			var facing = net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
			for (int i = 0; i < turns; i++) bowl = bowl.setValue(facing, bowl.getValue(facing).getClockWise());
			// Center the handle-inclusive bottle footprint before scaling.
			var direction = bowl.getValue(facing);
			float dx = width != 10 ? 0 : -direction.getStepZ() * 1.5F / 16;
			float dz = width != 10 ? 0 : direction.getStepX() * 1.5F / 16;
			emitter.pushTransform(quad -> {
				for (int i = 0; i < 4; i++) {
					quad.pos(i, x + (quad.x(i) - 0.5F + dx) * scale,
						1 / 16F + quad.y(i) * scale,
						z + (quad.z(i) - 0.5F + dz) * scale);
				}
				return true;
			});
			models.get(bowl).emitQuads(emitter, BlockAndTintGetter.EMPTY, BlockPos.ZERO, bowl, random, face -> false);
			emitter.popTransform();
		}
	}
}
