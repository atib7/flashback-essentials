package com.flashbackessentials.dof;

import com.flashbackessentials.EssentialsSettings;
import com.flashbackessentials.FlashbackEssentials;
import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import com.moulberry.flashback.state.KeyframeTrack;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import org.jetbrains.annotations.Nullable;

public final class PackDof {
   private static final List<String> ON_OFF = List.of(
      "DOF", "DOF_IS_ON", "DEPTH_OF_FIELD", "Depth_of_Field", "DepthOfField", "DOF_ENABLED", "ENABLE_DOF", "USE_DOF", "DOF_ENABLE"
   );
   private static final String WORLD_BLUR = "WORLD_BLUR";
   private static final String WORLD_BLUR_DOF = "2";
   private static final String DOF_QUALITY = "DOF_QUALITY";
   private static final String OFF = "-1";
   @Nullable
   public static String status;
   private static String changedPack;
   private static final Map<String, String> before = new LinkedHashMap<>();
   private static final Map<String, String> set = new LinkedHashMap<>();
   private static String checked;
   private static boolean leftAlone;
   private static int ticks;
   private static int changedAt;
   private static boolean broken;

   private PackDof() {
   }

   public static void init() {
      putBackAfterClosing();
      ClientTickEvents.END_CLIENT_TICK.register(client -> {
         if (++ticks % 10 == 0 && !broken) {
            try {
               check();
            } catch (Throwable var2) {
               broken = true;
               FlashbackEssentials.LOGGER.warn("Depth of Field couldn't check the shader pack's own depth of field", var2);
            }
         }
      });
      ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
         if (changedPack != null) {
            writeToFile(changedPack, before);
            forget();
         }
      });
   }

   private static void check() throws ReflectiveOperationException {
      if (!Flashback.isExporting() && PackDof.Iris.present()) {
         boolean wanted = Flashback.isInReplay() && hasTrack();
         if (!wanted) {
            leftAlone = false;
            checked = null;
            if (changedPack != null) {
               putBack();
            }

            if (Flashback.isInReplay()) {
               status = null;
            }
         } else {
            String pack = PackDof.Iris.inUse() ? PackDof.Iris.packName() : null;
            if (changedPack != null && !changedPack.equals(pack)) {
               writeToFile(changedPack, before);
               forget();
            }

            if (pack == null) {
               status = null;
            } else if (changedPack != null) {
               if (ticks - changedAt >= 60) {
                  for (Entry<String, String> e : set.entrySet()) {
                     if (!e.getValue().equals(PackDof.Iris.value(e.getKey()))) {
                        leftAlone = true;
                        forget();
                        status = "Using " + shown(pack) + "'s own depth of field too (you turned it back on)";
                        return;
                     }
                  }
               }
            } else if (!leftAlone) {
               String key = pack + "|" + PackDof.Iris.optionsChanged();
               if (!key.equals(checked)) {
                  checked = key;
                  Map<String, String> off = PackDof.Iris.dofOff();
                  if (off.isEmpty()) {
                     status = null;
                  } else {
                     before.clear();

                     for (String option : off.keySet()) {
                        before.put(option, PackDof.Iris.value(option));
                     }

                     set.clear();
                     set.putAll(off);
                     changedPack = pack;
                     changedAt = ticks;
                     EssentialsSettings s = EssentialsSettings.get();
                     s.dofPackRestoreName = pack;
                     s.dofPackRestore = new LinkedHashMap<>(before);
                     EssentialsSettings.saveNow();
                     FlashbackEssentials.LOGGER.info("Depth of Field: switching off {}'s own depth of field ({}) while this replay uses FE's", pack, off);
                     PackDof.Iris.apply(off);
                     status = "Switched off " + shown(pack) + "'s own depth of field so the blur doesn't double up. It comes back on when you close the replay";
                  }
               }
            }
         }
      }
   }

   private static String shown(String pack) {
      return pack.toLowerCase(Locale.ROOT).endsWith(".zip") ? pack.substring(0, pack.length() - 4) : pack;
   }

   private static void putBack() throws ReflectiveOperationException {
      String pack = changedPack;
      Map<String, String> values = new LinkedHashMap<>(before);
      forget();
      status = null;
      if (PackDof.Iris.inUse() && pack.equals(PackDof.Iris.packName())) {
         FlashbackEssentials.LOGGER.info("Depth of Field: switching {}'s own depth of field back on ({})", pack, values);
         PackDof.Iris.apply(values);
      } else {
         writeToFile(pack, values);
      }
   }

   private static void forget() {
      changedPack = null;
      before.clear();
      set.clear();
      EssentialsSettings s = EssentialsSettings.get();
      if (s.dofPackRestoreName != null) {
         s.dofPackRestoreName = null;
         s.dofPackRestore.clear();
         EssentialsSettings.changed();
      }
   }

   private static void putBackAfterClosing() {
      EssentialsSettings s = EssentialsSettings.get();
      if (s.dofPackRestoreName != null && !s.dofPackRestore.isEmpty()) {
         writeToFile(s.dofPackRestoreName, s.dofPackRestore);
         s.dofPackRestoreName = null;
         s.dofPackRestore.clear();
         EssentialsSettings.changed();
      }
   }

   private static void writeToFile(String pack, Map<String, String> values) {
      try {
         Path file = FabricLoader.getInstance().getGameDir().resolve("shaderpacks").resolve(pack + ".txt");
         Properties properties = new Properties();
         if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file)) {
               properties.load(r);
            }
         }

         values.forEach(properties::setProperty);

         try (Writer w = Files.newBufferedWriter(file)) {
            properties.store(w, null);
         }
      } catch (Throwable var11) {
         FlashbackEssentials.LOGGER.warn("Depth of Field couldn't put back {}'s depth of field setting", pack, var11);
      }
   }

   private static boolean hasTrack() {
      EditorState state = EditorStateManager.getCurrent();
      if (state == null) {
         return false;
      } else {
         long stamp = state.acquireRead();

         boolean var6;
         try {
            EditorScene scene = state.getCurrentScene(stamp);
            Iterator var4 = scene.keyframeTracks.iterator();

            KeyframeTrack track;
            do {
               if (!var4.hasNext()) {
                  return false;
               }

               track = (KeyframeTrack)var4.next();
            } while (!track.enabled || track.keyframeType != DofKeyframeType.INSTANCE || track.keyframesByTick.isEmpty());

            var6 = true;
         } finally {
            state.release(stamp);
         }

         return var6;
      }
   }

   static final class Iris {
      private static Boolean present;
      private static Method instance;
      private static Method inUse;
      private static Method currentPack;
      private static Method packName;
      private static Method queue;
      private static Method reload;
      private static Method packOptions;
      private static Method optionSet;
      private static Method optionValues;
      private static Method booleans;
      private static Method strings;
      private static Method boolValue;
      private static Method stringValue;
      private static Method changed;
      private static Method stringOption;
      private static Method allowed;

      static boolean present() {
         if (present == null) {
            present = false;
            if (FabricLoader.getInstance().isModLoaded("iris")) {
               try {
                  Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                  instance = api.getMethod("getInstance");
                  inUse = api.getMethod("isShaderPackInUse");
                  Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
                  currentPack = iris.getMethod("getCurrentPack");
                  packName = iris.getMethod("getCurrentPackName");
                  queue = iris.getMethod("getShaderPackOptionQueue");
                  reload = iris.getMethod("reload");
                  packOptions = Class.forName("net.irisshaders.iris.shaderpack.ShaderPack").getMethod("getShaderPackOptions");
                  Class<?> options = Class.forName("net.irisshaders.iris.shaderpack.option.ShaderPackOptions");
                  optionSet = options.getMethod("getOptionSet");
                  optionValues = options.getMethod("getOptionValues");
                  Class<?> set = Class.forName("net.irisshaders.iris.shaderpack.option.OptionSet");
                  booleans = set.getMethod("getBooleanOptions");
                  strings = set.getMethod("getStringOptions");
                  Class<?> values = Class.forName("net.irisshaders.iris.shaderpack.option.values.OptionValues");
                  boolValue = values.getMethod("getBooleanValueOrDefault", String.class);
                  stringValue = values.getMethod("getStringValueOrDefault", String.class);
                  changed = values.getMethod("getOptionsChanged");
                  stringOption = Class.forName("net.irisshaders.iris.shaderpack.option.MergedStringOption").getMethod("getOption");
                  allowed = Class.forName("net.irisshaders.iris.shaderpack.option.StringOption").getMethod("getAllowedValues");
                  present = true;
               } catch (Throwable var5) {
                  FlashbackEssentials.LOGGER.warn("Depth of Field: this Iris version isn't supported for switching off a pack's own depth of field", var5);
               }
            }
         }

         return present;
      }

      static boolean inUse() throws ReflectiveOperationException {
         return (Boolean)inUse.invoke(instance.invoke(null)) && pack() != null;
      }

      static String packName() throws ReflectiveOperationException {
         return (String)packName.invoke(null);
      }

      @Nullable
      private static Object pack() throws ReflectiveOperationException {
         return ((Optional)currentPack.invoke(null)).orElse(null);
      }

      private static Object options() throws ReflectiveOperationException {
         return packOptions.invoke(pack());
      }

      private static Object values() throws ReflectiveOperationException {
         return optionValues.invoke(options());
      }

      static int optionsChanged() throws ReflectiveOperationException {
         return (Integer)changed.invoke(values());
      }

      static String value(String option) throws ReflectiveOperationException {
         Object set = optionSet.invoke(options());
         return ((Map)booleans.invoke(set)).containsKey(option)
            ? String.valueOf(boolValue.invoke(values(), option))
            : (String)stringValue.invoke(values(), option);
      }

      static Map<String, String> dofOff() throws ReflectiveOperationException {
         Map<String, String> off = new LinkedHashMap<>();
         Object set = optionSet.invoke(options());
         Map<?, ?> onOff = (Map<?, ?>)booleans.invoke(set);
         Map<?, ?> choices = (Map<?, ?>)strings.invoke(set);
         Object values = values();

         for (String option : PackDof.ON_OFF) {
            if (onOff.containsKey(option) && (Boolean)boolValue.invoke(values, option)) {
               off.put(option, "false");
            }
         }

         if (choices.containsKey("WORLD_BLUR") && "2".equals(stringValue.invoke(values, "WORLD_BLUR"))) {
            Collection<?> allowedValues = (Collection<?>)allowed.invoke(stringOption.invoke(choices.get("WORLD_BLUR")));
            off.put("WORLD_BLUR", allowedValues.contains("-1") ? "-1" : "0");
         }

         if (choices.containsKey("DOF_QUALITY")) {
            Collection<?> allowedValues = (Collection<?>)allowed.invoke(stringOption.invoke(choices.get("DOF_QUALITY")));
            if (allowedValues.contains("-1") && !"-1".equals(stringValue.invoke(values, "DOF_QUALITY"))) {
               off.put("DOF_QUALITY", "-1");
            }
         }

         return off;
      }

      static void apply(Map<String, String> options) throws ReflectiveOperationException {
         ((Map)queue.invoke(null)).putAll(options);
         MinecraftClient.getInstance().execute(() -> {
            try {
               reload.invoke(null);
            } catch (Throwable var1) {
               FlashbackEssentials.LOGGER.warn("Depth of Field couldn't reload the shader pack", var1);
            }
         });
      }
   }
}
