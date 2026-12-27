package com.flashbackessentials.camera;

import com.flashbackessentials.FlashbackEssentials;
import com.flashbackessentials.FrameTime;
import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import com.moulberry.flashback.state.KeyframeTrack;
import net.minecraft.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

public final class AimCamera {
   private static Vector3d smoothTarget;
   private static double smoothTime = Double.NaN;
   public static float lastFov = 70.0F;
   public static float dollyFov = Float.NaN;
   public static double lastDistance = Double.NaN;
   private static boolean warned;

   private AimCamera() {
   }

   @Nullable
   public static AimCamera.Aim compute(Vector3d camera, float cameraFov) {
      lastFov = cameraFov;
      lastDistance = Double.NaN;
      dollyFov = Float.NaN;
      if (!Flashback.isInReplay()) {
         return null;
      } else {
         try {
            AimChange change = activeChange();
            if (change == null) {
               smoothTarget = null;
               return null;
            } else {
               float partial = World.partial();
               Vector3d target = point(change, partial);
               if (change.to != null) {
                  Vector3d other = point(change.to, partial);
                  if (target == null) {
                     target = other;
                  } else if (other != null) {
                     target = new Vector3d(target).lerp(other, Math.max(0.0F, Math.min(1.0F, change.t)));
                  }
               }

               if (target == null) {
                  return null;
               } else {
                  target = smooth(target, change.smoothing);
                  Vector3d d = new Vector3d(target).sub(camera);
                  double distance = d.length();
                  lastDistance = distance;
                  if (distance < 0.05) {
                     return null;
                  } else {
                     float yaw = (float)Math.toDegrees(Math.atan2(-d.x, d.z));
                     float pitch = (float)Math.toDegrees(-Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
                     float fov = Float.NaN;
                     if (change.dolly && change.dollyHeight > 0.05F) {
                        fov = (float)Math.toDegrees(2.0 * Math.atan(change.dollyHeight / 2.0F / distance));
                        fov = Math.max(1.0F, Math.min(170.0F, fov));
                     }

                     dollyFov = fov;
                     return new AimCamera.Aim(yaw, pitch, fov);
                  }
               }
            }
         } catch (Throwable var11) {
            if (!warned) {
               warned = true;
               FlashbackEssentials.LOGGER.error("Camera Aim failed", var11);
            }

            return null;
         }
      }
   }

   public static float currentViewHeight() {
      return Double.isNaN(lastDistance) ? 4.0F : (float)(2.0 * lastDistance * Math.tan(Math.toRadians(lastFov) / 2.0));
   }

   @Nullable
   private static Vector3d point(AimChange change, float partial) {
      Entity e = World.find(change.entity);
      return e == null ? null : World.position(e, partial).add(0.0, World.height(e) * change.height, 0.0);
   }

   private static Vector3d smooth(Vector3d target, float lag) {
      EditorState state = EditorStateManager.getCurrent();
      double now = state == null ? Double.NaN : FrameTime.tick(state) / 20.0;
      double dt = now - smoothTime;
      smoothTime = now;
      if (!(lag < 0.01F) && smoothTarget != null && !Double.isNaN(dt) && !(dt < 0.0) && !(dt > 1.0)) {
         double a = 1.0 - Math.exp(-dt / lag);
         smoothTarget = new Vector3d(smoothTarget).lerp(target, a);
         return new Vector3d(smoothTarget);
      } else {
         smoothTarget = new Vector3d(target);
         return target;
      }
   }

   @Nullable
   private static AimChange activeChange() {
      EditorState state = EditorStateManager.getCurrent();
      if (state == null) {
         return null;
      } else {
         double tick = FrameTime.tick(state);
         if (Double.isNaN(tick)) {
            return null;
         } else {
            long stamp = state.acquireRead();

            try {
               EditorScene scene = state.getCurrentScene(stamp);

               for (KeyframeTrack track : scene.keyframeTracks) {
                  if (track.enabled
                     && track.keyframeType == AimKeyframeType.INSTANCE
                     && !track.keyframesByTick.isEmpty()
                     && !(tick < track.keyframesByTick.firstKey().intValue())
                     && !(tick > track.keyframesByTick.lastKey().intValue())) {
                     if (track.keyframesByTick.size() == 1) {
                        return AimChange.of((AimKeyframe)track.keyframesByTick.firstEntry().getValue());
                     }

                     if (track.createKeyframeChange((float)tick, FrameTime.realTime(state)) instanceof AimChange change) {
                        return change;
                     }
                  }
               }

               return null;
            } finally {
               state.release(stamp);
            }
         }
      }
   }

   public record Aim(float yaw, float pitch, float fov) {
   }
}
