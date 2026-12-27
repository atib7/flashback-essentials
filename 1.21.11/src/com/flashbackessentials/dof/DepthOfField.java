package com.flashbackessentials.dof;

import com.flashbackessentials.EssentialsSettings;
import com.flashbackessentials.FlashbackEssentials;
import com.flashbackessentials.FrameTime;
import com.flashbackessentials.WorldTextRenderer;
import com.flashbackessentials.camera.World;
import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import com.moulberry.flashback.state.KeyframeTrack;
import java.util.Optional;
import net.minecraft.block.ShapeContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3fc;

public final class DepthOfField {
   static final float LENS = 0.206F;
   static final float DEFAULT_TAN2 = 0.4903F;
   static final float TILT_FADE = 0.2F;
   private static DepthOfField.Params frame;
   private static boolean textDeferred;
   public static double lastFocus = Double.NaN;
   public static String blocked;
   private static double autoInv = Double.NaN;
   private static double autoTime = Double.NaN;
   private static long autoNanos;
   private static double autoThisFrame = Double.NaN;
   private static boolean warned;

   private DepthOfField() {
   }

   public static void beforeLevel(Camera camera, Matrix4f projection) {
      frame = null;
      textDeferred = false;
      autoThisFrame = Double.NaN;

      try {
         frame = compute(camera, projection);
      } catch (Throwable var3) {
         if (!warned) {
            warned = true;
            FlashbackEssentials.LOGGER.error("Depth of Field failed", var3);
         }
      }

      if (frame == null) {
         lastFocus = Double.NaN;
      }

      textDeferred = frame != null && EssentialsSettings.get().dofKeepTextSharp;
   }

   public static boolean textDeferred() {
      return textDeferred;
   }

   public static void afterLevel(Camera camera, Matrix4f view, Matrix4f projection) {
      DepthOfField.Params p = frame;
      frame = null;
      if (p != null) {
         DofRenderer.render(projection, p);
      }

      if (textDeferred) {
         textDeferred = false;
         WorldTextRenderer.renderAfterBlur(camera, view);
      }
   }

   @Nullable
   private static DepthOfField.Params compute(Camera camera, Matrix4f projection) {
      blocked = null;
      if (!Flashback.isInReplay()) {
         return null;
      } else {
         DofChange c = activeChange();
         if (c == null) {
            return null;
         } else if (DofRenderer.failed()) {
            blocked = "Couldn't draw the blur on this computer (see the log)";
            return null;
         } else {
            double inv = 1.0 / focusDistance(c.focus, camera);
            if (c.focusTo != null) {
               inv += (1.0 / focusDistance(c.focusTo, camera) - inv) * c.t;
            }

            lastFocus = 1.0 / inv;
            float tan2 = 0.4903F;
            if (c.zoom) {
               float m11 = projection.m11();
               tan2 = m11 > 0.01F ? 1.0F / (m11 * m11) : 0.4903F;
            }

            float k = 0.206F / (c.fStop() * Math.max(tan2, 5.0E-4F));
            EssentialsSettings s = EssentialsSettings.get();
            boolean exporting = Flashback.isExporting();
            return new DepthOfField.Params(
               (float)inv,
               k,
               c.maxBlur / 100.0F,
               c.foreground,
               c.blades,
               c.squeeze,
               c.glow,
               c.tilt,
               c.tiltCenter,
               c.tiltWidth,
               (float)Math.toRadians(c.tiltAngle),
               s.dofShowFocus && !exporting,
               exporting ? 2 : Math.max(0, Math.min(2, s.dofQuality))
            );
         }
      }
   }

   private static double focusDistance(DofChange.Focus f, Camera camera) {
      if (f.mode() == 1) {
         return Math.max(0.05, (double)f.distance());
      } else if (f.mode() == 2) {
         if (Double.isNaN(autoThisFrame)) {
            autoThisFrame = smoothAuto(centreDistance(camera), f.autoSpeed());
         }

         return autoThisFrame;
      } else {
         Entity e = World.find(f.entity());
         if (e == null) {
            return Math.max(0.05, (double)f.distance());
         } else {
            Vector3d p = World.position(e, World.partial()).add(0.0, World.height(e) * f.height(), 0.0);
            Vec3d cam = camera.getCameraPos();
            Vector3fc look = camera.getHorizontalPlane();
            double along = (p.x - cam.x) * look.x() + (p.y - cam.y) * look.y() + (p.z - cam.z) * look.z();
            return Math.max(0.05, along);
         }
      }
   }

   public static double subjectDistance(Entity e, float height) {
      Camera camera = MinecraftClient.getInstance().gameRenderer.getCamera();
      Vector3d p = World.position(e, World.partial()).add(0.0, World.height(e) * height, 0.0);
      Vec3d cam = camera.getCameraPos();
      return Math.max(0.05, p.distance(cam.x, cam.y, cam.z));
   }

   public static double centreDistance(Camera camera) {
      MinecraftClient client = MinecraftClient.getInstance();
      ClientWorld level = client.world;
      double reach = 512.0;
      if (level == null) {
         return reach;
      } else {
         Vec3d from = camera.getCameraPos();
         Vector3fc look = camera.getHorizontalPlane();
         Vec3d dir = new Vec3d(look.x(), look.y(), look.z());
         Vec3d to = from.add(dir.multiply(reach));
         double best = reach;
         HitResult hit = level.raycast(new RaycastContext(from, to, ShapeType.OUTLINE, FluidHandling.NONE, ShapeContext.absent()));
         if (hit.getType() != Type.MISS) {
            best = hit.getPos().distanceTo(from);
         }

         Entity skipCamera = camera.getFocusedEntity();
         Entity skipViewer = client.player;

         for (Entity e : level.getEntities()) {
            if (e != skipCamera && e != skipViewer && !e.isSpectator() && !e.isInvisible()) {
               Optional<Vec3d> on = e.getBoundingBox().expand(0.1).raycast(from, to);
               if (on.isPresent()) {
                  best = Math.min(best, on.get().distanceTo(from));
               }
            }
         }

         return Math.max(0.05, best);
      }
   }

   private static double smoothAuto(double target, float lag) {
      double inv = 1.0 / target;
      long nanos = System.nanoTime();
      EditorState state = EditorStateManager.getCurrent();
      boolean playing = Flashback.isExporting() || Flashback.getReplayServer() != null && !Flashback.getReplayServer().replayPaused;
      double dt;
      if (playing && state != null) {
         double now = FrameTime.tick(state) / 20.0;
         dt = now - autoTime;
         autoTime = now;
      } else {
         dt = autoNanos == 0L ? Double.NaN : (nanos - autoNanos) / 1.0E9;
         autoTime = Double.NaN;
      }

      autoNanos = nanos;
      if (!(lag < 0.01F) && !Double.isNaN(autoInv) && !Double.isNaN(dt) && !(dt < 0.0) && !(dt > 1.0)) {
         autoInv = autoInv + (inv - autoInv) * (1.0 - Math.exp(-dt / lag));
      } else {
         autoInv = inv;
      }

      return 1.0 / Math.max(autoInv, 1.0E-6);
   }

   @Nullable
   private static DofChange activeChange() {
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
                     && track.keyframeType == DofKeyframeType.INSTANCE
                     && !track.keyframesByTick.isEmpty()
                     && !(tick < track.keyframesByTick.firstKey().intValue())
                     && !(tick > track.keyframesByTick.lastKey().intValue())) {
                     if (track.keyframesByTick.size() == 1) {
                        return DofChange.of((DofKeyframe)track.keyframesByTick.firstEntry().getValue());
                     }

                     if (track.createKeyframeChange((float)tick, FrameTime.realTime(state)) instanceof DofChange change) {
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

   public record Params(
      float invFocus,
      float kFrac,
      float maxFrac,
      boolean foreground,
      int blades,
      float squeeze,
      float glow,
      float tilt,
      float tiltCenter,
      float tiltWidth,
      float tiltAngle,
      boolean showFocus,
      int quality
   ) {
   }
}
