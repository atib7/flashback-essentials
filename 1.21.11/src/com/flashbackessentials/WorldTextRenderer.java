package com.flashbackessentials;

import com.flashbackessentials.dof.DepthOfField;
import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.interpolation.SidedInterpolationType;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import com.moulberry.flashback.state.KeyframeTrack;
import com.moulberry.flashback.state.RealTimeMapping;
import java.util.ArrayList;
import java.util.List;
import java.util.Map.Entry;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.font.TextRenderer.TextLayerType;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class WorldTextRenderer {
   private static final Pattern AMPERSAND_CODES = Pattern.compile("&(?=[0-9a-fk-orA-FK-OR])");
   private static final Pattern ANY_CODE = Pattern.compile("§[0-9a-fk-orA-FK-OR]");
   private static final float DEG = (float) (Math.PI / 180.0);
   private static boolean failed;
   private static final float SIDE_SHADE = 0.55F;
   private static final float[][] OUTLINE = new float[][]{
      {-1.0F, -1.0F}, {0.0F, -1.0F}, {1.0F, -1.0F}, {-1.0F, 0.0F}, {1.0F, 0.0F}, {-1.0F, 1.0F}, {0.0F, 1.0F}, {1.0F, 1.0F}
   };

   private WorldTextRenderer() {
   }

   public static void render(WorldRenderContext context) {
      if (!failed && !DepthOfField.textDeferred()) {
         renderAll(context.gameRenderer().getCamera(), context.consumers(), new Matrix4f());
      }
   }

   public static void renderAfterBlur(Camera camera, Matrix4f view) {
      if (!failed) {
         renderAll(camera, null, new Matrix4f(view));
      }
   }

   private static void renderAll(Camera camera, VertexConsumerProvider consumers, Matrix4f base) {
      try {
         List<TextChange> showing = showing();
         if (showing.isEmpty()) {
            return;
         }

         MinecraftClient client = MinecraftClient.getInstance();
         Immediate own = null;
         if (consumers == null) {
            own = client.getBufferBuilders().getEntityVertexConsumers();
            consumers = own;
         }

         Vec3d cam = camera.getCameraPos();
         Quaternionf cameraRotation = camera.getRotation();
         TextOut out = new TextOut(consumers);

         for (TextChange text : showing) {
            draw(client, cam, cameraRotation, base, out, text);
         }

         if (own != null) {
            own.draw();
         }
      } catch (Throwable var11) {
         failed = true;
         FlashbackEssentials.LOGGER.error("Flashback Essentials couldn't draw text, so it has turned itself off. Flashback may have changed.", var11);
      }
   }

   private static List<TextChange> showing() {
      List<TextChange> showing = new ArrayList<>();
      EditorState state = EditorStateManager.getCurrent();
      if (state == null) {
         return showing;
      } else {
         double tick = FrameTime.tick(state);
         if (Double.isNaN(tick)) {
            return showing;
         } else {
            RealTimeMapping realTime = FrameTime.realTime(state);
            long stamp = state.acquireRead();

            try {
               EditorScene scene = state.getCurrentScene(stamp);

               for (KeyframeTrack track : scene.keyframeTracks) {
                  if (track.enabled
                     && track.keyframeType == TextKeyframeType.INSTANCE
                     && !track.keyframesByTick.isEmpty()
                     && track.createKeyframeChange((float)tick, realTime) instanceof TextChange text) {
                     applyTypewriter(track, tick, realTime, text);
                     TextAnimation.apply(track, tick, realTime, text);
                     showing.add(text);
                  }
               }
            } finally {
               state.release(stamp);
            }

            return showing;
         }
      }
   }

   private static void applyTypewriter(KeyframeTrack track, double tick, RealTimeMapping realTime, TextChange text) {
      Entry<Integer, Keyframe> left = track.keyframesByTick.floorEntry((int)tick);
      if (left != null && left.getValue() instanceof TextKeyframe a) {
         Entry var14 = track.keyframesByTick.higherEntry(left.getKey());
         boolean hold = a.interpolationType().rightSide == SidedInterpolationType.HOLD;
         if (var14 != null && !hold && !(tick <= left.getKey().intValue()) && var14.getValue() instanceof TextKeyframe b) {
            double amount;
            if (realTime != null) {
               float from = realTime.getRealTime(left.getKey().intValue());
               float to = realTime.getRealTime(((Integer)var14.getKey()).intValue());
               amount = to > from ? (realTime.getRealTime((float)tick) - from) / (to - from) : 1.0;
            } else {
               amount = (tick - left.getKey().intValue()) / ((Integer)var14.getKey() - left.getKey());
            }

            Typewriter.Shown shown = Typewriter.between(a.text, a.reveal, b.text, b.reveal, amount);
            text.text = shown.text();
            text.letters = shown.letters();
         } else {
            text.text = a.text;
            text.letters = Typewriter.lettersAt(a.text, a.reveal);
         }
      }
   }

   private static void draw(MinecraftClient client, Vec3d cam, Quaternionf cameraRotation, Matrix4f base, TextOut consumers, TextChange item) {
      TextRenderer custom = SystemFonts.renderer(item.font, item.fontName);
      TextRenderer font = custom != null ? custom : client.textRenderer;
      float alpha = item.color[3] * item.animAlpha;
      if (!(alpha < 0.02F)) {
         String full = AMPERSAND_CODES.matcher(item.text == null ? "" : item.text).replaceAll("§");
         int letters = item.letters >= 0 ? item.letters : Math.round(item.reveal * visibleLength(full));
         String shown = typewriterCut(full, letters);
         if (full.contains("{n}") || shown.endsWith("{") || shown.endsWith("{n")) {
            shown = Counter.apply(shown, Counter.format(item.number, item.numberStyle, item.decimals));
         }

         String[] lines = shown.split("\n", -1);
         float scale = Math.max(0.001F, item.size) / 9.0F;
         Matrix4f matrix = new Matrix4f(base).translate((float)(item.x - cam.x), (float)(item.y - cam.y), (float)(item.z - cam.z));
         if (item.faceCamera) {
            matrix.rotate(cameraRotation).rotateZ(item.roll * (float) (Math.PI / 180.0));
         } else {
            matrix.rotateYXZ(
               (float) Math.PI - item.yaw * (float) (Math.PI / 180.0), -item.pitch * (float) (Math.PI / 180.0), item.roll * (float) (Math.PI / 180.0)
            );
         }

         matrix.scale(scale, -scale, scale);
         matrix.translate(item.animDx, item.animDy, 0.0F).scale(item.animScale, item.animScale, item.animScale);
         int light = 15728880;
         if (item.worldLight && client.world != null) {
            light = WorldRenderer.getLightmapCoordinates(client.world, BlockPos.ofFloored(item.x, item.y, item.z));
         }

         TextLayerType layer = item.throughBlocks ? TextLayerType.SEE_THROUGH : TextLayerType.POLYGON_OFFSET;
         int textColor = argb(item.color, alpha);
         int boxColor = item.background ? argb(item.backgroundColor, item.backgroundColor[3] * alpha) : 0;
         float depthUnits = Math.max(0.0F, item.depth) / scale;
         drawSolid(font, lines, matrix, consumers, layer, textColor, boxColor, light, item, alpha, depthUnits);
         if (item.bothSides) {
            Matrix4f back = new Matrix4f(matrix).translate(0.0F, 0.0F, -depthUnits).rotateY((float) Math.PI);
            drawSolid(font, lines, back, consumers, layer, textColor, boxColor, light, item, alpha, depthUnits);
         }
      }
   }

   private static void drawSolid(
      TextRenderer font,
      String[] lines,
      Matrix4f matrix,
      TextOut consumers,
      TextLayerType layer,
      int textColor,
      int boxColor,
      int light,
      TextChange item,
      float alpha,
      float depthUnits
   ) {
      consumers.unsorted(depthUnits > 0.01F);
      drawLines(font, lines, matrix, consumers, layer, textColor, boxColor, light, item, depthUnits, alpha);
      if (depthUnits > 0.01F) {
         int baseRgb = argb(item.color, 1.0F) & 16777215;
         int sideColor = item.sideAuto ? argb(item.color, alpha) : argb(item.sideColor, alpha);
         int layers = Math.min(96, Math.max(2, (int)Math.ceil(depthUnits / 0.35F)));

         for (int i = 1; i <= layers; i++) {
            Matrix4f slice = new Matrix4f(matrix).translate(0.0F, 0.0F, -depthUnits * i / layers);
            drawSlice(font, lines, slice, consumers, layer, sideColor, light, item, item.sideAuto ? baseRgb : -1);
         }
      }

      consumers.unsorted(false);
   }

   private static void line(
      TextRenderer font, String line, float x, float y, int color, TextChange item, int letterBase, int letterCount, WorldTextRenderer.Run run
   ) {
      if (!TextAnimation.perLetter(item)) {
         run.draw(line, x, y, color);
      } else {
         StringBuilder codes = new StringBuilder();
         int k = letterBase;

         for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == 167 && i + 1 < line.length()) {
               codes.append(c).append(line.charAt(++i));
            } else {
               float letterAlpha = TextAnimation.letterAlpha(item, k, letterCount);
               if (letterAlpha > 0.02F) {
                  String before = line.substring(0, i);
                  float lx = x + font.getWidth(before);
                  int a = Math.round((color >>> 24 & 0xFF) * letterAlpha);
                  if (a > 4) {
                     run.draw("" + codes + c, lx, y + TextAnimation.letterDy(item, k, letterCount), a << 24 | color & 16777215);
                  }
               }

               k++;
            }
         }
      }
   }

   private static int[] letterBases(String[] lines) {
      int[] bases = new int[lines.length + 1];

      for (int i = 0; i < lines.length; i++) {
         bases[i + 1] = bases[i] + ANY_CODE.matcher(lines[i]).replaceAll("").length();
      }

      return bases;
   }

   private static void drawSlice(
      TextRenderer font, String[] lines, Matrix4f matrix, TextOut consumers, TextLayerType layer, int color, int light, TextChange item, int darkRgb
   ) {
      float blockHeight = lines.length * 9;
      int widest = 0;

      for (String line : lines) {
         widest = Math.max(widest, font.getWidth(line));
      }

      int[] bases = letterBases(lines);
      int total = bases[lines.length];

      for (int i = 0; i < lines.length; i++) {
         int width = font.getWidth(lines[i]);
         float x = lineX(item.align, widest, width);
         float y = -blockHeight / 2.0F + i * 9;
         if (darkRgb >= 0) {
            line(
               font,
               lines[i],
               x,
               y,
               color | 16777215,
               item,
               bases[i],
               total,
               (piece, px, py, c) -> consumers.text(font, darkened(piece, darkRgb), px, py, c, false, matrix, layer, light)
            );
         } else {
            line(
               font,
               lines[i].replaceAll("§[0-9a-fA-F]", "§r"),
               x,
               y,
               color,
               item,
               bases[i],
               total,
               (piece, px, py, c) -> consumers.text(font, piece, px, py, c, false, matrix, layer, light)
            );
         }
      }
   }

   private static Text darkened(String line, int baseRgb) {
      MutableText out = Text.empty();
      Style style = Style.EMPTY.withColor(shade(baseRgb));
      StringBuilder run = new StringBuilder();

      for (int i = 0; i < line.length(); i++) {
         char c = line.charAt(i);
         if (c == 167 && i + 1 < line.length()) {
            if (!run.isEmpty()) {
               out.append(Text.literal(run.toString()).setStyle(style));
               run.setLength(0);
            }

            Formatting f = Formatting.byCode(line.charAt(++i));
            if (f != null) {
               if (f == Formatting.RESET) {
                  style = Style.EMPTY.withColor(shade(baseRgb));
               } else if (TextColor.fromFormatting(f) != null) {
                  style = Style.EMPTY.withColor(shade(TextColor.fromFormatting(f).getRgb()));
               } else {
                  style = style.withFormatting(f);
               }
            }
         } else {
            run.append(c);
         }
      }

      if (!run.isEmpty()) {
         out.append(Text.literal(run.toString()).setStyle(style));
      }

      return out;
   }

   private static int shade(int rgb) {
      int r = Math.round((rgb >> 16 & 0xFF) * 0.55F);
      int g = Math.round((rgb >> 8 & 0xFF) * 0.55F);
      int b = Math.round((rgb & 0xFF) * 0.55F);
      return r << 16 | g << 8 | b;
   }

   private static void drawLines(
      TextRenderer font,
      String[] lines,
      Matrix4f matrix,
      TextOut consumers,
      TextLayerType layer,
      int textColor,
      int boxColor,
      int light,
      TextChange item,
      float depthUnits,
      float alpha
   ) {
      float blockHeight = lines.length * 9;
      int widest = 0;

      for (String line : lines) {
         widest = Math.max(widest, font.getWidth(line));
      }

      Matrix4f textMatrix = matrix;
      if (boxColor != 0) {
         RenderLayer boxLayer = item.throughBlocks ? RenderLayers.textBackgroundSeeThrough() : RenderLayers.textBackground();
         Matrix4f boxMatrix = new Matrix4f(matrix).translate(0.0F, 0.0F, -depthUnits);

         for (int i = 0; i < lines.length; i++) {
            int width = font.getWidth(lines[i]);
            float x = lineX(item.align, widest, width);
            float y = -blockHeight / 2.0F + i * 9;
            consumers.add(boxLayer, box -> quad(box, boxMatrix, x - 1.0F, y - 1.0F, x + width, y + 9.0F, boxColor, light));
         }

         float scale = Math.max(0.001F, item.size) / 9.0F;
         float lift = 0.06F + 0.004F / scale;
         textMatrix = new Matrix4f(matrix).translate(0.0F, 0.0F, lift);
      }

      int[] bases = letterBases(lines);
      int total = bases[lines.length];
      Matrix4f faceMatrix = textMatrix;
      if (item.outline) {
         int outlineColor = argb(item.outlineColor, alpha);
         Matrix4f behind = new Matrix4f(textMatrix).translate(0.0F, 0.0F, -0.02F);

         for (int i = 0; i < lines.length; i++) {
            String plain = lines[i].replaceAll("§[0-9a-fA-F]", "§r");
            int width = font.getWidth(lines[i]);
            float x = lineX(item.align, widest, width);
            float y = -blockHeight / 2.0F + i * 9;

            for (float[] o : OUTLINE) {
               line(
                  font,
                  plain,
                  x + o[0],
                  y + o[1],
                  outlineColor,
                  item,
                  bases[i],
                  total,
                  (piece, px, py, c) -> consumers.text(font, piece, px, py, c, false, behind, layer, light)
               );
            }
         }
      }

      for (int i = 0; i < lines.length; i++) {
         String line = lines[i];
         int width = font.getWidth(line);
         float x = lineX(item.align, widest, width);
         float y = -blockHeight / 2.0F + i * 9;
         boolean shadow = item.shadow && depthUnits <= 0.01F;
         line(
            font, line, x, y, textColor, item, bases[i], total, (piece, px, py, c) -> consumers.text(font, piece, px, py, c, shadow, faceMatrix, layer, light)
         );
      }
   }

   private static float lineX(int align, int widest, int width) {
      return switch (align) {
         case 0 -> -widest / 2.0F;
         case 2 -> widest / 2.0F - width;
         default -> -width / 2.0F;
      };
   }

   private static void quad(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, int argb, int light) {
      vc.vertex(m, x0, y0, 0.0F).color(argb).light(light);
      vc.vertex(m, x0, y1, 0.0F).color(argb).light(light);
      vc.vertex(m, x1, y1, 0.0F).color(argb).light(light);
      vc.vertex(m, x1, y0, 0.0F).color(argb).light(light);
   }

   private static int argb(float[] rgba, float alpha) {
      int a = Math.round(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F);
      int r = Math.round(Math.max(0.0F, Math.min(1.0F, rgba[0])) * 255.0F);
      int g = Math.round(Math.max(0.0F, Math.min(1.0F, rgba[1])) * 255.0F);
      int b = Math.round(Math.max(0.0F, Math.min(1.0F, rgba[2])) * 255.0F);
      return a << 24 | r << 16 | g << 8 | b;
   }

   static int visibleLength(String text) {
      return ANY_CODE.matcher(text).replaceAll("").replace("\n", "").length();
   }

   static String typewriterCut(String text, int visible) {
      StringBuilder out = new StringBuilder();
      int count = 0;

      for (int i = 0; i < text.length(); i++) {
         char c = text.charAt(i);
         if (c == 167 && i + 1 < text.length()) {
            out.append(c).append(text.charAt(i + 1));
            i++;
         } else if (c == '\n') {
            out.append(c);
         } else {
            if (count >= visible) {
               break;
            }

            out.append(c);
            count++;
         }
      }

      return out.toString();
   }

   private interface Run {
      void draw(String var1, float var2, float var3, int var4);
   }
}
