package com.flashbackessentials;

import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.state.KeyframeTrack;
import com.moulberry.flashback.state.RealTimeMapping;
import java.util.Map.Entry;

public final class TextAnimation {
   public static final int NONE = 0;
   public static final int FADE = 1;
   public static final int SLIDE_UP = 2;
   public static final int SLIDE_DOWN = 3;
   public static final int SLIDE_LEFT = 4;
   public static final int SLIDE_RIGHT = 5;
   public static final int POP = 6;
   public static final int WAVE = 7;
   public static final String[] NAMES = new String[]{"None", "Fade", "Slide up", "Slide down", "Slide left", "Slide right", "Pop", "Letters wave in"};
   public static final String[] OUT_NAMES = new String[]{"None", "Fade", "Slide up", "Slide down", "Slide left", "Slide right", "Pop", "Letters wave out"};
   private static final float SLIDE = 14.0F;
   private static final float LETTER_SPAN = 3.0F;

   private TextAnimation() {
   }

   static void apply(KeyframeTrack track, double tick, RealTimeMapping realTime, TextChange text) {
      if (!track.keyframesByTick.isEmpty()) {
         Entry<Integer, Keyframe> first = track.keyframesByTick.firstEntry();
         Entry<Integer, Keyframe> last = track.keyframesByTick.lastEntry();
         if (first.getValue() instanceof TextKeyframe in && last.getValue() instanceof TextKeyframe out) {
            double now = seconds(realTime, tick);
            double elapsed = now - seconds(realTime, first.getKey().intValue());
            double remaining = seconds(realTime, last.getKey().intValue()) - now;
            text.shownSeconds = (float)Math.max(0.0, elapsed);
            if (in.animIn != 0 && elapsed < in.animSeconds && in.animSeconds > 0.001F) {
               style(in.animIn, (float)Math.max(0.0, elapsed / in.animSeconds), text, false);
            } else if (out.animOut != 0 && remaining < out.animSeconds && out.animSeconds > 0.001F && first.getKey() < last.getKey()) {
               style(out.animOut, (float)Math.max(0.0, remaining / out.animSeconds), text, true);
            }
         }
      }
   }

   private static double seconds(RealTimeMapping realTime, double tick) {
      return (realTime != null ? realTime.getRealTime((float)tick) : tick) / 20.0;
   }

   private static void style(int style, float p, TextChange t, boolean out) {
      p = Math.max(0.0F, Math.min(1.0F, p));
      float e = easeOutCubic(p);
      switch (style) {
         case 1:
            t.animAlpha *= p;
            break;
         case 2:
            t.animAlpha *= p;
            t.animDy += (out ? -1 : 1) * 14.0F * (1.0F - e);
            break;
         case 3:
            t.animAlpha *= p;
            t.animDy -= (out ? -1 : 1) * 14.0F * (1.0F - e);
            break;
         case 4:
            t.animAlpha *= p;
            t.animDx += (out ? -1 : 1) * 14.0F * 2.0F * (1.0F - e);
            break;
         case 5:
            t.animAlpha *= p;
            t.animDx -= (out ? -1 : 1) * 14.0F * 2.0F * (1.0F - e);
            break;
         case 6:
            t.animScale = t.animScale * Math.max(0.001F, easeOutBack(p));
            t.animAlpha = t.animAlpha * Math.min(1.0F, p * 3.0F);
            break;
         case 7:
            t.letterProgress = p;
      }
   }

   static float letterAlpha(TextChange t, int k, int n) {
      return t.letterProgress < 0.0F ? 1.0F : letterLocal(t, k, n);
   }

   static float letterDy(TextChange t, int k, int n) {
      float dy = 0.0F;
      if (t.letterProgress >= 0.0F) {
         float local = letterLocal(t, k, n);
         dy += (1.0F - easeOutBack(local)) * 7.0F;
      }

      if (t.wave) {
         dy += (float)Math.sin(t.shownSeconds * 6.0 - k * 0.55) * t.waveHeight;
      }

      return dy;
   }

   static boolean perLetter(TextChange t) {
      return t.letterProgress >= 0.0F || t.wave && Math.abs(t.waveHeight) > 0.01F;
   }

   private static float letterLocal(TextChange t, int k, int n) {
      float slots = Math.max(1, n) + 3.0F - 1.0F;
      return Math.max(0.0F, Math.min(1.0F, (t.letterProgress * slots - k) / 3.0F));
   }

   static float easeOutCubic(float x) {
      float f = 1.0F - x;
      return 1.0F - f * f * f;
   }

   static float easeOutBack(float x) {
      float c1 = 1.70158F;
      float c3 = c1 + 1.0F;
      float f = x - 1.0F;
      return 1.0F + c3 * f * f * f + c1 * f * f;
   }
}
