package com.flashbackessentials.presets;

import com.flashbackessentials.Features;
import com.flashbackessentials.FlashbackEssentials;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import com.moulberry.flashback.visuals.ReplayVisuals;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import net.minecraft.client.MinecraftClient;

public final class VisualPresets {
   public static final PresetStore STORE = new PresetStore("visual-presets.json", "visuals");
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   public static volatile boolean freshReplay;

   private VisualPresets() {
   }

   public static JsonObject capture(ReplayVisuals visuals) {
      return GSON.toJsonTree(visuals).getAsJsonObject();
   }

   public static void apply(JsonObject data, EditorState state) {
      ReplayVisuals target = state.replayVisuals;
      ReplayVisuals loaded = GSON.fromJson(data, ReplayVisuals.class);

      for (Class<?> c = ReplayVisuals.class; c != Object.class; c = c.getSuperclass()) {
         for (Field f : c.getDeclaredFields()) {
            int mod = f.getModifiers();
            if (!Modifier.isStatic(mod) && !Modifier.isTransient(mod) && data.has(f.getName())) {
               try {
                  f.setAccessible(true);
                  Object value = f.get(loaded);
                  if (value instanceof float[] array) {
                     value = array.clone();
                  }

                  f.set(target, value);
               } catch (Exception var12) {
                  FlashbackEssentials.LOGGER.debug("Couldn't apply {}", f.getName(), var12);
               }
            }
         }
      }

      state.markDirty();
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.worldRenderer != null) {
         client.worldRenderer.scheduleTerrainUpdate();
      }
   }

   public static void tick() {
      if (freshReplay && Flashback.isInReplay()) {
         EditorState state = EditorStateManager.getCurrent();
         if (state != null) {
            freshReplay = false;
            PresetStore.Preset p = Features.PRESETS.on() ? STORE.defaultPreset() : null;
            if (p != null) {
               apply(p.data, state);
               ReplayUI.setInfoOverlay("Visuals preset \"" + p.name + "\" applied");
            }
         }
      }
   }
}
