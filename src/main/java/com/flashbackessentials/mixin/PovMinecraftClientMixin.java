package com.flashbackessentials.mixin;

import com.flashbackessentials.pov.PovOverlay;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({MinecraftClient.class})
public class PovMinecraftClientMixin {
   @Inject(
      method = {"setScreen"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void flashbacktext$pov_noScreenChange(Screen screen, CallbackInfo ci) {
      if (PovOverlay.building) {
         ci.cancel();
      }
   }
}
