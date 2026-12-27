package com.flashbackessentials.mixin;

import com.flashbackessentials.mount.MountActions;
import com.flashbackessentials.pov.PovPanel;
import com.moulberry.flashback.editor.ui.windows.SelectedEntityPopup;
import com.moulberry.flashback.state.EditorState;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {SelectedEntityPopup.class},
   remap = false
)
public class PovSelectedEntityPopupMixin {
   @Inject(
      method = {"render"},
      remap = false,
      require = 0,
      at = {@At("TAIL")}
   )
   private static void flashbacktext$pov_button(Entity entity, EditorState state, CallbackInfo ci) {
      PovPanel.entityPopup(entity);
      MountActions.entityPopup(entity);
   }
}
