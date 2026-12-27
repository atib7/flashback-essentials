package com.flashbackessentials.presets;

import com.google.gson.JsonObject;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import com.moulberry.flashback.visuals.ReplayVisuals;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class LensPresets {
   static final List<PresetDropdown.BuiltIn> FOV_BUILT_IN = List.of(
      new PresetDropdown.BuiltIn("Fisheye", "110°", fov(110.0F)),
      new PresetDropdown.BuiltIn("Minecraft default", "70°", fov(70.0F)),
      lens("Ultra wide", 14.0F),
      lens("Wide angle", 24.0F),
      lens("Cinematic", 35.0F),
      lens("Natural (like the eye)", 50.0F),
      lens("Close-up / portrait", 85.0F),
      lens("Telephoto", 135.0F),
      lens("Super telephoto", 200.0F),
      lens("Extreme close-up", 400.0F)
   );
   private static Float fovBeforePreview;
   public static final PresetDropdown FOV = new PresetDropdown(
      "flashbackessentialsFovPresets", "FOV presets", '\ue3af', new PresetStore("fov-presets.json", "fov"), () -> FOV_BUILT_IN, new PresetDropdown.Handler() {
         @Override
         public JsonObject capture() {
            ReplayVisuals v = LensPresets.visuals();
            return LensPresets.fov(v == null ? 70.0F : v.overrideFovAmount);
         }

         @Override
         public void apply(JsonObject data) {
            EditorState state = EditorStateManager.getCurrent();
            if (state != null && data.has("fov")) {
               LensPresets.fovBeforePreview = null;
               state.replayVisuals.overrideFov = true;
               state.replayVisuals.setFov(LensPresets.clampFov(data.get("fov").getAsFloat()));
               state.markDirty();
            }
         }

         @Override
         public void preview(JsonObject data) {
            ReplayVisuals v = LensPresets.visuals();
            if (v != null && data.has("fov")) {
               if (LensPresets.fovBeforePreview == null) {
                  LensPresets.fovBeforePreview = v.overrideFovAmount;
               }

               v.setFov(LensPresets.clampFov(data.get("fov").getAsFloat()));
            }
         }

         @Override
         public void endPreview() {
            ReplayVisuals v = LensPresets.visuals();
            if (v != null && LensPresets.fovBeforePreview != null) {
               v.setFov(LensPresets.fovBeforePreview);
            }

            LensPresets.fovBeforePreview = null;
         }

         @Override
         public Boolean matches(JsonObject data) {
            ReplayVisuals v = LensPresets.visuals();
            return v != null && v.overrideFov && data.has("fov") && Math.abs(v.overrideFovAmount - data.get("fov").getAsFloat()) < 0.05F;
         }

         @Override
         public String detail(JsonObject data) {
            return data.has("fov") ? String.format(Locale.ROOT, "%.1f°", data.get("fov").getAsFloat()) : "";
         }
      }, true, null, "Saves the current FOV", 330.0F
   );
   static final List<PresetDropdown.BuiltIn> SHAKE_BUILT_IN = List.of(
      new PresetDropdown.BuiltIn("Tripod breathing", "barely there", shake(0.3F, 0.25F)),
      new PresetDropdown.BuiltIn("Steady handheld", "subtle", shake(0.6F, 0.5F)),
      new PresetDropdown.BuiltIn("Handheld", "Flashback default", shake(1.0F, 1.0F)),
      new PresetDropdown.BuiltIn("Drone float", "slow drift", shake(0.25F, 1.6F)),
      new PresetDropdown.BuiltIn("Walking", "bob", shake(1.2F, 0.7F, 2.4F, 1.4F, true)),
      new PresetDropdown.BuiltIn("Running / chase", "bouncy", shake(2.2F, 1.6F, 4.2F, 2.8F, true)),
      new PresetDropdown.BuiltIn("Found footage", "shaky cam", shake(2.6F, 2.6F, 3.1F, 2.2F, true)),
      new PresetDropdown.BuiltIn("Horror unease", "slow sway", shake(0.45F, 1.2F, 0.3F, 0.6F, true)),
      new PresetDropdown.BuiltIn("Vehicle rumble", "fast buzz", shake(8.0F, 0.5F, 9.0F, 0.7F, true)),
      new PresetDropdown.BuiltIn("Explosion / impact", "strong", shake(6.0F, 4.0F)),
      new PresetDropdown.BuiltIn("Earthquake", "extreme", shake(4.5F, 7.0F, 5.5F, 6.0F, true))
   );
   private static float[] shakeBeforePreview;
   private static boolean shakeSplitBeforePreview;
   public static final PresetDropdown SHAKE = new PresetDropdown(
      "flashbackessentialsShakePresets",
      "Camera shake presets",
      '\ue62d',
      new PresetStore("camera-shake-presets.json", "shake"),
      () -> SHAKE_BUILT_IN,
      new PresetDropdown.Handler() {
         @Override
         public JsonObject capture() {
            ReplayVisuals v = LensPresets.visuals();
            return v == null
               ? LensPresets.shake(1.0F, 1.0F)
               : LensPresets.shake(v.cameraShakeXFrequency, v.cameraShakeXAmplitude, v.cameraShakeYFrequency, v.cameraShakeYAmplitude, v.cameraShakeSplitParams);
         }

         @Override
         public void apply(JsonObject data) {
            EditorState state = EditorStateManager.getCurrent();
            if (state != null) {
               LensPresets.shakeBeforePreview = null;
               state.replayVisuals.overrideCameraShake = true;
               LensPresets.put(state.replayVisuals, data);
               state.markDirty();
            }
         }

         @Override
         public void preview(JsonObject data) {
            ReplayVisuals v = LensPresets.visuals();
            if (v != null) {
               if (LensPresets.shakeBeforePreview == null) {
                  LensPresets.shakeBeforePreview = new float[]{
                     v.cameraShakeXFrequency, v.cameraShakeXAmplitude, v.cameraShakeYFrequency, v.cameraShakeYAmplitude
                  };
                  LensPresets.shakeSplitBeforePreview = v.cameraShakeSplitParams;
               }

               LensPresets.put(v, data);
            }
         }

         @Override
         public void endPreview() {
            ReplayVisuals v = LensPresets.visuals();
            if (v != null && LensPresets.shakeBeforePreview != null) {
               v.setCameraShake(
                  LensPresets.shakeBeforePreview[0], LensPresets.shakeBeforePreview[1], LensPresets.shakeBeforePreview[2], LensPresets.shakeBeforePreview[3]
               );
               v.cameraShakeSplitParams = LensPresets.shakeSplitBeforePreview;
            }

            LensPresets.shakeBeforePreview = null;
         }

         @Override
         public Boolean matches(JsonObject data) {
            ReplayVisuals v = LensPresets.visuals();
            if (v != null && v.overrideCameraShake) {
               float fx = LensPresets.get(data, "frequencyX", 1.0F);
               float ax = LensPresets.get(data, "amplitudeX", 1.0F);
               float fy = LensPresets.get(data, "frequencyY", fx);
               float ay = LensPresets.get(data, "amplitudeY", ax);
               return Math.abs(v.cameraShakeXFrequency - fx) < 0.01F
                  && Math.abs(v.cameraShakeXAmplitude - ax) < 0.01F
                  && Math.abs(v.cameraShakeYFrequency - fy) < 0.01F
                  && Math.abs(v.cameraShakeYAmplitude - ay) < 0.01F;
            } else {
               return false;
            }
         }

         @Override
         public String detail(JsonObject data) {
            float fx = LensPresets.get(data, "frequencyX", 1.0F);
            float ax = LensPresets.get(data, "amplitudeX", 1.0F);
            float fy = LensPresets.get(data, "frequencyY", fx);
            float ay = LensPresets.get(data, "amplitudeY", ax);
            return fx == fy && ax == ay
               ? String.format(Locale.ROOT, "%.1f Hz  x%.1f", fx, ax)
               : String.format(Locale.ROOT, "%.1f/%.1f Hz  x%.1f/%.1f", fx, fy, ax, ay);
         }
      },
      true,
      null,
      "Shake frequency and amplitude",
      360.0F
   );

   private LensPresets() {
   }

   static float lensFov(float mm) {
      return (float)Math.toDegrees(2.0 * Math.atan(10.125 / mm));
   }

   private static JsonObject fov(float value) {
      JsonObject o = new JsonObject();
      o.addProperty("fov", Math.round(value * 10.0F) / 10.0F);
      return o;
   }

   private static PresetDropdown.BuiltIn lens(String name, float mm) {
      float value = lensFov(mm);
      return new PresetDropdown.BuiltIn(name, String.format(Locale.ROOT, "%.0fmm  %.1f°", mm, value), fov(value));
   }

   private static float clampFov(float f) {
      return Math.max(1.0F, Math.min(110.0F, f));
   }

   private static JsonObject shake(float frequency, float amplitude) {
      return shake(frequency, amplitude, frequency, amplitude, false);
   }

   private static JsonObject shake(float fx, float ax, float fy, float ay, boolean split) {
      JsonObject o = new JsonObject();
      o.addProperty("frequencyX", fx);
      o.addProperty("amplitudeX", ax);
      o.addProperty("frequencyY", fy);
      o.addProperty("amplitudeY", ay);
      o.addProperty("split", split);
      return o;
   }

   private static float get(JsonObject o, String key, float fallback) {
      return o.has(key) ? o.get(key).getAsFloat() : fallback;
   }

   private static void put(ReplayVisuals v, JsonObject data) {
      float fx = clamp(get(data, "frequencyX", 1.0F), 0.1F, 10.0F);
      float ax = clamp(get(data, "amplitudeX", 1.0F), 0.0F, 10.0F);
      float fy = clamp(get(data, "frequencyY", fx), 0.1F, 10.0F);
      float ay = clamp(get(data, "amplitudeY", ax), 0.0F, 10.0F);
      v.setCameraShake(fx, ax, fy, ay);
      v.cameraShakeSplitParams = data.has("split") ? data.get("split").getAsBoolean() : fx != fy || ax != ay;
   }

   private static float clamp(float f, float min, float max) {
      return Float.isNaN(f) ? min : Math.max(min, Math.min(max, f));
   }

   private static ReplayVisuals visuals() {
      EditorState state = EditorStateManager.getCurrent();
      return state == null ? null : state.replayVisuals;
   }

   public static List<PresetDropdown.BuiltIn> fovBuiltIns() {
      return new ArrayList<>(FOV_BUILT_IN);
   }
}
