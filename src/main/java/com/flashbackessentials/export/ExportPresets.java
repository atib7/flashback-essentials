package com.flashbackessentials.export;

import com.flashbackessentials.Features;
import com.flashbackessentials.FlashbackEssentials;
import com.flashbackessentials.mixin.ExportWindowAccessor;
import com.flashbackessentials.presets.PresetDropdown;
import com.flashbackessentials.presets.PresetStore;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.configuration.FlashbackConfigV1;
import com.moulberry.flashback.editor.ui.ImGuiHelper;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Locale;

public final class ExportPresets {
   private static final Gson GSON = new Gson();
   public static final PresetStore STORE = new PresetStore("export-presets.json", "export");
   static final List<PresetDropdown.BuiltIn> BUILT_IN = List.of(
      builtIn("YouTube 1080p", 1920, 1080, 60.0F, "20m"),
      builtIn("YouTube 1440p", 2560, 1440, 60.0F, "40m"),
      builtIn("YouTube 4K", 3840, 2160, 60.0F, "80m"),
      builtIn("Shorts / TikTok (vertical)", 1080, 1920, 60.0F, "20m"),
      builtIn("Cinematic 24fps", 1920, 1080, 24.0F, "20m"),
      builtIn("Quick preview", 1280, 720, 30.0F, "8m")
   );
   public static final PresetDropdown DROPDOWN = new PresetDropdown(
      "flashbackessentialsExportPresets", "Export presets", '\ue02c', STORE, () -> BUILT_IN, new PresetDropdown.Handler() {
         @Override
         public JsonObject capture() {
            return ExportPresets.capture();
         }

         @Override
         public void apply(JsonObject data) {
            ExportPresets.apply(data);
         }

         @Override
         public String detail(JsonObject data) {
            return ExportPresets.detail(data);
         }
      }, false, "used every time you open the export window", "Resolution, framerate, format and audio", 380.0F
   );

   private static PresetDropdown.BuiltIn builtIn(String name, int w, int h, float fps, String bitrate) {
      JsonObject o = new JsonObject();
      JsonArray res = new JsonArray();
      res.add(w);
      res.add(h);
      o.add("resolution", res);
      JsonArray rate = new JsonArray();
      rate.add(fps);
      o.add("framerate", rate);
      o.addProperty("useMaximumBitrate", false);
      o.addProperty("bitrate", bitrate);
      String detail = w + "x" + h + "  " + (fps == Math.round(fps) ? String.valueOf(Math.round(fps)) : String.valueOf(fps)) + "fps  " + bitrate;
      return new PresetDropdown.BuiltIn(name, detail, o);
   }

   private ExportPresets() {
   }

   static JsonObject capture() {
      FlashbackConfigV1 config = Flashback.getConfig();
      JsonObject o = GSON.toJsonTree(config.internalExport).getAsJsonObject();
      o.remove("defaultExportPath");
      o.addProperty("bitrate", ImGuiHelper.getString(ExportWindowAccessor.flashbackessentials$bitrate()));
      o.addProperty("pngSequenceFormat", ImGuiHelper.getString(ExportWindowAccessor.flashbackessentials$pngSequenceFormat()));
      return o;
   }

   static void apply(JsonObject data) {
      FlashbackConfigV1 config = Flashback.getConfig();
      Object loaded = GSON.fromJson(data, config.internalExport.getClass());

      for (Field f : config.internalExport.getClass().getDeclaredFields()) {
         int mod = f.getModifiers();
         if (!Modifier.isStatic(mod) && !Modifier.isTransient(mod) && !f.getName().equals("defaultExportPath") && data.has(f.getName())) {
            try {
               f.setAccessible(true);
               Object value = f.get(loaded);
               if (value != null) {
                  if (value instanceof int[] array) {
                     value = array.clone();
                  } else if (value instanceof float[] array) {
                     value = array.clone();
                  }

                  f.set(config.internalExport, value);
               }
            } catch (Exception var11) {
               FlashbackEssentials.LOGGER.debug("Couldn't apply export setting {}", f.getName(), var11);
            }
         }
      }

      if (config.internalExport.resolution == null || config.internalExport.resolution.length != 2) {
         config.internalExport.resolution = new int[]{1920, 1080};
      }

      if (config.internalExport.framerate == null || config.internalExport.framerate.length != 1) {
         config.internalExport.framerate = new float[]{60.0F};
      }

      if (data.has("bitrate") && data.get("bitrate").isJsonPrimitive()) {
         ExportWindowAccessor.flashbackessentials$bitrate().set(data.get("bitrate").getAsString().replaceAll("[^0-9kmbKMB]", "").toLowerCase(Locale.ROOT));
      }

      if (data.has("pngSequenceFormat") && data.get("pngSequenceFormat").isJsonPrimitive()) {
         ExportWindowAccessor.flashbackessentials$pngSequenceFormat().set(data.get("pngSequenceFormat").getAsString());
      }

      config.delayedSaveToDefaultFolder();
   }

   static String detail(JsonObject data) {
      StringBuilder sb = new StringBuilder();

      try {
         if (data.has("resolution")) {
            JsonArray r = data.getAsJsonArray("resolution");
            sb.append(r.get(0).getAsInt()).append('x').append(r.get(1).getAsInt());
         }

         if (data.has("framerate")) {
            float fps = data.getAsJsonArray("framerate").get(0).getAsFloat();
            sb.append(sb.isEmpty() ? "" : "  ")
               .append(fps == Math.round(fps) ? String.valueOf(Math.round(fps)) : String.format(Locale.ROOT, "%.2f", fps))
               .append("fps");
         }

         if (data.has("container") && data.get("container").isJsonPrimitive()) {
            sb.append(sb.isEmpty() ? "" : "  ").append(data.get("container").getAsString().replace("_SEQUENCE", "").toLowerCase(Locale.ROOT));
         }
      } catch (Exception var3) {
      }

      return sb.toString();
   }

   public static void applyDefault() {
      PresetStore.Preset p = Features.PRESETS.on() ? STORE.defaultPreset() : null;
      if (p != null) {
         apply(p.data);
         DROPDOWN.setLastApplied(p.name);

         try {
            Flashback.getConfig().forceDefaultExportSettings.apply(Flashback.getConfig().internalExport);
         } catch (Throwable var2) {
         }
      }
   }
}
