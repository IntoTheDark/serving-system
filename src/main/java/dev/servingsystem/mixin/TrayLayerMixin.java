package dev.servingsystem.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.servingsystem.client.TrayModel;
import dev.servingsystem.tray.TrayBlock;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.item.BlockItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
abstract class TrayLayerMixin {
	@Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ArmedEntityRenderState;FF)V",
		at = @At("HEAD"), cancellable = true)
	private void servingSystem$carry(PoseStack pose, SubmitNodeCollector collector, int light,
			ArmedEntityRenderState state, float swing, float amount, CallbackInfo ci) {
		if (!(state instanceof AvatarRenderState avatar)) return;
		var stack = avatar.getMainHandItemStack();
		if (!(stack.getItem() instanceof BlockItem item) || !(item.getBlock() instanceof TrayBlock tray)) return;
		ci.cancel();
		pose.pushPose();
		// Player models have +Y down and face -Z. Keep the near edge toward the carrier.
		pose.translate(0, (avatar.isCrouching ? 6.5F : 4F) / 16, -9F / 16);
		pose.rotate(Axis.ZP, (float) Math.PI);
		TrayModel.submitHeld(pose, collector, light, stack, tray);
		pose.popPose();
	}
}
