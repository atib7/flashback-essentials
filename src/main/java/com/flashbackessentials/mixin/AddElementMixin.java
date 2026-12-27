package com.flashbackessentials.mixin;

import com.flashbackessentials.Features;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.moulberry.flashback.editor.ui.windows.TimelineWindow;
import com.moulberry.flashback.keyframe.KeyframeType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {TimelineWindow.class},
   remap = false
)
public class AddElementMixin {
   @Unique
   private static boolean flashbackessentials$inAddElement;

   @Inject(
      method = {"renderKeyframeElements"},
      remap = false,
      require = 0,
      at = {@At("HEAD")}
   )
   private static void flashbackessentials$start(CallbackInfo ci) {
      flashbackessentials$inAddElement = false;
      Features.orderTracks();
   }

   @WrapOperation(
      method = {"renderKeyframeElements"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lcom/moulberry/flashback/editor/ui/ImGuiHelper;beginPopup(Ljava/lang/String;)Z",
         remap = false
      )}
   )
   private static boolean flashbackessentials$popup(String id, Operation<Boolean> original) {
      boolean open = original.call(id);
      flashbackessentials$inAddElement = open && "##AddKeyframeElement".equals(id);
      return open;
   }

   @WrapOperation(
      method = {"renderKeyframeElements"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lcom/moulberry/flashback/keyframe/KeyframeType;canBeCreatedNormally()Z",
         remap = false
      )}
   )
   private static boolean flashbackessentials$offered(KeyframeType<?> type, Operation<Boolean> original) {
      boolean result = original.call(type);
      return result && (!flashbackessentials$inAddElement || Features.trackOn(type));
   }
}
