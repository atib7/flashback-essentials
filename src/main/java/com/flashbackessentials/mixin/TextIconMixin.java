package com.flashbackessentials.mixin;

import com.flashbackessentials.TextEditor;
import com.flashbackessentials.camera.CameraMenu;
import com.flashbackessentials.dof.DofEditor;
import com.flashbackessentials.presets.PresetDropdown;
import com.moulberry.flashback.editor.ui.ReplayUI;
import imgui.moulberry90.ImFontGlyphRangesBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(
   value = {ReplayUI.class},
   remap = false
)
public class TextIconMixin {
   @Inject(
      method = {"buildMaterialIconRanges"},
      remap = false,
      require = 0,
      locals = LocalCapture.CAPTURE_FAILSOFT,
      at = {@At(
         value = "INVOKE",
         target = "Limgui/moulberry90/ImFontGlyphRangesBuilder;buildRanges()[S"
      )}
   )
   private static void flashbacktext$addIcon(CallbackInfoReturnable<short[]> cir, ImFontGlyphRangesBuilder builder) {
      builder.addChar("\ue262".charAt(0));
      builder.addChar("\ue04b".charAt(0));
      builder.addChar("\ue55c".charAt(0));
      builder.addChar("\ue3b4".charAt(0));

      for (char icon : DofEditor.ICONS) {
         builder.addChar(icon);
      }

      for (char icon : CameraMenu.ICONS) {
         builder.addChar(icon);
      }

      for (char icon : PresetDropdown.ICONS) {
         builder.addChar(icon);
      }

      for (char icon : TextEditor.ICONS) {
         builder.addChar(icon);
      }
   }
}
