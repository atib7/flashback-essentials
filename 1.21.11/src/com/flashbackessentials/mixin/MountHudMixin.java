package com.flashbackessentials.mixin;

import com.flashbackessentials.mount.MountCamera;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({InGameHud.class})
public class MountHudMixin {
   @Inject(
      method = {"renderCrosshair"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flashbackessentials$noCrosshair(DrawContext context, RenderTickCounter counter, CallbackInfo ci) {
      if (MountCamera.activeEntity() != null) {
         ci.cancel();
      }
   }
}
