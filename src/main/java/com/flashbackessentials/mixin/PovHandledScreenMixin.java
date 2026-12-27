package com.flashbackessentials.mixin;

import com.flashbackessentials.pov.PovOverlay;
import com.flashbackessentials.pov.PovSettings;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({Screen.class})
public class PovHandledScreenMixin {
   @WrapOperation(
      method = {"renderBackground(Lnet/minecraft/client/gui/DrawContext;IIF)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/screen/Screen;renderInGameBackground(Lnet/minecraft/client/gui/DrawContext;)V"
      )}
   )
   private void flashbacktext$pov_dim(Screen screen, DrawContext context, Operation<Void> original) {
      if (!PovOverlay.rendering) {
         original.call(screen, context);
      } else {
         float dim = PovSettings.get().backgroundDim;
         if (!(dim <= 0.001F)) {
            int top = Math.round(192.0F * dim) << 24 | 1052688;
            int bottom = Math.round(208.0F * dim) << 24 | 1052688;
            context.fillGradient(0, 0, screen.width, screen.height, top, bottom);
         }
      }
   }
}
