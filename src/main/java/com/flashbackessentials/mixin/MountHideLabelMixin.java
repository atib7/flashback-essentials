package com.flashbackessentials.mixin;

import com.flashbackessentials.mount.MountCamera;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({EntityRenderer.class})
public class MountHideLabelMixin {
   @Inject(
      method = {"hasLabel"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flashbacktext$noOwnLabel(Entity entity, double distance, CallbackInfoReturnable<Boolean> cir) {
      if (entity != null && entity == MountCamera.activeEntity()) {
         cir.setReturnValue(false);
      }
   }
}
