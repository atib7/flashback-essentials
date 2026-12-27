package com.flashbackessentials.mixin;

import com.flashbackessentials.pov.PovAction;
import com.moulberry.flashback.action.Action;
import com.moulberry.flashback.action.ActionRegistry;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {ActionRegistry.class},
   remap = false
)
public class PovOldActionMixin {
   @Inject(
      method = {"getAction"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flashbackessentials$oldNames(Identifier id, CallbackInfoReturnable<Action> cir) {
      for (Identifier old : PovAction.OLD_IDS) {
         if (old.equals(id)) {
            cir.setReturnValue(PovAction.INSTANCE);
            return;
         }
      }
   }
}
