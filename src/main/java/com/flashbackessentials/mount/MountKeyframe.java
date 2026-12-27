package com.flashbackessentials.mount;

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

@JsonAdapter(MountKeyframe.Adapter.class)
public class MountKeyframe extends Keyframe {
   public static final int HEAD = 0;
   public static final int BODY = 1;
   public static final int ENTITY = 2;
   public String entity = "";
   public String entityName = "";
   public int point = 0;
   public float right;
   public float up = 0.25F;
   public float forward;
   public float yaw;
   public float pitch;
   public float roll;
   public boolean hideHead = true;
   public boolean levelHorizon;
   public int preset = 0;
   public float smoothing = 0.0F;

   @Override
   public KeyframeType<?> keyframeType() {
      return MountKeyframeType.INSTANCE;
   }

   @Override
   public Keyframe copy() {
      MountKeyframe c = new MountKeyframe();
      c.interpolationType(this.interpolationType());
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
      c.preset = this.preset;
      c.smoothing = this.smoothing;
      return c;
   }

   @Override
   public KeyframeChange createChange() {
      return MountChange.of(this);
   }

   @Override
   public KeyframeChange createSmoothInterpolatedChange(Keyframe p1, Keyframe p2, Keyframe p3, float t0, float t1, float t2, float t3, float amount) {
      MountKeyframe k1 = (MountKeyframe)p1;
      MountKeyframe k2 = (MountKeyframe)p2;
      MountKeyframe k3 = (MountKeyframe)p3;
      float time1 = t1 - t0;
      float time2 = t2 - t0;
      float time3 = t3 - t0;
      MountChange c = MountChange.of(k1);
      c.right = CatmullRom.value(this.right, k1.right, k2.right, k3.right, time1, time2, time3, amount);
      c.up = CatmullRom.value(this.up, k1.up, k2.up, k3.up, time1, time2, time3, amount);
      c.forward = CatmullRom.value(this.forward, k1.forward, k2.forward, k3.forward, time1, time2, time3, amount);
      c.yaw = CatmullRom.degrees(this.yaw, k1.yaw, k2.yaw, k3.yaw, time1, time2, time3, amount);
      c.pitch = CatmullRom.value(this.pitch, k1.pitch, k2.pitch, k3.pitch, time1, time2, time3, amount);
      c.roll = CatmullRom.degrees(this.roll, k1.roll, k2.roll, k3.roll, time1, time2, time3, amount);
      c.smoothing = Math.max(0.0F, CatmullRom.value(this.smoothing, k1.smoothing, k2.smoothing, k3.smoothing, time1, time2, time3, amount));
      return c;
   }

   @Override
   public KeyframeChange createHermiteInterpolatedChange(Map<Float, Keyframe> keyframes, float tick) {
      MountKeyframe left = null;
      float leftTick = Float.NEGATIVE_INFINITY;

      for (Entry<Float, Keyframe> e : keyframes.entrySet()) {
         if (e.getKey() <= tick && e.getKey() > leftTick) {
            leftTick = e.getKey();
            left = (MountKeyframe)e.getValue();
         }
      }

      MountChange c = MountChange.of(left != null ? left : this);
      c.right = (float)Hermite.value(values(keyframes, k -> (double)k.right), tick);
      c.up = (float)Hermite.value(values(keyframes, k -> (double)k.up), tick);
      c.forward = (float)Hermite.value(values(keyframes, k -> (double)k.forward), tick);
      c.yaw = (float)Hermite.degrees(values(keyframes, k -> (double)k.yaw), tick);
      c.pitch = (float)Hermite.value(values(keyframes, k -> (double)k.pitch), tick);
      c.roll = (float)Hermite.degrees(values(keyframes, k -> (double)k.roll), tick);
      c.smoothing = Math.max(0.0F, (float)Hermite.value(values(keyframes, k -> (double)k.smoothing), tick));
      return c;
   }

   private static Map<Float, Double> values(Map<Float, Keyframe> keyframes, Function<MountKeyframe, Double> value) {
      Map<Float, Double> map = new HashMap<>();
      keyframes.forEach((tick, k) -> map.put(tick, value.apply((MountKeyframe)k)));
      return map;
   }

   @Override
   public void renderEditKeyframe(Consumer<Consumer<Keyframe>> update) {
      MountEditor.draw(this, update);
   }

   public JsonObject toJson() {
      JsonObject o = new JsonObject();
      o.addProperty("type", "flashbacktext:camera_mount");
      o.addProperty("entity", this.entity);
      o.addProperty("entity_name", this.entityName);
      o.addProperty("point", this.point);
      o.addProperty("right", this.right);
      o.addProperty("up", this.up);
      o.addProperty("forward", this.forward);
      o.addProperty("yaw", this.yaw);
      o.addProperty("pitch", this.pitch);
      o.addProperty("roll", this.roll);
      o.addProperty("hide_head", this.hideHead);
      o.addProperty("level_horizon", this.levelHorizon);
      o.addProperty("preset", this.preset);
      o.addProperty("smoothing", this.smoothing);
      return o;
   }

   public static MountKeyframe read(JsonObject o, JsonDeserializationContext context) {
      MountKeyframe k = new MountKeyframe();
      k.entity = string(o, "entity", "");
      k.entityName = string(o, "entity_name", "");
      k.point = o.has("point") ? o.get("point").getAsInt() : 0;
      k.right = number(o, "right", 0.0F);
      k.up = number(o, "up", 0.25F);
      k.forward = number(o, "forward", 0.0F);
      k.yaw = number(o, "yaw", 0.0F);
      k.pitch = number(o, "pitch", 0.0F);
      k.roll = number(o, "roll", 0.0F);
      k.hideHead = !o.has("hide_head") || o.get("hide_head").getAsBoolean();
      k.levelHorizon = o.has("level_horizon") && o.get("level_horizon").getAsBoolean();
      k.preset = o.has("preset") ? o.get("preset").getAsInt() : -1;
      k.smoothing = Math.max(0.0F, number(o, "smoothing", 0.0F));
      JsonElement interpolation = o.get("interpolation_type");
      if (interpolation != null && !interpolation.isJsonNull() && context != null) {
         k.interpolationType(context.deserialize(interpolation, InterpolationType.class));
      }

      return k;
   }

   private static String string(JsonObject o, String key, String fallback) {
      return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : fallback;
   }

   private static float number(JsonObject o, String key, float fallback) {
      return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsFloat() : fallback;
   }

   public static class Adapter implements JsonSerializer<MountKeyframe>, JsonDeserializer<MountKeyframe> {
      public JsonElement serialize(MountKeyframe src, Type typeOfSrc, JsonSerializationContext context) {
         JsonObject object = src.toJson();
         object.add("interpolation_type", context.serialize(src.interpolationType()));
         return object;
      }

      public MountKeyframe deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
         return MountKeyframe.read(json.getAsJsonObject(), context);
      }
   }
}
