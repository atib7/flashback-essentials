package com.flashbackessentials.camera;

import com.moulberry.flashback.keyframe.change.KeyframeChange;
import com.moulberry.flashback.keyframe.handler.KeyframeHandler;
import java.util.Objects;

public final class AimChange implements KeyframeChange {
   public String entity;
   public float height;
   public float smoothing;
   public boolean dolly;
   public float dollyHeight;
   public AimChange to;
   public float t;

   static AimChange of(AimKeyframe k) {
      AimChange c = new AimChange();
      c.entity = k.entity;
      c.height = k.height;
      c.smoothing = k.smoothing;
      c.dolly = k.dolly;
      c.dollyHeight = k.dollyHeight;
      return c;
   }

   @Override
   public void apply(KeyframeHandler handler) {
   }

   @Override
   public KeyframeChange interpolate(KeyframeChange to, double amount) {
      if (to instanceof AimChange other) {
         float t = (float)amount;
         if (this.to == null && other.to == null && Objects.equals(this.entity, other.entity)) {
            AimChange c = this.copy();
            c.height = this.height + (other.height - this.height) * t;
            c.smoothing = this.smoothing + (other.smoothing - this.smoothing) * t;
            c.dollyHeight = this.dollyHeight + (other.dollyHeight - this.dollyHeight) * t;
            return c;
         } else {
            AimChange c = this.copy();
            c.to = other;
            c.t = t;
            return c;
         }
      } else {
         return this;
      }
   }

   AimChange copy() {
      AimChange c = new AimChange();
      c.entity = this.entity;
      c.height = this.height;
      c.smoothing = this.smoothing;
      c.dolly = this.dolly;
      c.dollyHeight = this.dollyHeight;
      return c;
   }
}
