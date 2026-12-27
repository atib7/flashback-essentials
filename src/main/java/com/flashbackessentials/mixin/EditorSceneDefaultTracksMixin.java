package com.flashbackessentials.mixin;

import com.flashbackessentials.FlashbackEssentials;
import com.flashbackessentials.workflow.DefaultTracks;
import com.moulberry.flashback.state.EditorScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {EditorScene.class},
   remap = false
)
public class EditorSceneDefaultTracksMixin {
   @Inject(
      method = {"<init>(Ljava/lang/String;)V"},
      at = {@At("TAIL")},
      remap = false,
      require = 0
   )
   private void flashbackessentials$defaultTracks(String name, CallbackInfo ci) {
      try {
         DefaultTracks.addTo((EditorScene)(Object)this);
      } catch (Throwable var4) {
         FlashbackEssentials.LOGGER.warn("Couldn't add the default tracks", var4);
      }
   }
}
