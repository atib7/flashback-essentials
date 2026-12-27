package com.flashbackessentials.mixin;

import com.flashbackessentials.camera.AimCamera;
import com.flashbackessentials.mount.MountCamera;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Camera.class})
public abstract class MountCameraMixin {
   @Shadow
   @Final
   private Quaternionf rotation;
   @Shadow
   @Final
   private Vector3f horizontalPlane;
   @Shadow
   @Final
   private Vector3f verticalPlane;
   @Shadow
   @Final
   private Vector3f diagonalPlane;
   @Shadow
   private float pitch;
   @Shadow
   private float yaw;
   @Shadow
   private boolean thirdPerson;
   @Shadow
   private Vec3d pos;

   @Shadow
   protected abstract void setPos(Vec3d var1);

   @Inject(
      method = {"update"},
      at = {@At("TAIL")}
   )
   private void flashbacktext$mount(World area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickDelta, CallbackInfo ci) {
      boolean moved = false;
      MountCamera.Pose pose = MountCamera.pose(tickDelta);
      if (pose != null) {
         this.setPos(pose.pos());
         this.rotation.set(pose.rotation());
         this.yaw = pose.yaw();
         this.pitch = pose.pitch();
         moved = true;
         MinecraftClient client = MinecraftClient.getInstance();
         if (client.player != null && focusedEntity == client.player) {
            Vec3d at = pose.pos().subtract(0.0, client.player.getStandingEyeHeight(), 0.0);
            if (client.player.getEntityPos().squaredDistanceTo(at) > 1.0E-6) {
               client.player.refreshPositionAndAngles(at.x, at.y, at.z, pose.yaw(), pose.pitch());
            }
         }
      }

      AimCamera.Aim aim = AimCamera.compute(new Vector3d(this.pos.x, this.pos.y, this.pos.z), AimCamera.lastFov);
      if (aim != null) {
         this.yaw = aim.yaw();
         this.pitch = aim.pitch();
         this.rotation.rotationYXZ((float) Math.PI - this.yaw * (float) (Math.PI / 180.0), -this.pitch * (float) (Math.PI / 180.0), 0.0F);
         moved = true;
      }

      if (moved) {
         this.horizontalPlane.set(0.0F, 0.0F, -1.0F).rotate(this.rotation);
         this.verticalPlane.set(0.0F, 1.0F, 0.0F).rotate(this.rotation);
         this.diagonalPlane.set(-1.0F, 0.0F, 0.0F).rotate(this.rotation);
      }
   }
}
