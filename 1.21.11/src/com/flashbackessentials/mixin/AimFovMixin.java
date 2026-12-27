package com.flashbackessentials.mixin;

import com.flashbackessentials.camera.AimCamera;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(
   value = {GameRenderer.class},
   priority = 1500
)
public class AimFovMixin {
   @WrapMethod(
      method = {"getFov"}
   )
   private float flashbackessentials$dollyZoom(Camera camera, float partial, boolean useFovSetting, Operation<Float> original) {
      float fov = original.call(camera, partial, useFovSetting);
      if (!useFovSetting) {
         return fov;
      } else {
         AimCamera.lastFov = fov;
         float dolly = AimCamera.dollyFov;
         return Float.isNaN(dolly) ? fov : dolly;
      }
   }
}
