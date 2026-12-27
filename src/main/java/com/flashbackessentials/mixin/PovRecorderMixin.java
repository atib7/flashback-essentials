package com.flashbackessentials.mixin;

import com.flashbackessentials.pov.PovRecorder;
import com.moulberry.flashback.record.Recorder;
import java.util.function.Consumer;
import net.minecraft.network.packet.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {Recorder.class},
   remap = false
)
public class PovRecorderMixin {
   @Inject(
      method = {"endTick"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lcom/moulberry/flashback/record/Recorder;writeLocalData()V",
         shift = Shift.AFTER,
         remap = false
      )}
   )
   private void flashbacktext$pov_tick(boolean close, CallbackInfo ci) {
      PovRecorder.onTick((Recorder)(Object)this);
   }

   @Inject(
      method = {"writeCustomSnapshot"},
      remap = false,
      require = 0,
      at = {@At("HEAD")}
   )
   private void flashbacktext$pov_snapshot(Consumer<Packet<?>> packets, CallbackInfo ci) {
      PovRecorder.onSnapshot((Recorder)(Object)this);
   }
}
