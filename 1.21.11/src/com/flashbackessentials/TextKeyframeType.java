package com.flashbackessentials;

import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.KeyframeType;
import com.moulberry.flashback.keyframe.KeyframeType.KeyframeCreatePopup;
import com.moulberry.flashback.keyframe.change.KeyframeChange;
import com.moulberry.flashback.state.KeyframeTrack;
import java.util.Map.Entry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

public final class TextKeyframeType implements KeyframeType<TextKeyframe> {
   public static final TextKeyframeType INSTANCE = new TextKeyframeType();
   public static final String ID = "flashbacktext:text";
   public static final String ICON = "\ue262";
   private static KeyframeTrack creatingIn;
   private static int creatingAt;

   private TextKeyframeType() {
   }

   public static void creating(@Nullable KeyframeTrack track, int tick) {
      creatingIn = track;
      creatingAt = tick;
   }

   @Override
   public String icon() {
      return "\ue262";
   }

   @Override
   public String name() {
      return "Text";
   }

   @Override
   public String id() {
      return "flashbacktext:text";
   }

   public TextKeyframe createDirect() {
      KeyframeTrack track = creatingIn;
      if (track != null && track.keyframeType == this && !track.keyframesByTick.isEmpty()) {
         Entry<Integer, Keyframe> near = track.keyframesByTick.floorEntry(creatingAt);
         if (near == null) {
            near = track.keyframesByTick.ceilingEntry(creatingAt);
         }

         if (near != null && near.getValue() instanceof TextKeyframe previous) {
            return (TextKeyframe)previous.copy();
         }
      }

      TextKeyframe keyframe = new TextKeyframe();
      placeInFrontOfCamera(keyframe);
      return keyframe;
   }

   @Override
   public KeyframeCreatePopup<TextKeyframe> createPopup() {
      return null;
   }

   @Override
   public Class<? extends KeyframeChange> keyframeChangeType() {
      return null;
   }

   static void placeInFrontOfCamera(TextKeyframe keyframe) {
      Camera camera = MinecraftClient.getInstance().gameRenderer.getCamera();
      Vec3d at = camera.getCameraPos().add(Vec3d.fromPolar(camera.getPitch(), camera.getYaw()).multiply(4.0));
      keyframe.x = at.x;
      keyframe.y = at.y;
      keyframe.z = at.z;
      faceCamera(keyframe);
   }

   static void faceCamera(TextKeyframe keyframe) {
      Camera camera = MinecraftClient.getInstance().gameRenderer.getCamera();
      keyframe.yaw = camera.getYaw();
      keyframe.pitch = camera.getPitch();
      keyframe.roll = 0.0F;
   }
}
