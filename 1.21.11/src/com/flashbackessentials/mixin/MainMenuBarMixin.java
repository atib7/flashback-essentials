package com.flashbackessentials.mixin;

import com.flashbackessentials.FlashbackEssentials;
import com.flashbackessentials.camera.ShotsBar;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.moulberry.flashback.editor.ui.windows.MainMenuBar;
import net.minecraft.client.resource.language.I18n;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {MainMenuBar.class},
   remap = false
)
public class MainMenuBarMixin {
   @WrapOperation(
      method = {"renderInner"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Limgui/moulberry90/ImGui;menuItem(Ljava/lang/String;)Z",
         remap = false
      )}
   )
   private static boolean flashbackessentials$markersMenu(String label, Operation<Boolean> original) {
      boolean result = original.call(label);
      if (label.startsWith(I18n.translate("flashback.preferences"))) {
         try {
            ShotsBar.saveButton();
         } catch (Throwable var4) {
            FlashbackEssentials.LOGGER.error("Save shot button failed", var4);
         }
      }

      return result;
   }
}
