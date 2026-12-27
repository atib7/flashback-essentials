package com.flashbackessentials.mixin;

import com.flashbackessentials.Features;
import com.flashbackessentials.markers.MarkersUi;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.moulberry.flashback.record.ReplayMarker;
import com.moulberry.flashback.record.ReplayMarker.MarkerPosition;
import com.moulberry.flashback.visuals.WorldRenderHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {WorldRenderHook.class},
   remap = false
)
public class WorldMarkersMixin {
   @WrapOperation(
      method = {"renderHook"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lcom/moulberry/flashback/record/ReplayMarker;position()Lcom/moulberry/flashback/record/ReplayMarker$MarkerPosition;",
         remap = false
      )}
   )
   private static MarkerPosition flashbackessentials$inWorld(ReplayMarker marker, Operation<MarkerPosition> original) {
      MarkerPosition position = original.call(marker);

      try {
         return position != null && Features.MARKERS.on() && !MarkersUi.shownInWorld(marker) ? null : position;
      } catch (Throwable var4) {
         return position;
      }
   }

   @WrapOperation(
      method = {"renderHook"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lcom/moulberry/flashback/record/ReplayMarker;colour()I",
         remap = false
      )}
   )
   private static int flashbackessentials$colour(ReplayMarker marker, Operation<Integer> original) {
      int colour = original.call(marker);

      try {
         return MarkersUi.colour(marker, colour);
      } catch (Throwable var4) {
         return colour;
      }
   }
}
