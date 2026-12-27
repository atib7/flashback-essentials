package com.flashbackessentials;

import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import org.joml.Vector3d;

public final class SmoothJoins {
   private SmoothJoins() {
   }

   public static boolean enabled() {
      EditorState state = EditorStateManager.getCurrent();
      return state == null || ((GuideSettings)state.replayVisuals).flashbacktext$smoothJoins();
   }

   public static float value(float p0, float p1, float p2, float p3, float time1, float time2, float time3, float amount) {
      double h = time2 - time1;
      if (h <= 0.0) {
         return p1;
      } else {
         double m1 = slope(p0, p1, p2, 0.0, time1, time2);
         double m2 = slope(p1, p2, p3, time1, time2, time3);
         return (float)hermite(p1, p2, m1, m2, h, amount);
      }
   }

   public static double steady(double p0, double p1, double p2, double p3, float time1, float time2, float time3, float amount) {
      double h = time2 - time1;
      if (h <= 0.0) {
         return p1;
      } else {
         double d1 = (p2 - p1) / h;
         double m1 = steadySlope(p0, p1, time1, d1);
         double m2 = steadySlope(p3, p2, time3 - time2, d1, true);
         return hermite(p1, p2, m1, m2, h, amount);
      }
   }

   private static double steadySlope(double p0, double p1, double left, double d1) {
      return left <= 1.0E-6 ? 0.0 : limit((p1 - p0) / left, d1);
   }

   private static double steadySlope(double p3, double p2, double right, double d1, boolean after) {
      return right <= 1.0E-6 ? 0.0 : limit(d1, (p3 - p2) / right);
   }

   private static double limit(double a, double b) {
      if (a * b <= 0.0) {
         return 0.0;
      } else {
         double m = (a + b) / 2.0;
         double cap = 3.0 * Math.min(Math.abs(a), Math.abs(b));
         return Math.signum(m) * Math.min(Math.abs(m), cap);
      }
   }

   public static float degrees(float p0, float p1, float p2, float p3, float time1, float time2, float time3, float amount) {
      float q0 = wrap(p0);
      float q1 = q0 + wrap(p1 - p0);
      float q2 = q1 + wrap(p2 - p1);
      float q3 = q2 + wrap(p3 - p2);
      return value(q0, q1, q2, q3, time1, time2, time3, amount);
   }

   public static Vector3d position(Vector3d p0, Vector3d p1, Vector3d p2, Vector3d p3, float time1, float time2, float time3, float amount) {
      double h = time2 - time1;
      return h <= 0.0
         ? new Vector3d(p1)
         : new Vector3d(
            hermite(p1.x, p2.x, slope(p0.x, p1.x, p2.x, 0.0, time1, time2), slope(p1.x, p2.x, p3.x, time1, time2, time3), h, amount),
            hermite(p1.y, p2.y, slope(p0.y, p1.y, p2.y, 0.0, time1, time2), slope(p1.y, p2.y, p3.y, time1, time2, time3), h, amount),
            hermite(p1.z, p2.z, slope(p0.z, p1.z, p2.z, 0.0, time1, time2), slope(p1.z, p2.z, p3.z, time1, time2, time3), h, amount)
         );
   }

   private static double slope(double a, double b, double c, double ta, double tb, double tc) {
      double left = tb - ta;
      double right = tc - tb;
      return !(left <= 1.0E-6) && !(right <= 1.0E-6) ? ((b - a) / left * right + (c - b) / right * left) / (left + right) : 0.0;
   }

   private static double hermite(double p1, double p2, double m1, double m2, double h, double s) {
      double s2 = s * s;
      double s3 = s2 * s;
      return (2.0 * s3 - 3.0 * s2 + 1.0) * p1 + (s3 - 2.0 * s2 + s) * h * m1 + (-2.0 * s3 + 3.0 * s2) * p2 + (s3 - s2) * h * m2;
   }

   private static float wrap(float degrees) {
      float d = degrees % 360.0F;
      if (d >= 180.0F) {
         d -= 360.0F;
      }

      if (d < -180.0F) {
         d += 360.0F;
      }

      return d;
   }
}
