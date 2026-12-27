package com.flashbackessentials.mixin;

import com.flashbackessentials.presets.VisualPresets;
import com.moulberry.flashback.state.EditorStateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {EditorStateManager.class},
   remap = false
)
public class PresetsDefaultMixin {
   @Inject(
      method = {"load"},
      remap = false,
      require = 0,
      at = {@At(
         value = "NEW",
         target = "Lcom/moulberry/flashback/state/EditorState;",
         remap = false
      )}
   )
   private static void flashbacktext$fresh(CallbackInfo ci) {
      VisualPresets.freshReplay = true;
   }
}
