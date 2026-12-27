package com.flashbackessentials.dof;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.google.gson.annotations.JsonAdapter;
import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.KeyframeType;
import com.moulberry.flashback.keyframe.change.KeyframeChange;
import com.moulberry.flashback.keyframe.interpolation.InterpolationType;
import com.moulberry.flashback.spline.CatmullRom;
import com.moulberry.flashback.spline.Hermite;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.function.Function;

@JsonAdapter(DofKeyframe.Adapter.class)
public class DofKeyframe extends Keyframe {
   public static final int FOCUS_SUBJECT = 0;
   public static final int FOCUS_DISTANCE = 1;
   public static final int FOCUS_AUTO = 2;
   public int focus = 0;
   public String entity = "";
   public String entityName = "";
   public float focusHeight = 0.9F;
   public float distance = 8.0F;
   public float autoSpeed = 0.3F;
   public float fStop = 2.8F;
   public float maxBlur = 3.0F;
   public int blades = 0;
   public float squeeze = 1.0F;
   public float glow = 0.3F;
   public boolean foreground = true;
   public boolean zoom = true;
   public float tilt = 0.0F;
   public float tiltCenter = 0.45F;
   public float tiltWidth = 0.1F;
   public float tiltAngle = 0.0F;

   @Override
   public KeyframeType<?> keyframeType() {
      return DofKeyframeType.INSTANCE;
   }

   @Override
   public Keyframe copy() {
      DofKeyframe c = new DofKeyframe();
      c.interpolationType(this.interpolationType());
      copyInto(this, c);
      return c;
   }

   static void copyInto(DofKeyframe from, DofKeyframe to) {
      to.focus = from.focus;
      to.entity = from.entity;
      to.entityName = from.entityName;
      to.focusHeight = from.focusHeight;
      to.distance = from.distance;
      to.autoSpeed = from.autoSpeed;
      copyLens(from, to);
   }

   static void copyLens(DofKeyframe from, DofKeyframe to) {
      to.fStop = from.fStop;
      to.maxBlur = from.maxBlur;
      to.blades = from.blades;
      to.squeeze = from.squeeze;
      to.glow = from.glow;
      to.foreground = from.foreground;
      to.zoom = from.zoom;
      to.tilt = from.tilt;
      to.tiltCenter = from.tiltCenter;
      to.tiltWidth = from.tiltWidth;
      to.tiltAngle = from.tiltAngle;
   }

   @Override
   public KeyframeChange createChange() {
      return DofChange.of(this);
   }

   @Override
   public KeyframeChange createSmoothInterpolatedChange(Keyframe p1, Keyframe p2, Keyframe p3, float t0, float t1, float t2, float t3, float amount) {
      DofKeyframe k1 = (DofKeyframe)p1;
      DofKeyframe k2 = (DofKeyframe)p2;
      DofKeyframe k3 = (DofKeyframe)p3;
      float time1 = t1 - t0;
      float time2 = t2 - t0;
      float time3 = t3 - t0;
      DofChange c = DofChange.of(k1);
      c.focusTo(DofChange.Focus.of(k2), amount * amount * (3.0F - 2.0F * amount));
      c.stops = CatmullRom.value(stops(this), stops(k1), stops(k2), stops(k3), time1, time2, time3, amount);
      c.maxBlur = Math.max(0.0F, CatmullRom.value(this.maxBlur, k1.maxBlur, k2.maxBlur, k3.maxBlur, time1, time2, time3, amount));
      c.squeeze = Math.max(0.2F, CatmullRom.value(this.squeeze, k1.squeeze, k2.squeeze, k3.squeeze, time1, time2, time3, amount));
      c.glow = clamp01(CatmullRom.value(this.glow, k1.glow, k2.glow, k3.glow, time1, time2, time3, amount));
      c.tilt = clamp01(CatmullRom.value(this.tilt, k1.tilt, k2.tilt, k3.tilt, time1, time2, time3, amount));
      c.tiltCenter = CatmullRom.value(this.tiltCenter, k1.tiltCenter, k2.tiltCenter, k3.tiltCenter, time1, time2, time3, amount);
      c.tiltWidth = Math.max(0.0F, CatmullRom.value(this.tiltWidth, k1.tiltWidth, k2.tiltWidth, k3.tiltWidth, time1, time2, time3, amount));
      c.tiltAngle = CatmullRom.value(this.tiltAngle, k1.tiltAngle, k2.tiltAngle, k3.tiltAngle, time1, time2, time3, amount);
      return c;
   }

   @Override
   public KeyframeChange createHermiteInterpolatedChange(Map<Float, Keyframe> keyframes, float tick) {
      DofKeyframe left = null;
      DofKeyframe right = null;
      float leftTick = Float.NEGATIVE_INFINITY;
      float rightTick = Float.POSITIVE_INFINITY;

      for (Entry<Float, Keyframe> e : keyframes.entrySet()) {
         if (e.getKey() <= tick && e.getKey() > leftTick) {
            leftTick = e.getKey();
            left = (DofKeyframe)e.getValue();
         }

         if (e.getKey() > tick && e.getKey() < rightTick) {
            rightTick = e.getKey();
            right = (DofKeyframe)e.getValue();
         }
      }

      DofChange c = DofChange.of(left != null ? left : this);
      if (left != null && right != null && rightTick > leftTick) {
         float t = (tick - leftTick) / (rightTick - leftTick);
         c.focusTo(DofChange.Focus.of(right), t * t * (3.0F - 2.0F * t));
      }

      c.stops = (float)Hermite.value(values(keyframes, k -> (double)stops(k)), tick);
      c.maxBlur = Math.max(0.0F, (float)Hermite.value(values(keyframes, k -> (double)k.maxBlur), tick));
      c.squeeze = Math.max(0.2F, (float)Hermite.value(values(keyframes, k -> (double)k.squeeze), tick));
      c.glow = clamp01((float)Hermite.value(values(keyframes, k -> (double)k.glow), tick));
      c.tilt = clamp01((float)Hermite.value(values(keyframes, k -> (double)k.tilt), tick));
      c.tiltCenter = (float)Hermite.value(values(keyframes, k -> (double)k.tiltCenter), tick);
      c.tiltWidth = Math.max(0.0F, (float)Hermite.value(values(keyframes, k -> (double)k.tiltWidth), tick));
      c.tiltAngle = (float)Hermite.value(values(keyframes, k -> (double)k.tiltAngle), tick);
      return c;
   }

   static float stops(DofKeyframe k) {
      return (float)(2.0 * Math.log(Math.max(0.5F, k.fStop)) / Math.log(2.0));
   }

   static float clamp01(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   private static Map<Float, Double> values(Map<Float, Keyframe> keyframes, Function<DofKeyframe, Double> value) {
      Map<Float, Double> map = new HashMap<>();
      keyframes.forEach((tick, k) -> map.put(tick, value.apply((DofKeyframe)k)));
      return map;
   }

   @Override
   public void renderEditKeyframe(Consumer<Consumer<Keyframe>> update) {
      DofEditor.draw(this, update);
   }

   public JsonObject toJson() {
      JsonObject o = lensJson(this);
      o.addProperty("type", "flashbackessentials:depth_of_field");
      o.addProperty("focus", this.focus);
      o.addProperty("entity", this.entity);
      o.addProperty("entity_name", this.entityName);
      o.addProperty("focus_height", this.focusHeight);
      o.addProperty("distance", this.distance);
      o.addProperty("auto_speed", this.autoSpeed);
      return o;
   }

   static JsonObject lensJson(DofKeyframe k) {
      JsonObject o = new JsonObject();
      o.addProperty("f_stop", k.fStop);
      o.addProperty("max_blur", k.maxBlur);
      o.addProperty("blades", k.blades);
      o.addProperty("squeeze", k.squeeze);
      o.addProperty("glow", k.glow);
      o.addProperty("foreground", k.foreground);
      o.addProperty("zoom", k.zoom);
      o.addProperty("tilt", k.tilt);
      o.addProperty("tilt_center", k.tiltCenter);
      o.addProperty("tilt_width", k.tiltWidth);
      o.addProperty("tilt_angle", k.tiltAngle);
      return o;
   }

   static void readLens(JsonObject o, DofKeyframe k) {
      if (o.has("f_stop")) {
         k.fStop = Math.max(0.5F, Math.min(64.0F, o.get("f_stop").getAsFloat()));
      }

      if (o.has("max_blur")) {
         k.maxBlur = Math.max(0.0F, Math.min(20.0F, o.get("max_blur").getAsFloat()));
      }

      if (o.has("blades")) {
         k.blades = Math.max(0, Math.min(12, o.get("blades").getAsInt()));
      }

      if (o.has("squeeze")) {
         k.squeeze = Math.max(0.2F, Math.min(4.0F, o.get("squeeze").getAsFloat()));
      }

      if (o.has("glow")) {
         k.glow = clamp01(o.get("glow").getAsFloat());
      }

      if (o.has("foreground")) {
         k.foreground = o.get("foreground").getAsBoolean();
      }

      if (o.has("zoom")) {
         k.zoom = o.get("zoom").getAsBoolean();
      }

      if (o.has("tilt")) {
         k.tilt = clamp01(o.get("tilt").getAsFloat());
      }

      if (o.has("tilt_center")) {
         k.tiltCenter = o.get("tilt_center").getAsFloat();
      }

      if (o.has("tilt_width")) {
         k.tiltWidth = Math.max(0.0F, o.get("tilt_width").getAsFloat());
      }

      if (o.has("tilt_angle")) {
         k.tiltAngle = o.get("tilt_angle").getAsFloat();
      }
   }

   public static DofKeyframe read(JsonObject o, JsonDeserializationContext context) {
      DofKeyframe k = new DofKeyframe();
      readLens(o, k);
      if (o.has("focus")) {
         k.focus = Math.max(0, Math.min(2, o.get("focus").getAsInt()));
      }

      if (o.has("entity")) {
         k.entity = o.get("entity").getAsString();
      }

      if (o.has("entity_name")) {
         k.entityName = o.get("entity_name").getAsString();
      }

      if (o.has("focus_height")) {
         k.focusHeight = clamp01(o.get("focus_height").getAsFloat());
      }

      if (o.has("distance")) {
         k.distance = Math.max(0.1F, o.get("distance").getAsFloat());
      }

      if (o.has("auto_speed")) {
         k.autoSpeed = Math.max(0.0F, o.get("auto_speed").getAsFloat());
      }

      JsonElement interpolation = o.get("interpolation_type");
      if (interpolation != null && !interpolation.isJsonNull() && context != null) {
         k.interpolationType(context.deserialize(interpolation, InterpolationType.class));
      }

      return k;
   }

   public static class Adapter implements JsonSerializer<DofKeyframe>, JsonDeserializer<DofKeyframe> {
      public JsonElement serialize(DofKeyframe src, Type typeOfSrc, JsonSerializationContext context) {
         JsonObject object = src.toJson();
         object.add("interpolation_type", context.serialize(src.interpolationType()));
         return object;
      }

      public DofKeyframe deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
         return DofKeyframe.read(json.getAsJsonObject(), context);
      }
   }
}
