package dev.servingsystem.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.servingsystem.client.TrayModel;
import dev.servingsystem.tray.TrayBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class TrayHandsMixin {
	@Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
	private void servingSystem$carry(CallbackInfo ci,
			@Local(argsOnly = true) PlayerRenderState player,
			@Local(argsOnly = true) InteractionHand hand,
			@Local(argsOnly = true) PoseStack pose,
			@Local(argsOnly = true) SubmitNodeCollector collector) {
		var stack = player.firstPersonHandsAndItems.mainHandItem;
		if (!(stack.getItem() instanceof BlockItem item) || !(item.getBlock() instanceof TrayBlock tray)) return;
		ci.cancel();
		var avatar = player.avatarRenderState;
		if (hand != InteractionHand.MAIN_HAND || avatar == null) return;

		var mc = Minecraft.getInstance();
		pose.pushPose();
		pose.translate(0, -0.32F, -0.86F);
		pose.rotate(Axis.XP, 0.19F);
		pose.scale(0.72F, 0.72F, 0.72F);
		TrayModel.submitHeld(pose, collector, avatar.lightCoords, stack, tray);

		if (!avatar.isInvisible) {
			AvatarRenderer<?> renderer = mc.getEntityRenderDispatcher().getRenderer(avatar);
			var texture = avatar.skin.body().texturePath();
			float edge = (tray.layout.columns * 5 + 1) / 32F;
			for (int side = -1; side <= 1; side += 2) {
				pose.pushPose();
				// The arm mesh extends downward from its shoulder. Aim the wrist under the rim.
				pose.translate(side * (edge + 0.10F), -0.23F, 0.68F);
				pose.rotate(Axis.YP, side * 0.17F);
				pose.rotate(Axis.XP, -1.41F);
				// Cancel the vanilla arm pivot and center the forearm on the support line.
				pose.translate(side * 6 / 16F, 0, 0);
				if (side > 0) renderer.submitRightHand(pose, collector, avatar.lightCoords, texture, avatar.showRightSleeve);
				else renderer.submitLeftHand(pose, collector, avatar.lightCoords, texture, avatar.showLeftSleeve);
				pose.popPose();
			}
		}
		pose.popPose();
	}
}
