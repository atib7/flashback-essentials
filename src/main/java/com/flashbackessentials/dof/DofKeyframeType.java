package com.flashbackessentials.dof;

import com.flashbackessentials.camera.World;
import com.flashbackessentials.mount.MountKeyframeType;
import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.KeyframeType;
import com.moulberry.flashback.keyframe.KeyframeType.KeyframeCreatePopup;
import com.moulberry.flashback.keyframe.change.KeyframeChange;
import com.moulberry.flashback.state.KeyframeTrack;
import java.util.Map.Entry;
import net.minecraft.entity.Entity;
import org.jetbrains.annotations.Nullable;

public final class DofKeyframeType implements KeyframeType<DofKeyframe> {
   public static final DofKeyframeType INSTANCE = new DofKeyframeType();
   public static final String ID = "flashbackessentials:depth_of_field";
   public static final String ICON = "\ue3b4";
   private static KeyframeTrack creatingIn;
   private static int creatingAt;

   private DofKeyframeType() {
   }

   public static void creating(@Nullable KeyframeTrack track, int tick) {
      creatingIn = track;
      creatingAt = tick;
   }

   @Override
   public String icon() {
      return "\ue3b4";
   }

   @Override
   public String name() {
      return "Depth of Field";
   }

   @Override
   public String id() {
      return "flashbackessentials:depth_of_field";
   }

   public DofKeyframe createDirect() {
      KeyframeTrack track = creatingIn;
      if (track != null && track.keyframeType == this && !track.keyframesByTick.isEmpty()) {
         Entry<Integer, Keyframe> near = track.keyframesByTick.floorEntry(creatingAt);
         if (near == null) {
            near = track.keyframesByTick.ceilingEntry(creatingAt);
         }

         if (near != null && near.getValue() instanceof DofKeyframe previous) {
            return (DofKeyframe)previous.copy();
         }
      }

      DofKeyframe keyframe = new DofKeyframe();
      DofPresets.applyDefault(keyframe);
      Entity guess = MountKeyframeType.guessEntity();
      if (guess != null) {
         keyframe.entity = World.uuid(guess);
         keyframe.entityName = World.name(guess);
      } else {
         keyframe.focus = 2;
      }

      return keyframe;
   }

   @Override
   public KeyframeCreatePopup<DofKeyframe> createPopup() {
      return null;
   }

   @Override
   public Class<? extends KeyframeChange> keyframeChangeType() {
      return null;
   }
}
