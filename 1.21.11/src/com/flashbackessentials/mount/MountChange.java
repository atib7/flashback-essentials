package com.flashbackessentials.mount;

import com.moulberry.flashback.keyframe.change.KeyframeChange;
import com.moulberry.flashback.keyframe.handler.KeyframeHandler;
import java.util.Objects;

public final class MountChange implements KeyframeChange {
   public String entity;
   public String entityName;
   public int point;
   public float right;
   public float up;
   public float forward;
   public float yaw;
   public float pitch;
   public float roll;
   public boolean hideHead;
   public boolean levelHorizon;
   public float smoothing;
   public MountChange to;
   public float t;

   static MountChange of(MountKeyframe k) {
      MountChange c = new MountChange();
      c.entity = k.entity;
      c.entityName = k.entityName;
      c.point = k.point;
      c.right = k.right;
      c.up = k.up;
      c.forward = k.forward;
      c.yaw = k.yaw;
      c.pitch = k.pitch;
      c.roll = k.roll;
      c.hideHead = k.hideHead;
      c.levelHorizon = k.levelHorizon;
      c.smoothing = k.smoothing;
      return c;
   }

   @Override
   public void apply(KeyframeHandler handler) {
   }

   @Override
   public KeyframeChange interpolate(KeyframeChange to, double amount) {
      if (to instanceof MountChange other) {
         float t = (float)amount;
         if (to == null && other.to == null && Objects.equals(this.entity, other.entity) && this.point == other.point) {
            MountChange c = new MountChange();
            c.entity = this.entity;
            c.entityName = this.entityName;
            c.point = this.point;
            c.hideHead = this.hideHead;
            c.levelHorizon = this.levelHorizon;
            c.right = this.right + (other.right - this.right) * t;
            c.up = this.up + (other.up - this.up) * t;
            c.forward = this.forward + (other.forward - this.forward) * t;
            c.yaw = this.yaw + wrap(other.yaw - this.yaw) * t;
            c.pitch = this.pitch + (other.pitch - this.pitch) * t;
            c.roll = this.roll + wrap(other.roll - this.roll) * t;
            c.smoothing = this.smoothing + (other.smoothing - this.smoothing) * t;
            return c;
         } else {
            MountChange c = this.copy();
            c.to = other;
            c.t = t;
            return c;
         }
      } else {
         return this;
      }
   }

   MountChange copy() {
      MountChange c = new MountChange();
      c.entity = this.entity;
      c.entityName = this.entityName;
      c.point = this.point;
      c.right = this.right;
      c.up = this.up;
      c.forward = this.forward;
      c.yaw = this.yaw;
      c.pitch = this.pitch;
      c.roll = this.roll;
      c.hideHead = this.hideHead;
      c.levelHorizon = this.levelHorizon;
      c.smoothing = this.smoothing;
      c.to = this.to;
      c.t = this.t;
      return c;
   }

   private static float wrap(float degrees) {
      degrees %= 360.0F;
      if (degrees > 180.0F) {
         degrees -= 360.0F;
      }

      if (degrees < -180.0F) {
         degrees += 360.0F;
      }

      return degrees;
   }
}
