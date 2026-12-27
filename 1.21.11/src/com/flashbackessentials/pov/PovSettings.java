package com.flashbackessentials.pov;

import com.flashbackessentials.FlashbackEssentials;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;

public final class PovSettings {
   public static final String[] CURSOR_STYLES = new String[]{"Arrow", "Pixel", "Dot"};
   public static final String[] SIZES = new String[]{"Game", "1x", "2x", "3x", "4x"};
   public boolean recordPov = true;
   public boolean recordMouse = true;
   public boolean recordChat = true;
   public boolean showOverlay = true;
   public boolean showScreens = true;
   public boolean showCursor = true;
   public int cursorStyle = 0;
   public float cursorSize = 1.0F;
   public boolean showChat = true;
   public float backgroundDim = 1.0F;
   public int size = 0;
   public boolean alwaysInventory = false;
   public boolean smoothCursor = true;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static PovSettings instance;
   private static long dirtySince = -1L;

   public static Path folder() {
      return FlashbackEssentials.configDir().resolve("pov");
   }

   public static PovSettings get() {
      if (instance == null) {
         instance = new PovSettings();
         Path file = folder().resolve("settings.json");

         try {
            if (Files.exists(file)) {
               PovSettings loaded = GSON.fromJson(Files.readString(file), PovSettings.class);
               if (loaded != null) {
                  instance = loaded;
                  if (instance.cursorStyle >= CURSOR_STYLES.length) {
                     instance.cursorStyle = 0;
                     instance.showCursor = false;
                  }
               }
            }
         } catch (Exception var2) {
            FlashbackEssentials.LOGGER.warn("Couldn't read {}", file, var2);
         }
      }

      return instance;
   }

   public static void changed() {
      dirtySince = System.currentTimeMillis();
   }

   public static void saveIfNeeded() {
      if (dirtySince >= 0L && System.currentTimeMillis() - dirtySince > 1000L) {
         dirtySince = -1L;

         try {
            Files.createDirectories(folder());
            Files.writeString(folder().resolve("settings.json"), GSON.toJson(get()));
         } catch (Exception var1) {
            FlashbackEssentials.LOGGER.warn("Couldn't save Flashback POV settings", (Throwable)var1);
         }
      }
   }
}
