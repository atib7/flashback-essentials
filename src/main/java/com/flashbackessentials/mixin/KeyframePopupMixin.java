package com.flashbackessentials.mixin;

import com.flashbackessentials.TextKeyframeType;
import com.flashbackessentials.camera.AimKeyframeType;
import com.flashbackessentials.dof.DofKeyframeType;
import com.flashbackessentials.mount.MountKeyframeType;
import com.flashbackessentials.ui.EssentialsUi;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.moulberry.flashback.editor.ui.windows.TimelineWindow;
import com.moulberry.flashback.keyframe.KeyframeType;
import imgui.moulberry90.ImGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {TimelineWindow.class},
   remap = false
)
public class KeyframePopupMixin {
   @WrapOperation(
      method = {"renderKeyframeOptionsPopup"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lcom/moulberry/flashback/keyframe/KeyframeType;allowChangingInterpolationType()Z",
         remap = false
      )}
   )
   private static boolean flashbacktext$typeInHeader(KeyframeType<?> type, Operation<Boolean> original) {
      return type != TextKeyframeType.INSTANCE && type != MountKeyframeType.INSTANCE && type != AimKeyframeType.INSTANCE && type != DofKeyframeType.INSTANCE
         ? original.call(type)
         : false;
   }

   @WrapOperation(
      method = {"renderKeyframeOptionsPopup"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Limgui/moulberry90/ImGui;button(Ljava/lang/String;)Z",
         remap = false
      )}
   )
   private static boolean flashbacktext$removeInHeader(String label, Operation<Boolean> original) {
      if (label.endsWith("##RemoveButton") && EssentialsUi.headerFrame == ImGui.getFrameCount()) {
         boolean remove = EssentialsUi.removeRequested;
         EssentialsUi.removeRequested = false;
         return remove;
      } else {
         return original.call(label);
      }
   }
}
