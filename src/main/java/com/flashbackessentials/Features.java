package com.flashbackessentials;

import com.flashbackessentials.camera.AimKeyframeType;
import com.flashbackessentials.dof.DofKeyframeType;
import com.flashbackessentials.mount.MountKeyframeType;
import com.moulberry.flashback.keyframe.KeyframeRegistry;
import com.moulberry.flashback.keyframe.KeyframeType;
import java.util.List;

public enum Features {
   POV("pov", "POV", "POV tab: inventory, screens and fake items"),
   MARKERS("markers", "Event Markers", "Automatic markers and the Markers tab"),
   TEXT("text", "Text", "Text tracks in Add Element"),
   MOUNT("mount", "Camera Mount", "Camera Mount tracks in Add Element"),
   AIM("aim", "Camera Aim", "Camera Aim tracks in Add Element"),
   DOF("dof", "Depth of Field", "Depth of Field tracks in Add Element"),
   SHOTS("shots", "Shots", "Shots tab and the Save shot button"),
   PATH_PREVIEW("path", "Camera path preview", "Map of the camera path in the Camera tab"),
   GUIDES("guides", "Guides and frame overlays", "Composition guides, Shorts and letterbox frames"),
   PRESETS("presets", "Preset menus", "Export, Visuals, FOV, shake and Text style presets");

   public final String id;
   public final String title;
   public final String detail;
   private static boolean ordered;

   private Features(String id, String title, String detail) {
      this.id = id;
      this.title = title;
      this.detail = detail;
   }

   public boolean on() {
      return !EssentialsSettings.get().featuresOff.contains(this.id);
   }

   public static boolean trackOn(KeyframeType<?> type) {
      if (type == TextKeyframeType.INSTANCE) {
         return TEXT.on();
      } else if (type == MountKeyframeType.INSTANCE) {
         return MOUNT.on();
      } else if (type == AimKeyframeType.INSTANCE) {
         return AIM.on();
      } else {
         return type == DofKeyframeType.INSTANCE ? DOF.on() : true;
      }
   }

   public static void orderTracks() {
      if (!ordered) {
         ordered = true;

         try {
            List<KeyframeType<?>> types = KeyframeRegistry.getTypes();
            types.remove(MountKeyframeType.INSTANCE);
            types.remove(AimKeyframeType.INSTANCE);
            int at = 0;

            for (int i = 0; i < types.size(); i++) {
               String id = types.get(i).id();
               if (id.equals("CAMERA") || id.equals("CAMERA_ORBIT") || id.equals("TRACK_ENTITY")) {
                  at = i + 1;
               }
            }

            types.add(at, AimKeyframeType.INSTANCE);
            types.add(at, MountKeyframeType.INSTANCE);
            types.remove(DofKeyframeType.INSTANCE);
            int fov = -1;

            for (int ix = 0; ix < types.size(); ix++) {
               if (types.get(ix).id().equals("FOV")) {
                  fov = ix;
               }
            }

            types.add(fov >= 0 ? fov + 1 : Math.min(types.size(), at + 2), DofKeyframeType.INSTANCE);
         } catch (Throwable var4) {
            FlashbackEssentials.LOGGER.warn("Couldn't order the camera tracks", var4);
         }
      }
   }

   public void set(boolean on) {
      List<String> off = EssentialsSettings.get().featuresOff;
      off.remove(this.id);
      if (!on) {
         off.add(this.id);
      }

      EssentialsSettings.changed();
   }
}
