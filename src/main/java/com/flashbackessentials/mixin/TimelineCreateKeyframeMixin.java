package com.flashbackessentials.mixin;

import com.flashbackessentials.TextKeyframeType;
import com.flashbackessentials.camera.AimKeyframeType;
import com.flashbackessentials.dof.DofKeyframeType;
import com.flashbackessentials.mount.MountKeyframeType;
import com.moulberry.flashback.editor.ui.windows.TimelineWindow;
import com.moulberry.flashback.keyframe.KeyframeType;
import com.moulberry.flashback.state.KeyframeTrack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {TimelineWindow.class},
   remap = false
)
public class TimelineCreateKeyframeMixin {
   @Inject(
      method = {"createNewKeyframe"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private static void flashbacktext$before(int trackIndex, int tick, KeyframeType<?> type, KeyframeTrack track, CallbackInfo ci) {
      TextKeyframeType.creating(track, tick);
      MountKeyframeType.creating(track, tick);
      AimKeyframeType.creating(track, tick);
      DofKeyframeType.creating(track, tick);
   }

   @Inject(
      method = {"createNewKeyframe"},
      at = {@At("RETURN")},
      remap = false,
      require = 0
   )
   private static void flashbacktext$after(int trackIndex, int tick, KeyframeType<?> type, KeyframeTrack track, CallbackInfo ci) {
      TextKeyframeType.creating(null, 0);
      MountKeyframeType.creating(null, 0);
      AimKeyframeType.creating(null, 0);
      DofKeyframeType.creating(null, 0);
   }
}
