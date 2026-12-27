package com.flashbackessentials.mixin;

import com.flashbackessentials.mount.MountCamera;
import net.minecraft.client.render.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({GameRenderer.class})
public class MountHandMixin {
   @Inject(
      method = {"renderHand"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flashbackessentials$noHands(float tickDelta, boolean sleeping, Matrix4f matrix, CallbackInfo ci) {
      if (MountCamera.activeEntity() != null) {
         ci.cancel();
      }
   }
}
