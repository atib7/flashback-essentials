package com.flashbackessentials.mixin;

import com.flashbackessentials.pov.PovOverlay;
import net.minecraft.client.gui.screen.ingame.AnvilScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({AnvilScreen.class})
public class PovAnvilScreenMixin {
   @Inject(
      method = {"onRenamed"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flashbackessentials$noRenameInReplay(String text, CallbackInfo ci) {
      if (PovOverlay.owns((AnvilScreen)(Object)this)) {
         ci.cancel();
      }
   }
}
