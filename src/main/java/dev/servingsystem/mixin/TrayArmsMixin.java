package dev.servingsystem.mixin;

import dev.servingsystem.tray.TrayBlock;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.item.BlockItem;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
abstract class TrayArmsMixin {
	@Shadow @Final public ModelPart rightArm;
	@Shadow @Final public ModelPart leftArm;

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
	private void servingSystem$support(HumanoidRenderState state, CallbackInfo ci) {
		if (!(state instanceof AvatarRenderState avatar)
				|| !(avatar.getMainHandItemStack().getItem() instanceof BlockItem item)
				|| !(item.getBlock() instanceof TrayBlock tray)) return;

		// In model space the shoulders are five pixels either side of the torso.
		float yaw = switch (tray.layout) {
			case SMALL -> -0.42F;
			case MEDIUM -> -0.21F;
			case LARGE -> -0.05F;
		};
		rightArm.setRotation(-1.16F, yaw, 0);
		leftArm.setRotation(-1.16F, -yaw, 0);
	}
}
