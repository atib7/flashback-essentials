package com.flashbackessentials.mixin;

import com.moulberry.flashback.record.FlashbackMeta;
import com.moulberry.flashback.record.Recorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(
   value = {Recorder.class},
   remap = false
)
public interface RecorderAccessor {
   @Accessor(
      value = "writtenTicks",
      remap = false
   )
   int flashbackessentials$writtenTicks();

   @Accessor(
      value = "metadata",
      remap = false
   )
   FlashbackMeta flashbackessentials$metadata();
}
