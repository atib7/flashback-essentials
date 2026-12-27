package com.flashbackessentials.camera;

import com.flashbackessentials.mount.MountCamera;
import com.flashbackessentials.ui.EssentialsUi;
import com.moulberry.flashback.combo_options.TrackingBodyPart;
import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.impl.TrackEntityKeyframe;
import imgui.moulberry90.ImGui;
import java.util.function.Consumer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3d;

public final class TrackEntityMatch {
   private TrackEntityMatch() {
   }

   public static void row(TrackEntityKeyframe keyframe, Consumer<Consumer<Keyframe>> update) {
      float width = ImGui.calcItemWidth();
      float gap = ImGui.getStyle().getItemInnerSpacingX();
      float each = (width - gap) / 2.0F;
      if (ImGui.button("Position##fbeTrackMatchPos", each, 0.0F)) {
         match(keyframe, false, update);
      }

      ImGui.setItemTooltip(
         EssentialsUi.esc("Sets Position Offset so the camera stays where it is now\nTurn this track off, fly the camera there, then press this")
      );
      ImGui.sameLine(0.0F, gap);
      if (ImGui.button("Position + Angle##fbeTrackMatchView", each, 0.0F)) {
         match(keyframe, true, update);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Also sets Yaw Offset, Pitch Offset and Roll,\nso it looks the way the camera looks now"));
      ImGui.sameLine(0.0F, gap);
      ImGui.textUnformatted("Match Camera");
   }

   private static void match(TrackEntityKeyframe k, boolean angle, Consumer<Consumer<Keyframe>> update) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.world != null && client.player != null) {
         Entity entity = k.target == null ? null : MountCamera.find(k.target.toString());
         if (entity == null) {
            ReplayUI.setInfoOverlay("The tracked entity isn't here at the playhead");
         } else {
            float partial = client.getRenderTickCounter().getTickProgress(true);
            Vec3d limb;
            float baseYaw;
            float basePitch;
            if (k.trackingBodyPart == TrackingBodyPart.HEAD) {
               limb = entity.getCameraPosVec(partial);
               if (entity instanceof LivingEntity living) {
                  baseYaw = MathHelper.lerpAngleDegrees(partial, living.lastHeadYaw, living.headYaw);
                  basePitch = living.getPitch(partial);
               } else {
                  baseYaw = entity.getHeadYaw();
                  basePitch = entity.getPitch();
               }
            } else if (k.trackingBodyPart == TrackingBodyPart.BODY) {
               limb = entity.getLerpedPos(partial).add(0.0, entity.getHeight() * 0.5F, 0.0);
               baseYaw = entity instanceof LivingEntity living ? MathHelper.lerpAngleDegrees(partial, living.lastBodyYaw, living.bodyYaw) : entity.getYaw();
               basePitch = 0.0F;
            } else {
               limb = entity.getLerpedPos(partial);
               baseYaw = 0.0F;
               basePitch = 0.0F;
            }

            float yawOffset = k.yawOffset;
            float pitchOffset = k.pitchOffset;
            float roll = k.roll;
            if (angle) {
               float[] view = CurrentView.angles();
               yawOffset = MathHelper.wrapDegrees(view[0] - baseYaw);
               pitchOffset = view[1] - basePitch * (float)Math.cos(Math.toRadians(yawOffset));
               roll = view[2];
            }

            float yaw = baseYaw + yawOffset;
            float pitch = basePitch * (float)Math.cos(Math.toRadians(yawOffset)) + pitchOffset;
            Vector3d view = new Vector3d(k.viewOffset);
            view.rotateX(Math.toRadians(-pitch));
            view.rotateY(Math.toRadians(180.0F - yaw));
            Vec3d camera = CurrentView.position();
            double x = camera.x - limb.x - view.x;
            double y = camera.y - limb.y - view.y;
            double z = camera.z - limb.z - view.z;
            float newYaw = yawOffset;
            float newPitch = pitchOffset;
            float newRoll = roll;
            update.accept(f -> {
               TrackEntityKeyframe t = (TrackEntityKeyframe)f;
               t.positionOffset.set(x, y, z);
               if (angle) {
                  t.yawOffset = newYaw;
                  t.pitchOffset = newPitch;
                  t.roll = newRoll;
               }
            });
         }
      }
   }
}
