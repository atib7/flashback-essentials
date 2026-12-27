package com.flashbackessentials.mount;

import com.flashbackessentials.FlashbackEssentials;
import com.flashbackessentials.FrameTime;
import com.flashbackessentials.camera.CurrentView;
import com.flashbackessentials.mixin.LivingRendererInvoker;
import com.flashbackessentials.mixin.ModelPartAccessor;
import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import com.moulberry.flashback.state.KeyframeTrack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.ModelWithHead;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class MountCamera {
   public static boolean capturing;
   public static Entity hideHeadOf;
   private static MountChange active;
   private static Entity activeEntity;
   private static boolean warned;
   private static Vec3d smoothPos;
   private static Quaternionf smoothRot;
   private static double smoothTime = Double.NaN;

   private MountCamera() {
   }

   @Nullable
   public static MountCamera.Pose pose(float tickDelta) {
      active = null;
      activeEntity = null;
      hideHeadOf = null;
      if (!Flashback.isInReplay()) {
         return null;
      } else {
         MountChange change = activeChange();
         if (change == null) {
            return null;
         } else {
            Entity entity = find(change.entity);
            if (entity == null) {
               return null;
            } else {
               active = change;
               activeEntity = entity;

               try {
                  float delta = MinecraftClient.getInstance().getRenderTickCounter().getTickProgress(false);
                  MountCamera.Pose pose = blended(entity, change, delta, 0);
                  if (pose == null) {
                     return null;
                  } else {
                     pose = smooth(pose, change);
                     Entity headOf = headToHide(change, 0);
                     if (headOf != null && pose.pos().squaredDistanceTo(headOf.getCameraPosVec(delta)) < 0.36) {
                        hideHeadOf = headOf;
                     }

                     return pose;
                  }
               } catch (Throwable var6) {
                  if (!warned) {
                     warned = true;
                     FlashbackEssentials.LOGGER.error("Camera Mount couldn't follow {}", entity, var6);
                  }

                  return null;
               }
            }
         }
      }
   }

   private static MountCamera.Pose smooth(MountCamera.Pose target, MountChange change) {
      float lag = change.to == null ? change.smoothing : change.smoothing + (change.to.smoothing - change.smoothing) * Math.max(0.0F, Math.min(1.0F, change.t));
      EditorState state = EditorStateManager.getCurrent();
      double now = state == null ? Double.NaN : FrameTime.tick(state) / 20.0;
      double dt = now - smoothTime;
      boolean snap = lag < 0.01F || smoothPos == null || Double.isNaN(dt) || dt < 0.0 || dt > 1.0;
      smoothTime = now;
      if (snap) {
         smoothPos = target.pos();
         smoothRot = new Quaternionf(target.rotation());
         return target;
      } else {
         float a = (float)(1.0 - Math.exp(-dt / lag));
         smoothPos = smoothPos.lerp(target.pos(), a);
         smoothRot = new Quaternionf(smoothRot).slerp(target.rotation(), a);
         Vector3f look = new Vector3f(0.0F, 0.0F, -1.0F).rotate(smoothRot);
         float yaw = (float)Math.toDegrees(Math.atan2(-look.x, look.z));
         float pitch = (float)Math.toDegrees(Math.asin(Math.max(-1.0F, Math.min(1.0F, -look.y))));
         return new MountCamera.Pose(smoothPos, new Quaternionf(smoothRot), yaw, pitch);
      }
   }

   @Nullable
   private static MountCamera.Pose blended(Entity entity, MountChange change, float tickDelta, int depth) {
      MountCamera.Pose here = compute(entity, change, tickDelta);
      if (change.to != null && depth <= 8) {
         Entity otherEntity = find(change.to.entity);
         if (otherEntity == null) {
            return here;
         } else {
            MountCamera.Pose there = blended(otherEntity, change.to, tickDelta, depth + 1);
            if (there == null) {
               return here;
            } else {
               float t = Math.max(0.0F, Math.min(1.0F, change.t));
               Vec3d pos = here.pos().lerp(there.pos(), t);
               Quaternionf rotation = new Quaternionf(here.rotation()).slerp(there.rotation(), t);
               Vector3f look = new Vector3f(0.0F, 0.0F, -1.0F).rotate(rotation);
               float yaw = (float)Math.toDegrees(Math.atan2(-look.x, look.z));
               float pitch = (float)Math.toDegrees(Math.asin(Math.max(-1.0F, Math.min(1.0F, -look.y))));
               return new MountCamera.Pose(pos, rotation, yaw, pitch);
            }
         }
      } else {
         return here;
      }
   }

   @Nullable
   private static Entity headToHide(MountChange change, int depth) {
      if (change.hideHead && change.point == 0 || change.point == 2) {
         Entity e = find(change.entity);
         if (e != null) {
            return e;
         }
      }

      return change.to != null && depth < 8 ? headToHide(change.to, depth + 1) : null;
   }

   @Nullable
   private static MountChange activeChange() {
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
                     && track.keyframeType == MountKeyframeType.INSTANCE
                     && !track.keyframesByTick.isEmpty()
                     && !(tick < track.keyframesByTick.firstKey().intValue())
                     && !(tick > track.keyframesByTick.lastKey().intValue())) {
                     if (track.keyframesByTick.size() == 1) {
                        return MountChange.of((MountKeyframe)track.keyframesByTick.firstEntry().getValue());
                     }

                     if (track.createKeyframeChange((float)tick, FrameTime.realTime(state)) instanceof MountChange change) {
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

   @Nullable
   public static Entity find(String uuid) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.world != null && uuid != null && !uuid.isEmpty()) {
         for (Entity e : client.world.getEntities()) {
            if (e.getUuidAsString().equals(uuid)) {
               return e;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static MountCamera.Pose compute(Entity entity, MountChange c, float tickDelta) {
      MountCamera.Frame f = frame(entity, c.point, c.levelHorizon, tickDelta);
      float scale = f.scale();
      Vector3f right = f.right();
      Vector3f up = f.up();
      Vector3f forward = f.forward();
      Vec3d pos = f.origin()
         .add(right.x * c.right * scale, right.y * c.right * scale, right.z * c.right * scale)
         .add(up.x * c.up * scale, up.y * c.up * scale, up.z * c.up * scale)
         .add(forward.x * c.forward * scale, forward.y * c.forward * scale, forward.z * c.forward * scale);
      Quaternionf rotation = new Quaternionf(f.base())
         .rotateY((float)Math.toRadians(-c.yaw))
         .rotateX((float)Math.toRadians(-c.pitch))
         .rotateZ((float)Math.toRadians(c.roll));
      Vector3f look = new Vector3f(0.0F, 0.0F, -1.0F).rotate(rotation);
      float yaw = (float)Math.toDegrees(Math.atan2(-look.x, look.z));
      float pitch = (float)Math.toDegrees(Math.asin(Math.max(-1.0F, Math.min(1.0F, -look.y))));
      return new MountCamera.Pose(pos, rotation, yaw, pitch);
   }

   @Nullable
   public static float[] match(MountKeyframe k, boolean angle) {
      Entity entity = find(k.entity);
      if (entity == null) {
         return null;
      } else {
         float delta = MinecraftClient.getInstance().getRenderTickCounter().getTickProgress(false);
         MountCamera.Frame f = frame(entity, k.point, k.levelHorizon, delta);
         Vec3d d = CurrentView.position().subtract(f.origin());
         float s = f.scale() == 0.0F ? 1.0F : f.scale();
         float right = (float)(d.x * f.right().x + d.y * f.right().y + d.z * f.right().z) / s;
         float up = (float)(d.x * f.up().x + d.y * f.up().y + d.z * f.up().z) / s;
         float forward = (float)(d.x * f.forward().x + d.y * f.forward().y + d.z * f.forward().z) / s;
         float yaw = k.yaw;
         float pitch = k.pitch;
         float roll = k.roll;
         if (angle) {
            Quaternionf relative = new Quaternionf(f.base()).conjugate().mul(CurrentView.cameraRotation());
            Vector3f e = relative.getEulerAnglesYXZ(new Vector3f());
            yaw = MathHelper.wrapDegrees(-((float)Math.toDegrees(e.y)));
            pitch = -((float)Math.toDegrees(e.x));
            roll = MathHelper.wrapDegrees((float)Math.toDegrees(e.z));
         }

         return new float[]{right, up, forward, yaw, pitch, roll};
      }
   }

   private static MountCamera.Frame frame(Entity entity, int point, boolean levelHorizon, float tickDelta) {
      Vec3d base = entity.getLerpedPos(tickDelta);
      float scale = 1.0F;
      Matrix4f part = point == 2 ? null : capturePart(entity, point, tickDelta);
      Vec3d origin;
      Vector3f forward;
      Vector3f up;
      if (part != null) {
         Vector3f pivot = part.transformPosition(new Vector3f());
         origin = base.add(pivot.x, pivot.y, pivot.z);
         forward = part.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F));
         up = part.transformDirection(new Vector3f(0.0F, -1.0F, 0.0F));
         scale = forward.length();
         forward.normalize();
         up.normalize();
      } else {
         origin = base.add(0.0, entity.getStandingEyeHeight(), 0.0);
         Quaternionf q = new Quaternionf()
            .rotationYXZ((float) Math.PI - (float)Math.toRadians(entity.getYaw(tickDelta)), -((float)Math.toRadians(entity.getPitch(tickDelta))), 0.0F);
         forward = new Vector3f(0.0F, 0.0F, -1.0F).rotate(q);
         up = new Vector3f(0.0F, 1.0F, 0.0F).rotate(q);
      }

      Vector3f right = new Vector3f(forward).cross(up).normalize();
      up = new Vector3f(right).cross(forward).normalize();
      Quaternionf rotation;
      if (levelHorizon) {
         float yaw = (float)Math.toDegrees(Math.atan2(-forward.x, forward.z));
         float pitch = (float)Math.toDegrees(Math.asin(Math.max(-1.0F, Math.min(1.0F, -forward.y))));
         rotation = new Quaternionf().rotationYXZ((float) Math.PI - (float)Math.toRadians(yaw), -((float)Math.toRadians(pitch)), 0.0F);
      } else {
         Vector3f back = new Vector3f(forward).negate();
         rotation = new Quaternionf().setFromNormalized(new Matrix3f(right, up, back));
      }

      return new MountCamera.Frame(origin, right, up, forward, scale, rotation);
   }

   @Nullable
   private static Matrix4f capturePart(Entity entity, int point, float tickDelta) {
      MinecraftClient client = MinecraftClient.getInstance();
      EntityRenderer renderer = client.getEntityRenderDispatcher().getRenderer(entity);
      if (renderer instanceof LivingEntityRenderer<?, ?, ?> living) {
         EntityModel model = living.getModel();
         ModelPart target = point == 1
            ? (model instanceof BipedEntityModel<?> biped ? biped.body : null)
            : (model instanceof ModelWithHead withHead ? withHead.getHead() : null);
         if (target == null) {
            return null;
         } else {
            List<ModelPart> path = new ArrayList<>();
            if (!pathTo(model.getRootPart(), target, path)) {
               return null;
            } else {
               capturing = true;

               Matrix4f var22;
               try {
                  LivingEntityRenderState state = (LivingEntityRenderState)renderer.getAndUpdateRenderState(entity, tickDelta);
                  MatrixStack stack = new MatrixStack();
                  Vec3d offset = renderer.getPositionOffset(state);
                  stack.translate(offset.x, offset.y, offset.z);
                  if (state.isInPose(EntityPose.SLEEPING) && state.sleepingDirection != null) {
                     float eye = state.standingEyeHeight - 0.1F;
                     stack.translate(-state.sleepingDirection.getOffsetX() * eye, 0.0F, -state.sleepingDirection.getOffsetZ() * eye);
                  }

                  float scale = state.baseScale;
                  stack.scale(scale, scale, scale);
                  LivingRendererInvoker invoker = (LivingRendererInvoker)living;
                  invoker.flashbacktext$setupTransforms(state, stack, state.bodyYaw, scale);
                  stack.scale(-1.0F, -1.0F, 1.0F);
                  invoker.flashbacktext$scale(state, stack);
                  stack.translate(0.0F, -1.501F, 0.0F);
                  model.setAngles(state);

                  for (ModelPart part : path) {
                     part.applyTransform(stack);
                  }

                  var22 = new Matrix4f(stack.peek().getPositionMatrix());
               } finally {
                  capturing = false;
               }

               return var22;
            }
         }
      } else {
         return null;
      }
   }

   private static boolean pathTo(ModelPart from, ModelPart target, List<ModelPart> path) {
      path.add(from);
      if (from == target) {
         return true;
      } else {
         for (ModelPart child : ((ModelPartAccessor)(Object)from).flashbacktext$children().values()) {
            if (pathTo(child, target, path)) {
               return true;
            }
         }

         path.remove(path.size() - 1);
         return false;
      }
   }

   @Nullable
   public static Entity activeEntity() {
      return activeEntity;
   }

   record Frame(Vec3d origin, Vector3f right, Vector3f up, Vector3f forward, float scale, Quaternionf base) {
   }

   public record Pose(Vec3d pos, Quaternionf rotation, float yaw, float pitch) {
   }
}
