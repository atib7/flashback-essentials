package com.flashbackessentials.mixin;

import com.flashbackessentials.markers.MarkersUi;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.moulberry.flashback.editor.ui.windows.TimelineWindow;
import com.moulberry.flashback.record.ReplayMarker;
import java.util.TreeMap;
import java.util.Map.Entry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {TimelineWindow.class},
   remap = false
)
public class TimelineMarkersMixin {
   @WrapOperation(
      method = {"renderInner"},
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

   @WrapOperation(
      method = {"renderInner"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Ljava/util/TreeMap;ceilingEntry(Ljava/lang/Object;)Ljava/util/Map$Entry;",
         remap = false
      )}
   )
   private static Entry flashbackessentials$skipHidden(TreeMap map, Object key, Operation<Entry> original) {
      Entry entry = original.call(map, key);

      while (entry != null) {
         if (!(entry.getValue() instanceof ReplayMarker marker) || !MarkersUi.hidden(marker) || !(entry.getKey() instanceof Integer tick)) {
            break;
         }

         entry = original.call(map, tick + 1);
      }

      return entry;
   }

   @WrapOperation(
      method = {"handleKeyPresses", "handleClick"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Ljava/util/TreeMap;ceilingKey(Ljava/lang/Object;)Ljava/lang/Object;",
         remap = false
      )}
   )
   private static Object flashbackessentials$nextShown(TreeMap map, Object key, Operation<Object> original) {
      Object k = original.call(map, key);

      while (k instanceof Integer) {
         Integer tick = (Integer)k;
         if (!(map.get(tick) instanceof ReplayMarker marker) || !MarkersUi.hidden(marker)) {
            break;
         }

         k = original.call(map, tick + 1);
      }

      return k;
   }

   @WrapOperation(
      method = {"handleKeyPresses", "handleClick"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Ljava/util/TreeMap;floorKey(Ljava/lang/Object;)Ljava/lang/Object;",
         remap = false
      )}
   )
   private static Object flashbackessentials$previousShown(TreeMap map, Object key, Operation<Object> original) {
      Object k = original.call(map, key);

      while (k instanceof Integer) {
         Integer tick = (Integer)k;
         if (!(map.get(tick) instanceof ReplayMarker marker) || !MarkersUi.hidden(marker)) {
            break;
         }

         k = original.call(map, tick - 1);
      }

      return k;
   }
}
