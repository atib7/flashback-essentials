package com.flashbackessentials.mount;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

public final class MountPresets {
   public static final int EYES = 0;
   public static final int HEADCAM = 1;
   public static final int BODYCAM = 2;
   public static final int SHOULDER = 3;
   public static final int WHOLE_ENTITY = 4;
   public static final int CHASE = 5;
   public static final String[] NAMES = new String[]{"Eyes", "Headcam", "Bodycam", "Shoulder", "Entity", "Chase"};
   public static final String[] TIPS = new String[]{
      "First person, head hidden",
      "Helmet camera",
      "Chest camera",
      "Over the right shoulder",
      "Fixed to the entity, turns with it",
      "Behind and above, smooth follow"
   };

   private MountPresets() {
   }

   public static void apply(MountKeyframe k, int preset) {
      k.preset = preset;
      k.yaw = k.pitch = k.roll = 0.0F;
      k.levelHorizon = false;
      k.smoothing = 0.0F;
      switch (preset) {
         case 0:
            set(k, 0, 0.0F, 0.22F, 0.05F, true);
            break;
         case 1:
            set(k, 0, 0.1F, 0.66F, 0.34F, false);
            break;
         case 2:
            set(k, 1, 0.0F, -0.22F, 0.2F, false);
            break;
         case 3:
            set(k, 1, 0.65F, 0.5F, -1.8F, false);
            break;
         case 4:
         default:
            set(k, 2, 0.0F, 0.0F, 0.0F, false);
            break;
         case 5:
            set(k, 1, 0.0F, 1.6F, -4.2F, false);
            k.pitch = -12.0F;
            k.levelHorizon = true;
            k.smoothing = 0.35F;
      }
   }

   private static void set(MountKeyframe k, int point, float right, float up, float forward, boolean hideHead) {
      k.point = point;
      k.right = right;
      k.up = up;
      k.forward = forward;
      k.hideHead = hideHead;
   }

   public static void target(MountKeyframe k, Entity entity) {
      k.entity = entity.getUuidAsString();
      k.entityName = entity.getName().getString();
      if (!(entity instanceof LivingEntity) && k.point != 2) {
         apply(k, 4);
      }
   }
}
