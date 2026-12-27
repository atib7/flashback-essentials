package com.flashbackessentials.presets;

import com.flashbackessentials.FlashbackEssentials;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class PresetStore {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private final String fileName;
   private final String dataKey;
   private List<PresetStore.Preset> presets;
   private String defaultName = "";

   public PresetStore(String fileName, String dataKey) {
      this.fileName = fileName;
      this.dataKey = dataKey;
   }

   private Path file() {
      return FlashbackEssentials.configDir().resolve(this.fileName);
   }

   private void load() {
      if (this.presets == null) {
         this.presets = new ArrayList<>();

         try {
            if (Files.exists(this.file())) {
               JsonObject root = JsonParser.parseString(Files.readString(this.file())).getAsJsonObject();
               this.defaultName = root.has("default") ? root.get("default").getAsString() : "";
               if (root.has("presets")) {
                  for (JsonElement el : root.getAsJsonArray("presets")) {
                     JsonObject o = el.getAsJsonObject();
                     if (o.has("name") && o.has(this.dataKey) && o.get(this.dataKey).isJsonObject()) {
                        PresetStore.Preset p = new PresetStore.Preset(o.get("name").getAsString(), o.getAsJsonObject(this.dataKey));
                        p.favourite = o.has("favourite") && o.get("favourite").getAsBoolean();
                        if (this.find(p.name) == null) {
                           this.presets.add(p);
                        }
                     }
                  }
               }
            }
         } catch (Exception var6) {
            FlashbackEssentials.LOGGER.warn("Couldn't read {}", this.file(), var6);
         }

         if (this.find(this.defaultName) == null) {
            this.defaultName = "";
         }
      }
   }

   private void save() {
      try {
         JsonObject root = new JsonObject();
         root.addProperty("default", this.defaultName);
         JsonArray list = new JsonArray();

         for (PresetStore.Preset p : this.presets) {
            JsonObject o = new JsonObject();
            o.addProperty("name", p.name);
            o.addProperty("favourite", p.favourite);
            o.add(this.dataKey, p.data);
            list.add(o);
         }

         root.add("presets", list);
         Files.createDirectories(this.file().getParent());
         Files.writeString(this.file(), GSON.toJson((JsonElement)root));
      } catch (Exception var6) {
         FlashbackEssentials.LOGGER.warn("Couldn't save {}", this.fileName, var6);
      }
   }

   public List<PresetStore.Preset> sorted() {
      this.load();
      List<PresetStore.Preset> list = new ArrayList<>(this.presets);
      list.sort(Comparator.<PresetStore.Preset, Boolean>comparing(p -> !p.favourite).thenComparing(p -> p.name.toLowerCase(Locale.ROOT)));
      return list;
   }

   public int size() {
      this.load();
      return this.presets.size();
   }

   public String defaultName() {
      this.load();
      return this.defaultName;
   }

   public PresetStore.Preset defaultPreset() {
      return this.defaultName().isEmpty() ? null : this.find(this.defaultName);
   }

   public void setDefault(String name) {
      this.load();
      this.defaultName = name == null ? "" : name;
      this.save();
   }

   public void toggleFavourite(PresetStore.Preset p) {
      p.favourite = !p.favourite;
      this.save();
   }

   public void put(String name, JsonObject data) {
      this.load();
      PresetStore.Preset existing = this.find(name);
      if (existing != null) {
         existing.data = data;
      } else {
         this.presets.add(new PresetStore.Preset(name, data));
      }

      this.save();
   }

   public boolean rename(PresetStore.Preset p, String name) {
      this.load();
      PresetStore.Preset other = this.find(name);
      if (!name.isBlank() && (other == null || other == p)) {
         if (p.name.equals(this.defaultName)) {
            this.defaultName = name;
         }

         p.name = name;
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public void delete(PresetStore.Preset p) {
      this.load();
      this.presets.remove(p);
      if (p.name.equals(this.defaultName)) {
         this.defaultName = "";
      }

      this.save();
   }

   public void restore(PresetStore.Preset p, boolean wasDefault) {
      this.load();
      if (this.find(p.name) == null) {
         this.presets.add(p);
      }

      if (wasDefault) {
         this.defaultName = p.name;
      }

      this.save();
   }

   public PresetStore.Preset find(String name) {
      this.load();
      if (name != null && !name.isEmpty()) {
         for (PresetStore.Preset p : this.presets) {
            if (p.name.equalsIgnoreCase(name)) {
               return p;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static final class Preset {
      public String name;
      public boolean favourite;
      public JsonObject data;

      Preset(String name, JsonObject data) {
         this.name = name;
         this.data = data;
      }
   }
}
