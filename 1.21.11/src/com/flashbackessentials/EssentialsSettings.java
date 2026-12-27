package com.flashbackessentials;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class EssentialsSettings {
   public String defaultExportPreset = "";
   public boolean autoNameExports = true;
   public boolean useDefaultFolder = false;
   public String defaultFolder = "";
   public boolean skipSaveDialog = false;
   public Map<String, Integer> jobNumbers = new HashMap<>();
   public List<String> defaultTracks = new ArrayList<>();
   public EssentialsSettings.Hotkey exportHotkey = new EssentialsSettings.Hotkey(550, true, false, false);
   public EssentialsSettings.Hotkey queueHotkey = new EssentialsSettings.Hotkey(550, true, true, false);
   public Map<String, Boolean> markerEnabled = new LinkedHashMap<>();
   public Map<String, Integer> markerColours = new LinkedHashMap<>();
   public String dayMarkMode = "every";
   public int dayEvery = 10;
   public int dayFrom = 0;
   public int dayTo = 0;
   public String dayMilestones = "10, 25, 50, 75, 100";
   public boolean markersInWorld = false;
   public int frameOverlay = 0;
   public boolean letterboxInExport = false;
   public boolean dofShowFocus = false;
   public int dofQuality = 1;
   public boolean dofKeepTextSharp = true;
   public String dofPackRestoreName = null;
   public Map<String, String> dofPackRestore = new LinkedHashMap<>();
   public List<String> featuresOff = new ArrayList<>();
   public List<String> seenSections = new ArrayList<>();
   public String panelTab = "POV";
   public Map<String, Boolean> advancedEditors = new HashMap<>();
   public String whatsNewSeen = "";
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static EssentialsSettings instance;
   private static long dirtySince = -1L;

   private static Path file() {
      return FlashbackEssentials.configDir().resolve("settings.json");
   }

   public static EssentialsSettings get() {
      if (instance == null) {
         instance = new EssentialsSettings();

         try {
            if (Files.exists(file())) {
               EssentialsSettings loaded = GSON.fromJson(Files.readString(file()), EssentialsSettings.class);
               if (loaded != null) {
                  instance = loaded;
               }
            }
         } catch (Exception var1) {
            FlashbackEssentials.LOGGER.warn("Couldn't read {}", file(), var1);
         }

         if (instance.jobNumbers == null) {
            instance.jobNumbers = new HashMap<>();
         }

         if (instance.defaultTracks == null) {
            instance.defaultTracks = new ArrayList<>();
         }

         if (instance.markerEnabled == null) {
            instance.markerEnabled = new LinkedHashMap<>();
         }

         if (instance.markerColours == null) {
            instance.markerColours = new LinkedHashMap<>();
         }

         if (instance.exportHotkey == null) {
            instance.exportHotkey = new EssentialsSettings.Hotkey(0, false, false, false);
         }

         if (instance.queueHotkey == null) {
            instance.queueHotkey = new EssentialsSettings.Hotkey(0, false, false, false);
         }

         if (instance.dayMilestones == null) {
            instance.dayMilestones = "10, 25, 50, 75, 100";
         }

         if (instance.dayMarkMode == null) {
            instance.dayMarkMode = "every";
         }

         if (instance.dayEvery < 1) {
            instance.dayEvery = 10;
         }

         if (instance.defaultFolder == null) {
            instance.defaultFolder = "";
         }

         if (instance.defaultExportPreset == null) {
            instance.defaultExportPreset = "";
         }

         if (instance.featuresOff == null) {
            instance.featuresOff = new ArrayList<>();
         }

         if (instance.seenSections == null) {
            instance.seenSections = new ArrayList<>();
         }

         if (instance.whatsNewSeen == null) {
            instance.whatsNewSeen = "";
         }

         if (instance.panelTab == null) {
            instance.panelTab = "POV";
         }

         if (instance.advancedEditors == null) {
            instance.advancedEditors = new HashMap<>();
         }

         if (instance.dofPackRestore == null) {
            instance.dofPackRestore = new LinkedHashMap<>();
         }
      }

      return instance;
   }

   public static void changed() {
      dirtySince = System.currentTimeMillis();
   }

   public static void saveIfNeeded() {
      if (dirtySince >= 0L && System.currentTimeMillis() - dirtySince > 800L) {
         saveNow();
      }
   }

   public static void saveNow() {
      if (instance != null) {
         dirtySince = -1L;

         try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(get()));
         } catch (Exception var1) {
            FlashbackEssentials.LOGGER.warn("Couldn't save settings", (Throwable)var1);
         }
      }
   }

   public static final class Hotkey {
      public int key;
      public boolean ctrl;
      public boolean shift;
      public boolean alt;

      public Hotkey(int key, boolean ctrl, boolean shift, boolean alt) {
         this.key = key;
         this.ctrl = ctrl;
         this.shift = shift;
         this.alt = alt;
      }
   }
}
