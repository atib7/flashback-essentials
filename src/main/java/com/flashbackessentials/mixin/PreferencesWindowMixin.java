package com.flashbackessentials.mixin;

import com.flashbackessentials.FlashbackEssentials;
import com.flashbackessentials.workflow.PreferencesUi;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.moulberry.flashback.editor.ui.windows.PreferencesWindow;
import net.minecraft.client.resource.language.I18n;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {PreferencesWindow.class},
   remap = false
)
public class PreferencesWindowMixin {
   @WrapOperation(
      method = {"render"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Limgui/moulberry90/ImGui;collapsingHeader(Ljava/lang/String;)Z",
         remap = false
      )}
   )
   private static boolean flashbackessentials$settings(String label, Operation<Boolean> original) {
      if (label.equals(I18n.translate("flashback.advanced"))) {
         try {
            PreferencesUi.draw();
         } catch (Throwable var3) {
            FlashbackEssentials.LOGGER.error("Preferences rows failed", var3);
         }
      }

      return original.call(label);
   }
}
