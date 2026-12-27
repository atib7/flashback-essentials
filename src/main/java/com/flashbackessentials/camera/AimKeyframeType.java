package com.flashbackessentials.camera;

import com.flashbackessentials.mount.MountKeyframeType;
import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.KeyframeType;
import com.moulberry.flashback.keyframe.KeyframeType.KeyframeCreatePopup;
import com.moulberry.flashback.keyframe.change.KeyframeChange;
import com.moulberry.flashback.state.KeyframeTrack;
import java.util.Map.Entry;
import net.minecraft.entity.Entity;
import org.jetbrains.annotations.Nullable;

public final class AimKeyframeType implements KeyframeType<AimKeyframe> {
   public static final AimKeyframeType INSTANCE = new AimKeyframeType();
   public static final String ID = "flashbackessentials:camera_aim";
   public static final String ICON = "\ue55c";
   private static KeyframeTrack creatingIn;
   private static int creatingAt;

   private AimKeyframeType() {
   }

   public static void creating(@Nullable KeyframeTrack track, int tick) {
      creatingIn = track;
      creatingAt = tick;
   }

   @Override
   public String icon() {
      return "\ue55c";
   }

   @Override
   public String name() {
      return "Camera Aim";
   }

   @Override
   public String id() {
      return "flashbackessentials:camera_aim";
   }

   public AimKeyframe createDirect() {
      KeyframeTrack track = creatingIn;
      if (track != null && track.keyframeType == this && !track.keyframesByTick.isEmpty()) {
         Entry<Integer, Keyframe> near = track.keyframesByTick.floorEntry(creatingAt);
         if (near == null) {
            near = track.keyframesByTick.ceilingEntry(creatingAt);
         }

         if (near != null && near.getValue() instanceof AimKeyframe previous) {
            return (AimKeyframe)previous.copy();
         }
      }

      AimKeyframe keyframe = new AimKeyframe();
      Entity guess = MountKeyframeType.guessEntity();
      if (guess != null) {
         keyframe.entity = World.uuid(guess);
         keyframe.entityName = World.name(guess);
      }

      return keyframe;
   }

   @Override
   public KeyframeCreatePopup<AimKeyframe> createPopup() {
      return null;
   }

   @Override
   public Class<? extends KeyframeChange> keyframeChangeType() {
      return null;
   }
}
