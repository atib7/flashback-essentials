package com.flashbackessentials.dof;

import com.moulberry.flashback.keyframe.change.KeyframeChange;
import com.moulberry.flashback.keyframe.handler.KeyframeHandler;
import java.util.Objects;

public final class DofChange implements KeyframeChange {
   public DofChange.Focus focus;
   public DofChange.Focus focusTo;
   public float t;
   public float stops;
   public float maxBlur;
   public int blades;
   public float squeeze;
   public float glow;
   public boolean foreground;
   public boolean zoom;
   public float tilt;
   public float tiltCenter;
   public float tiltWidth;
   public float tiltAngle;

   static DofChange of(DofKeyframe k) {
      DofChange c = new DofChange();
      c.focus = DofChange.Focus.of(k);
      c.stops = DofKeyframe.stops(k);
      c.maxBlur = k.maxBlur;
      c.blades = k.blades;
      c.squeeze = k.squeeze;
      c.glow = k.glow;
      c.foreground = k.foreground;
      c.zoom = k.zoom;
      c.tilt = k.tilt;
      c.tiltCenter = k.tiltCenter;
      c.tiltWidth = k.tiltWidth;
      c.tiltAngle = k.tiltAngle;
      return c;
   }

   void focusTo(DofChange.Focus to, float t) {
      if (!to.equals(this.focus)) {
         this.focusTo = to;
         this.t = Math.max(0.0F, Math.min(1.0F, t));
      }
   }

   public float fStop() {
      return (float)Math.pow(2.0, this.stops / 2.0F);
   }

   @Override
   public void apply(KeyframeHandler handler) {
   }

   @Override
   public KeyframeChange interpolate(KeyframeChange to, double amount) {
      if (!(to instanceof DofChange other)) {
         return this;
      } else {
         float a = (float)amount;
         DofChange c = this.copy();
         if (this.focusTo == null && other.focusTo == null) {
            c.focusTo(other.focus, a);
         } else if (!Objects.equals(this.focus, other.focus) || this.focusTo != null) {
            c.focusTo(other.focusTo != null ? other.focusTo : other.focus, a);
         }

         c.stops = lerp(this.stops, other.stops, a);
         c.maxBlur = lerp(this.maxBlur, other.maxBlur, a);
         c.squeeze = lerp(this.squeeze, other.squeeze, a);
         c.glow = lerp(this.glow, other.glow, a);
         c.tilt = lerp(this.tilt, other.tilt, a);
         c.tiltCenter = lerp(this.tiltCenter, other.tiltCenter, a);
         c.tiltWidth = lerp(this.tiltWidth, other.tiltWidth, a);
         c.tiltAngle = lerp(this.tiltAngle, other.tiltAngle, a);
         return c;
      }
   }

   private static float lerp(float a, float b, float t) {
      return a + (b - a) * t;
   }

   DofChange copy() {
      DofChange c = new DofChange();
      c.focus = this.focus;
      c.focusTo = this.focusTo;
      c.t = this.t;
      c.stops = this.stops;
      c.maxBlur = this.maxBlur;
      c.blades = this.blades;
      c.squeeze = this.squeeze;
      c.glow = this.glow;
      c.foreground = this.foreground;
      c.zoom = this.zoom;
      c.tilt = this.tilt;
      c.tiltCenter = this.tiltCenter;
      c.tiltWidth = this.tiltWidth;
      c.tiltAngle = this.tiltAngle;
      return c;
   }

   public record Focus(int mode, String entity, float height, float distance, float autoSpeed) {
      static DofChange.Focus of(DofKeyframe k) {
         return new DofChange.Focus(k.focus, k.entity, k.focusHeight, k.distance, k.autoSpeed);
      }
   }
}
