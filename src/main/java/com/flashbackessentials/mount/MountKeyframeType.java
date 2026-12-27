package com.flashbackessentials.mount;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.KeyframeType;
import com.moulberry.flashback.keyframe.KeyframeType.KeyframeCreatePopup;
import com.moulberry.flashback.keyframe.change.KeyframeChange;
import com.moulberry.flashback.state.KeyframeTrack;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

public final class MountKeyframeType implements KeyframeType<MountKeyframe> {
   public static final MountKeyframeType INSTANCE = new MountKeyframeType();
   public static final String ID = "flashbacktext:camera_mount";
   public static final String ICON = "\ue04b";
   private static KeyframeTrack creatingIn;
   private static int creatingAt;

   private MountKeyframeType() {
   }

   public static void creating(@Nullable KeyframeTrack track, int tick) {
      creatingIn = track;
      creatingAt = tick;
   }

   @Override
   public String icon() {
      return "\ue04b";
   }

   @Override
   public String name() {
      return "Camera Mount";
   }

   @Override
   public String id() {
      return "flashbacktext:camera_mount";
   }

   public MountKeyframe createDirect() {
      KeyframeTrack track = creatingIn;
      if (track != null && track.keyframeType == this && !track.keyframesByTick.isEmpty()) {
         Entry<Integer, Keyframe> near = track.keyframesByTick.floorEntry(creatingAt);
         if (near == null) {
            near = track.keyframesByTick.ceilingEntry(creatingAt);
         }

         if (near != null && near.getValue() instanceof MountKeyframe previous) {
            return (MountKeyframe)previous.copy();
         }
      }

      MountKeyframe keyframe = new MountKeyframe();
      Entity guess = guessEntity();
      if (guess != null) {
         MountPresets.target(keyframe, guess);
         MountPresets.apply(keyframe, guess instanceof PlayerEntity ? 0 : 4);
      }

      return keyframe;
   }

   @Nullable
   public static Entity guessEntity() {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.world == null) {
         return null;
      } else {
         UUID selected = ReplayUI.getSelectedEntity();
         if (selected != null) {
            Entity e = MountCamera.find(selected.toString());
            if (e != null) {
               return e;
            }
         }

         Entity spectated = Flashback.getSpectatingPlayer();
         if (spectated != null) {
            return spectated;
         } else {
            Entity nearest = null;
            double best = Double.MAX_VALUE;
            Vec3d camera = client.gameRenderer.getCamera().getCameraPos();

            for (PlayerEntity p : client.world.getPlayers()) {
               if (p != client.player) {
                  double d = p.squaredDistanceTo(camera);
                  if (d < best) {
                     best = d;
                     nearest = p;
                  }
               }
            }

            return nearest;
         }
      }
   }

   @Override
   public KeyframeCreatePopup<MountKeyframe> createPopup() {
      return null;
   }

   @Override
   public Class<? extends KeyframeChange> keyframeChangeType() {
      return null;
   }
}
