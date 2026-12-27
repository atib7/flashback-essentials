package com.flashbackessentials.mixin;

import com.flashbackessentials.mount.MountCamera;
import com.flashbackessentials.mount.MountHeadState;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LivingEntityRenderer.class})
public class MountLivingRendererMixin {
   @Inject(
      method = {"updateRenderState(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;F)V"},
      at = {@At("TAIL")}
   )
   private void flashbacktext$markHead(LivingEntity entity, LivingEntityRenderState state, float tickDelta, CallbackInfo ci) {
      ((MountHeadState)state).flashbacktext$setHideHead(!MountCamera.capturing && entity == MountCamera.hideHeadOf);
   }

   @Inject(
      method = {"hasLabel(Lnet/minecraft/entity/LivingEntity;D)Z"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flashbacktext$noOwnLabel(LivingEntity entity, double distance, CallbackInfoReturnable<Boolean> cir) {
      if (entity != null && entity == MountCamera.activeEntity()) {
         cir.setReturnValue(false);
      }
   }
}
