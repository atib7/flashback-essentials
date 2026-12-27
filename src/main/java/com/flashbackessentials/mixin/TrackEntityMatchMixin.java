package com.flashbackessentials.mixin;

import com.flashbackessentials.camera.TrackEntityMatch;
import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.impl.TrackEntityKeyframe;
import java.util.function.Consumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {TrackEntityKeyframe.class},
   remap = false
)
public class TrackEntityMatchMixin {
   @Inject(
      method = {"renderEditKeyframe"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lcom/moulberry/flashback/editor/ui/ImGuiHelper;inputFloat(Ljava/lang/String;[F)Z",
         ordinal = 3,
         remap = false
      )}
   )
   private void flashbackessentials$matchCamera(Consumer<Consumer<Keyframe>> update, CallbackInfo ci) {
      TrackEntityMatch.row((TrackEntityKeyframe)(Object)this, update);
   }
}
