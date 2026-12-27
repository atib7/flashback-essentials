package com.flashbackessentials.camera;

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

@JsonAdapter(AimKeyframe.Adapter.class)
public class AimKeyframe extends Keyframe {
   public String entity = "";
   public String entityName = "";
   public float height = 0.8F;
   public float smoothing = 0.15F;
   public boolean dolly = false;
   public float dollyHeight = 4.0F;

   @Override
   public KeyframeType<?> keyframeType() {
      return AimKeyframeType.INSTANCE;
   }

   @Override
   public Keyframe copy() {
      AimKeyframe c = new AimKeyframe();
      c.interpolationType(this.interpolationType());
      c.entity = this.entity;
      c.entityName = this.entityName;
      c.height = this.height;
      c.smoothing = this.smoothing;
      c.dolly = this.dolly;
      c.dollyHeight = this.dollyHeight;
      return c;
   }

   @Override
   public KeyframeChange createChange() {
      return AimChange.of(this);
   }

   @Override
   public KeyframeChange createSmoothInterpolatedChange(Keyframe p1, Keyframe p2, Keyframe p3, float t0, float t1, float t2, float t3, float amount) {
      AimKeyframe k1 = (AimKeyframe)p1;
      AimKeyframe k2 = (AimKeyframe)p2;
      AimKeyframe k3 = (AimKeyframe)p3;
      float time1 = t1 - t0;
      float time2 = t2 - t0;
      float time3 = t3 - t0;
      AimChange c = AimChange.of(k1);
      if (!k1.entity.equals(k2.entity)) {
         c.to = AimChange.of(k2);
         c.t = amount;
         return c;
      } else {
         c.height = CatmullRom.value(this.height, k1.height, k2.height, k3.height, time1, time2, time3, amount);
         c.smoothing = Math.max(0.0F, CatmullRom.value(this.smoothing, k1.smoothing, k2.smoothing, k3.smoothing, time1, time2, time3, amount));
         c.dollyHeight = Math.max(0.1F, CatmullRom.value(this.dollyHeight, k1.dollyHeight, k2.dollyHeight, k3.dollyHeight, time1, time2, time3, amount));
         return c;
      }
   }

   @Override
   public KeyframeChange createHermiteInterpolatedChange(Map<Float, Keyframe> keyframes, float tick) {
      AimKeyframe left = null;
      float leftTick = Float.NEGATIVE_INFINITY;

      for (Entry<Float, Keyframe> e : keyframes.entrySet()) {
         if (e.getKey() <= tick && e.getKey() > leftTick) {
            leftTick = e.getKey();
            left = (AimKeyframe)e.getValue();
         }
      }

      AimChange c = AimChange.of(left != null ? left : this);
      c.height = (float)Hermite.value(values(keyframes, k -> (double)k.height), tick);
      c.smoothing = Math.max(0.0F, (float)Hermite.value(values(keyframes, k -> (double)k.smoothing), tick));
      c.dollyHeight = Math.max(0.1F, (float)Hermite.value(values(keyframes, k -> (double)k.dollyHeight), tick));
      return c;
   }

   private static Map<Float, Double> values(Map<Float, Keyframe> keyframes, Function<AimKeyframe, Double> value) {
      Map<Float, Double> map = new HashMap<>();
      keyframes.forEach((tick, k) -> map.put(tick, value.apply((AimKeyframe)k)));
      return map;
   }

   @Override
   public void renderEditKeyframe(Consumer<Consumer<Keyframe>> update) {
      AimEditor.draw(this, update);
   }

   public JsonObject toJson() {
      JsonObject o = new JsonObject();
      o.addProperty("type", "flashbackessentials:camera_aim");
      o.addProperty("entity", this.entity);
      o.addProperty("entity_name", this.entityName);
      o.addProperty("height", this.height);
      o.addProperty("smoothing", this.smoothing);
      o.addProperty("dolly", this.dolly);
      o.addProperty("dolly_height", this.dollyHeight);
      return o;
   }

   public static AimKeyframe read(JsonObject o, JsonDeserializationContext context) {
      AimKeyframe k = new AimKeyframe();
      if (o.has("entity")) {
         k.entity = o.get("entity").getAsString();
      }

      if (o.has("entity_name")) {
         k.entityName = o.get("entity_name").getAsString();
      }

      if (o.has("height")) {
         k.height = o.get("height").getAsFloat();
      }

      if (o.has("smoothing")) {
         k.smoothing = Math.max(0.0F, o.get("smoothing").getAsFloat());
      }

      if (o.has("dolly")) {
         k.dolly = o.get("dolly").getAsBoolean();
      }

      if (o.has("dolly_height")) {
         k.dollyHeight = Math.max(0.1F, o.get("dolly_height").getAsFloat());
      }

      JsonElement interpolation = o.get("interpolation_type");
      if (interpolation != null && !interpolation.isJsonNull() && context != null) {
         k.interpolationType(context.deserialize(interpolation, InterpolationType.class));
      }

      return k;
   }

   public static class Adapter implements JsonSerializer<AimKeyframe>, JsonDeserializer<AimKeyframe> {
      public JsonElement serialize(AimKeyframe src, Type typeOfSrc, JsonSerializationContext context) {
         JsonObject object = src.toJson();
         object.add("interpolation_type", context.serialize(src.interpolationType()));
         return object;
      }

      public AimKeyframe deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
         return AimKeyframe.read(json.getAsJsonObject(), context);
      }
   }
}
