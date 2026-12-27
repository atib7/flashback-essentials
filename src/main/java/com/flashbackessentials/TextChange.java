package com.flashbackessentials;

import com.moulberry.flashback.keyframe.change.KeyframeChange;
import com.moulberry.flashback.keyframe.handler.KeyframeHandler;

public final class TextChange implements KeyframeChange {
   public String text;
   public int align;
   public double x;
   public double y;
   public double z;
   public float yaw;
   public float pitch;
   public float roll;
   public float size;
   public float[] color;
   public boolean shadow;
   public boolean background;
   public float[] backgroundColor;
   public boolean throughBlocks;
   public boolean worldLight;
   public boolean bothSides;
   public float reveal;
   public boolean faceCamera;
   public double number;
   public int numberStyle;
   public int decimals;
   public float depth;
   public float[] sideColor = new float[]{0.35F, 0.35F, 0.35F};
   public boolean sideAuto = true;
   public String font = "";
   public String fontName = "";
   public int letters = -1;
   public int animIn;
   public int animOut;
   public float animSeconds = 0.6F;
   public boolean wave;
   public float waveHeight = 1.5F;
   public boolean outline;
   public float[] outlineColor = new float[]{0.0F, 0.0F, 0.0F};
   public float animAlpha = 1.0F;
   public float animDx;
   public float animDy;
   public float animScale = 1.0F;
   public float letterProgress = -1.0F;
   public float shownSeconds;

   static TextChange of(TextKeyframe k) {
      TextChange c = new TextChange();
      c.text = k.text;
      c.align = k.align;
      c.x = k.x;
      c.y = k.y;
      c.z = k.z;
      c.yaw = k.yaw;
      c.pitch = k.pitch;
      c.roll = k.roll;
      c.size = k.size;
      c.color = (float[])k.color.clone();
      c.shadow = k.shadow;
      c.background = k.background;
      c.backgroundColor = (float[])k.backgroundColor.clone();
      c.throughBlocks = k.throughBlocks;
      c.worldLight = k.worldLight;
      c.bothSides = k.bothSides;
      c.reveal = k.reveal;
      c.faceCamera = k.faceCamera;
      c.number = k.number;
      c.numberStyle = k.numberStyle;
      c.decimals = k.decimals;
      c.depth = k.depth;
      c.sideColor = (float[])k.sideColor.clone();
      c.sideAuto = k.sideAuto;
      c.font = k.font == null ? "" : k.font;
      c.fontName = k.fontName == null ? "" : k.fontName;
      c.animIn = k.animIn;
      c.animOut = k.animOut;
      c.animSeconds = k.animSeconds;
      c.wave = k.wave;
      c.waveHeight = k.waveHeight;
      c.outline = k.outline;
      c.outlineColor = (float[])k.outlineColor.clone();
      return c;
   }

   @Override
   public void apply(KeyframeHandler keyframeHandler) {
   }

   @Override
   public KeyframeChange interpolate(KeyframeChange to, double amount) {
      TextChange o = (TextChange)to;
      TextChange c = this.copyDiscrete(amount < 1.0 ? this : o);
      float t = (float)amount;
      c.x = this.x + (o.x - this.x) * amount;
      c.y = this.y + (o.y - this.y) * amount;
      c.z = this.z + (o.z - this.z) * amount;
      c.yaw = lerpDegrees(this.yaw, o.yaw, t);
      c.pitch = lerp(this.pitch, o.pitch, t);
      c.roll = lerpDegrees(this.roll, o.roll, t);
      c.size = lerp(this.size, o.size, t);
      c.color = lerp(this.color, o.color, t);
      c.backgroundColor = lerp(this.backgroundColor, o.backgroundColor, t);
      c.reveal = lerp(this.reveal, o.reveal, t);
      c.number = this.number + (o.number - this.number) * amount;
      c.depth = lerp(this.depth, o.depth, t);
      c.sideColor = lerp(this.sideColor, o.sideColor, t);
      c.outlineColor = lerp(this.outlineColor, o.outlineColor, t);
      c.waveHeight = lerp(this.waveHeight, o.waveHeight, t);
      return c;
   }

   TextChange copyDiscrete(TextChange from) {
      TextChange c = new TextChange();
      c.text = from.text;
      c.align = from.align;
      c.shadow = from.shadow;
      c.background = from.background;
      c.throughBlocks = from.throughBlocks;
      c.worldLight = from.worldLight;
      c.bothSides = from.bothSides;
      c.font = from.font;
      c.fontName = from.fontName;
      c.faceCamera = from.faceCamera;
      c.numberStyle = from.numberStyle;
      c.decimals = from.decimals;
      c.sideAuto = from.sideAuto;
      c.animIn = from.animIn;
      c.animOut = from.animOut;
      c.animSeconds = from.animSeconds;
      c.wave = from.wave;
      c.outline = from.outline;
      return c;
   }

   static float lerp(float a, float b, float t) {
      return a + (b - a) * t;
   }

   static float lerpDegrees(float a, float b, float t) {
      float diff = ((b - a) % 360.0F + 540.0F) % 360.0F - 180.0F;
      return a + diff * t;
   }

   static float[] lerp(float[] a, float[] b, float t) {
      float[] r = new float[a.length];

      for (int i = 0; i < a.length; i++) {
         r[i] = lerp(a[i], b[i], t);
      }

      return r;
   }
}
