package com.flashbackessentials.mixin;

import com.flashbackessentials.mount.MountCamera;
import com.moulberry.flashback.Flashback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"net/irisshaders/iris/pathways/HandRenderer"},
   remap = false
)
public class IrisSpectateHandsMixin {
   @Inject(
      method = {"canRender"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flashbackessentials$spectatorHands(Camera camera, GameRenderer gameRenderer, CallbackInfoReturnable<Boolean> cir) {
      if (!cir.getReturnValueZ() && Flashback.isInReplay() && Flashback.getSpectatingPlayer() != null && MountCamera.activeEntity() == null) {
         MinecraftClient client = MinecraftClient.getInstance();
         if (!camera.isThirdPerson() && !client.options.hudHidden && client.options.getPerspective().isFirstPerson()) {
            cir.setReturnValue(true);
         }
      }
   }
}
