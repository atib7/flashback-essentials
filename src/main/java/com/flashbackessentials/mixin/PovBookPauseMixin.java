package com.flashbackessentials.mixin;

import com.flashbackessentials.pov.PovRecorder;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.BookEditScreen;
import net.minecraft.client.gui.screen.ingame.BookScreen;
import net.minecraft.client.gui.screen.ingame.BookSigningScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Screen.class})
public class PovBookPauseMixin {
   @Inject(
      method = {"shouldPause"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flashbackessentials$pov_bookKeepsRunning(CallbackInfoReturnable<Boolean> cir) {
      if (((Object)this instanceof BookEditScreen || (Object)this instanceof BookSigningScreen || (Object)this instanceof BookScreen) && PovRecorder.keepBooksRunning()) {
         cir.setReturnValue(false);
      }
   }
}
