package com.flashbackessentials.mixin;

import com.flashbackessentials.pov.LidReset;
import com.moulberry.flashback.playback.ReplayServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {ReplayServer.class},
   remap = false
)
public abstract class ReplaySeekLidsMixin {
   @Inject(
      method = {"goToReplayTick"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private void flashbackessentials$closeLids(int tick, CallbackInfo ci) {
      try {
         if (tick < ((ReplayServer)(Object)this).getReplayTick()) {
            LidReset.closeAll();
         }
      } catch (Throwable var4) {
      }
   }
}
