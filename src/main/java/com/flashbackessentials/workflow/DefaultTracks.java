package com.flashbackessentials.workflow;

import com.flashbackessentials.EssentialsSettings;
import com.flashbackessentials.Features;
import com.moulberry.flashback.keyframe.KeyframeRegistry;
import com.moulberry.flashback.keyframe.KeyframeType;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.KeyframeTrack;
import java.util.ArrayList;
import java.util.List;

public final class DefaultTracks {
   private DefaultTracks() {
   }

   public static KeyframeType<?> type(String id) {
      for (KeyframeType<?> type : KeyframeRegistry.getTypes()) {
         if (type.id().equals(id)) {
            return type;
         }
      }

      return null;
   }

   public static List<KeyframeType<?>> choices() {
      List<KeyframeType<?>> list = new ArrayList<>();

      for (KeyframeType<?> type : KeyframeRegistry.getTypes()) {
         if (type.canBeCreatedNormally() && Features.trackOn(type)) {
            list.add(type);
         }
      }

      return list;
   }

   public static void addTo(EditorScene scene) {
      if (scene != null && scene.keyframeTracks != null && scene.keyframeTracks.isEmpty()) {
         for (String id : EssentialsSettings.get().defaultTracks) {
            KeyframeType<?> type = type(id);
            if (type != null && Features.trackOn(type)) {
               scene.keyframeTracks.add(new KeyframeTrack(type));
            }
         }
      }
   }
}
