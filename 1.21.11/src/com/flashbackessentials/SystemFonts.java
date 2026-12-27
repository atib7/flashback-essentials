package com.flashbackessentials;

import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.EffectGlyph;
import net.minecraft.client.font.FontStorage;
import net.minecraft.client.font.FreeTypeUtil;
import net.minecraft.client.font.GlyphBaker;
import net.minecraft.client.font.GlyphProvider;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.font.TrueTypeFont;
import net.minecraft.client.font.Font.FontFilterPair;
import net.minecraft.client.font.FontFilterType.FilterMap;
import net.minecraft.client.font.TextRenderer.GlyphsProvider;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FreeType;

public final class SystemFonts {
   private static final float SIZE = 9.0F;
   private static final float OVERSAMPLE = 8.0F;
   private static volatile List<SystemFonts.Entry> fonts;
   private static volatile boolean scanning;
   private static final Map<String, TextRenderer> renderers = new HashMap<>();
   private static final Map<String, Boolean> failed = new HashMap<>();
   private static int nextId;

   private SystemFonts() {
   }

   public static List<SystemFonts.Entry> list() {
      if (fonts == null && !scanning) {
         scanning = true;
         Thread thread = new Thread(SystemFonts::scan, "Flashback Essentials font search");
         thread.setDaemon(true);
         thread.start();
      }

      return fonts == null ? List.of() : fonts;
   }

   public static boolean searching() {
      return fonts == null;
   }

   private static List<Path> folders() {
      List<Path> dirs = new ArrayList<>();
      String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
      String home = System.getProperty("user.home", "");
      if (os.contains("win")) {
         String windir = System.getenv().getOrDefault("WINDIR", "C:\\Windows");
         dirs.add(Path.of(windir, "Fonts"));
         String local = System.getenv("LOCALAPPDATA");
         if (local != null) {
            dirs.add(Path.of(local, "Microsoft", "Windows", "Fonts"));
         }
      } else if (os.contains("mac")) {
         dirs.add(Path.of("/System/Library/Fonts"));
         dirs.add(Path.of("/Library/Fonts"));
         dirs.add(Path.of(home, "Library", "Fonts"));
      } else {
         dirs.add(Path.of("/usr/share/fonts"));
         dirs.add(Path.of("/usr/local/share/fonts"));
         dirs.add(Path.of(home, ".local", "share", "fonts"));
         dirs.add(Path.of(home, ".fonts"));
      }

      return dirs;
   }

   private static void scan() {
      Map<String, SystemFonts.Entry> byName = new LinkedHashMap<>();

      for (Path dir : folders()) {
         if (Files.isDirectory(dir)) {
            try (Stream<Path> files = Files.walk(dir, 4)) {
               files.filter(p -> {
                  String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
                  return n.endsWith(".ttf") || n.endsWith(".otf") || n.endsWith(".ttc") || n.endsWith(".otc");
               }).forEach(p -> readFaces(p, byName));
            } catch (Exception var8) {
               FlashbackEssentials.LOGGER.debug("Couldn't search fonts in {}", dir, var8);
            }
         }
      }

      List<SystemFonts.Entry> sorted = new ArrayList<>(byName.values());
      sorted.sort(Comparator.comparing(ex -> ex.name().toLowerCase(Locale.ROOT)));
      fonts = List.copyOf(sorted);
      scanning = false;
      FlashbackEssentials.LOGGER.info("Flashback Essentials found {} system fonts", fonts.size());
   }

   private static void readFaces(Path path, Map<String, SystemFonts.Entry> byName) {
      synchronized (FreeTypeUtil.LOCK) {
         long count = 1L;

         for (long index = 0L; index < count && index < 32L; index++) {
            try (MemoryStack stack = MemoryStack.stackPush()) {
               PointerBuffer pointer = stack.mallocPointer(1);
               if (FreeType.FT_New_Face(FreeTypeUtil.initialize(), path.toString(), index, pointer) != 0) {
                  return;
               }

               FT_Face face = FT_Face.create(pointer.get(0));

               try {
                  count = face.num_faces();
                  String format = FreeType.FT_Get_Font_Format(face);
                  if ("TrueType".equals(format) || "CFF".equals(format)) {
                     String family = face.family_nameString();
                     String style = face.style_nameString();
                     if (family != null && !family.isBlank()) {
                        String name = style != null && !style.isBlank() && !style.equalsIgnoreCase("Regular") ? family + " " + style : family;
                        byName.putIfAbsent(name, new SystemFonts.Entry(name, path + "#" + index));
                     }
                  }
               } finally {
                  FreeType.FT_Done_Face(face);
               }
            } catch (Throwable var24) {
               return;
            }
         }
      }
   }

   public static String nameOf(String key, String savedName) {
      if (savedName != null && !savedName.isBlank()) {
         return savedName;
      } else {
         int hash = key.lastIndexOf(35);
         return Path.of(hash < 0 ? key : key.substring(0, hash)).getFileName().toString();
      }
   }

   @Nullable
   public static TextRenderer renderer(String key, String savedName) {
      if (key != null && !key.isEmpty()) {
         TextRenderer cached = renderers.get(key);
         if (cached == null && !failed.containsKey(key)) {
            String resolved = resolve(key, savedName);
            if (resolved == null) {
               return null;
            } else {
               try {
                  TextRenderer renderer = load(resolved);
                  renderers.put(key, renderer);
                  return renderer;
               } catch (Throwable var5) {
                  failed.put(key, true);
                  FlashbackEssentials.LOGGER
                     .warn("Flashback Essentials couldn't load the font {} ({}); using Minecraft's font instead", savedName, resolved, var5);
                  return null;
               }
            }
         } else {
            return cached;
         }
      } else {
         return null;
      }
   }

   @Nullable
   private static String resolve(String key, String savedName) {
      int hash = key.lastIndexOf(35);
      Path path = Path.of(hash < 0 ? key : key.substring(0, hash));
      if (Files.isRegularFile(path)) {
         return key;
      } else {
         for (SystemFonts.Entry entry : list()) {
            if (entry.name().equals(savedName)) {
               return entry.key();
            }
         }

         if (!searching()) {
            failed.put(key, true);
         }

         return null;
      }
   }

   private static TextRenderer load(String key) throws Exception {
      int hash = key.lastIndexOf(35);
      Path path = Path.of(hash < 0 ? key : key.substring(0, hash));
      long index = hash < 0 ? 0L : Long.parseLong(key.substring(hash + 1));
      byte[] bytes = Files.readAllBytes(path);
      ByteBuffer buffer = MemoryUtil.memAlloc(bytes.length);
      buffer.put(bytes).flip();
      FT_Face face;
      synchronized (FreeTypeUtil.LOCK) {
         try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer pointer = stack.mallocPointer(1);
            int error = FreeType.FT_New_Memory_Face(FreeTypeUtil.initialize(), buffer, index, pointer);
            if (error != 0) {
               MemoryUtil.memFree(buffer);
               throw new IllegalStateException("FreeType error " + error);
            }

            face = FT_Face.create(pointer.get(0));
         }

         FreeType.FT_Select_Charmap(face, FreeType.FT_ENCODING_UNICODE);
      }

      TrueTypeFont font = new TrueTypeFont(buffer, face, 9.0F, 8.0F, 0.0F, 0.0F, "");
      final FontStorage storage = new FontStorage(
         new GlyphBaker(MinecraftClient.getInstance().getTextureManager(), Identifier.of("flashbacktext", "system_font_" + nextId++))
      );
      storage.setFonts(List.of(new FontFilterPair(font, FilterMap.NO_FILTER)), Set.of());
      return new TextRenderer(new GlyphsProvider() {
         @Override
         public GlyphProvider getGlyphs(StyleSpriteSource source) {
            return storage.getGlyphs(false);
         }

         @Override
         public EffectGlyph getRectangleGlyph() {
            return storage.getRectangleBakedGlyph();
         }
      });
   }

   public record Entry(String name, String key) {
   }
}
