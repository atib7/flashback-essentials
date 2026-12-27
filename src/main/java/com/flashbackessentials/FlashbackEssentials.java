package com.flashbackessentials;

import com.flashbackessentials.camera.AimKeyframeType;
import com.flashbackessentials.dof.DofKeyframeType;
import com.flashbackessentials.dof.DofRenderer;
import com.flashbackessentials.dof.PackDof;
import com.flashbackessentials.markers.EventMarkers;
import com.flashbackessentials.mount.MountKeyframeType;
import com.flashbackessentials.pov.PovSetup;
import com.flashbackessentials.presets.PresetDropdown;
import com.flashbackessentials.presets.VisualPresets;
import com.moulberry.flashback.keyframe.KeyframeRegistry;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FlashbackEssentials implements ClientModInitializer {
   public static final Logger LOGGER = LoggerFactory.getLogger("Flashback Essentials");
   private static boolean registered;
   private static Path configDir;

   @Override
   public void onInitializeClient() {
      ClientLifecycleEvents.CLIENT_STARTED.register(client -> registerTextElement());
      WorldRenderEvents.AFTER_ENTITIES.register(WorldTextRenderer::render);
      PovSetup.init();
      DofRenderer.init();
      PackDof.init();
      ClientLifecycleEvents.CLIENT_STOPPING.register(client -> EssentialsSettings.saveNow());
      ClientTickEvents.END_CLIENT_TICK.register(client -> {
         VisualPresets.tick();
         PresetDropdown.tickAll();
         EventMarkers.tick(client);
         EssentialsSettings.saveIfNeeded();
      });
   }

   public static synchronized void registerTextElement() {
      if (!registered) {
         registered = true;
         KeyframeRegistry.register(TextKeyframeType.INSTANCE);
         KeyframeRegistry.register(MountKeyframeType.INSTANCE);
         KeyframeRegistry.register(AimKeyframeType.INSTANCE);
         KeyframeRegistry.register(DofKeyframeType.INSTANCE);
         LOGGER.info("Flashback Essentials loaded: in a replay, use Add Element > Text on the timeline");
      }
   }

   public static synchronized Path configDir() {
      if (configDir == null) {
         Path config = FabricLoader.getInstance().getConfigDir();
         configDir = config.resolve("flashback-essentials");
         if (!Files.exists(configDir)) {
            try {
               Files.createDirectories(configDir);
               Path oldDir = config.resolve("flashback-text");
               if (Files.isDirectory(oldDir)) {
                  try (Stream<Path> files = Files.walk(oldDir)) {
                     for (Path from : (Iterable<Path>)files::iterator) {
                        Path to = configDir.resolve(oldDir.relativize(from).toString());
                        if (Files.isDirectory(from)) {
                           Files.createDirectories(to);
                        } else {
                           Files.copy(from, to);
                        }
                     }
                  }
               }

               Path oldFonts = config.resolve("flashback-text.json");
               if (Files.exists(oldFonts)) {
                  Files.copy(oldFonts, configDir.resolve("favourite-fonts.json"));
               }
            } catch (Exception var8) {
               LOGGER.warn("Couldn't copy Flashback Text's settings over", (Throwable)var8);
            }
         }
      }

      return configDir;
   }
}
