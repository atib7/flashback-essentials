package com.flashbackessentials.mixin;

import com.moulberry.flashback.editor.ui.windows.TimelineWindow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(
   value = {TimelineWindow.class},
   remap = false
)
public interface TimelineWindowAccessor {
   @Accessor(
      value = "editingKeyframeTick",
      remap = false
   )
   static int flashbacktext$editingTick() {
      throw new AssertionError();
   }
}
