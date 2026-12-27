package com.flashbackessentials;

import com.flashbackessentials.presets.PresetDropdown;
import com.flashbackessentials.presets.PresetStore;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.moulberry.flashback.keyframe.Keyframe;
import java.util.List;
import java.util.function.Consumer;

public final class TextStylePresets {
   private static TextKeyframe editing;
   private static Consumer<Consumer<Keyframe>> update;
   private static final float[] WHITE = new float[]{1.0F, 1.0F, 1.0F, 1.0F};
   private static final float[] BLACK_BOX = new float[]{0.0F, 0.0F, 0.0F, 0.55F};
   private static final float[] BLACK = new float[]{0.0F, 0.0F, 0.0F};
   static final List<PresetDropdown.BuiltIn> BUILT_IN = List.of(
      new PresetDropdown.BuiltIn("Title", "big, outline, pops in", style(1.2F, WHITE, true, false, BLACK_BOX, true, BLACK, 0.0F, 1, 6, 1, false)),
      new PresetDropdown.BuiltIn("Subtitle", "small, dark box, fades", style(0.35F, WHITE, false, true, BLACK_BOX, false, BLACK, 0.0F, 1, 1, 1, false)),
      new PresetDropdown.BuiltIn(
         "Lower third", "left, box, slides in", style(0.45F, WHITE, false, true, new float[]{0.08F, 0.35F, 0.85F, 0.8F}, false, BLACK, 0.0F, 0, 5, 4, false)
      ),
      new PresetDropdown.BuiltIn(
         "Neon wave", "glow outline, waving letters", style(0.7F, WHITE, false, false, BLACK_BOX, true, new float[]{0.1F, 0.9F, 1.0F}, 0.0F, 1, 7, 7, true)
      ),
      new PresetDropdown.BuiltIn(
         "Big 3D", "thick 3D letters", style(1.0F, new float[]{1.0F, 0.82F, 0.25F, 1.0F}, false, false, BLACK_BOX, false, BLACK, 0.25F, 1, 2, 1, false)
      )
   );
   public static final PresetDropdown DROPDOWN = new PresetDropdown(
      "flashbackessentialsTextStyles",
      "Text styles",
      '\ue429',
      new PresetStore("text-style-presets.json", "style"),
      () -> BUILT_IN,
      new PresetDropdown.Handler() {
         @Override
         public JsonObject capture() {
            return TextStylePresets.editing == null ? new JsonObject() : TextStylePresets.capture(TextStylePresets.editing);
         }

         @Override
         public void apply(JsonObject data) {
            if (TextStylePresets.update != null) {
               TextStylePresets.update.accept(f -> TextStylePresets.apply((TextKeyframe)f, data));
            }
         }
      },
      false,
      null,
      "Look and animation (not the words or position)",
      360.0F
   );

   private TextStylePresets() {
   }

   private static JsonObject style(
      float size,
      float[] color,
      boolean shadow,
      boolean box,
      float[] boxColor,
      boolean outline,
      float[] outlineColor,
      float depth,
      int align,
      int in,
      int out,
      boolean wave
   ) {
      TextKeyframe k = new TextKeyframe();
      k.size = size;
      k.color = color;
      k.shadow = shadow;
      k.background = box;
      k.backgroundColor = boxColor;
      k.outline = outline;
      k.outlineColor = outlineColor;
      k.depth = depth;
      k.align = align;
      k.animIn = in;
      k.animOut = out;
      k.wave = wave;
      return capture(k);
   }

   static void draw(TextKeyframe k, Consumer<Consumer<Keyframe>> u, float width) {
      editing = k;
      update = u;
      DROPDOWN.draw(width, "Save or load how this text looks");
   }

   static JsonObject capture(TextKeyframe k) {
      JsonObject o = new JsonObject();
      o.addProperty("size", k.size);
      o.add("color", array(k.color));
      o.addProperty("shadow", k.shadow);
      o.addProperty("background", k.background);
      o.add("background_color", array(k.backgroundColor));
      o.addProperty("outline", k.outline);
      o.add("outline_color", array(k.outlineColor));
      o.addProperty("through_blocks", k.throughBlocks);
      o.addProperty("world_light", k.worldLight);
      o.addProperty("both_sides", k.bothSides);
      o.addProperty("face_camera", k.faceCamera);
      o.addProperty("align", k.align);
      o.addProperty("depth", k.depth);
      o.add("side_color", array(k.sideColor));
      o.addProperty("side_auto", k.sideAuto);
      o.addProperty("font", k.font == null ? "" : k.font);
      o.addProperty("font_name", k.fontName == null ? "" : k.fontName);
      o.addProperty("anim_in", k.animIn);
      o.addProperty("anim_out", k.animOut);
      o.addProperty("anim_seconds", k.animSeconds);
      o.addProperty("wave", k.wave);
      o.addProperty("wave_height", k.waveHeight);
      return o;
   }

   static void apply(TextKeyframe k, JsonObject o) {
      TextKeyframe s = TextKeyframe.fromJson(o);
      if (o.has("size")) {
         k.size = s.size;
      }

      if (o.has("color")) {
         k.color = (float[])s.color.clone();
      }

      if (o.has("shadow")) {
         k.shadow = s.shadow;
      }

      if (o.has("background")) {
         k.background = s.background;
      }

      if (o.has("background_color")) {
         k.backgroundColor = (float[])s.backgroundColor.clone();
      }

      if (o.has("outline")) {
         k.outline = s.outline;
      }

      if (o.has("outline_color")) {
         k.outlineColor = (float[])s.outlineColor.clone();
      }

      if (o.has("through_blocks")) {
         k.throughBlocks = s.throughBlocks;
      }

      if (o.has("world_light")) {
         k.worldLight = s.worldLight;
      }

      if (o.has("both_sides")) {
         k.bothSides = s.bothSides;
      }

      if (o.has("face_camera")) {
         k.faceCamera = s.faceCamera;
      }

      if (o.has("align")) {
         k.align = s.align;
      }

      if (o.has("depth")) {
         k.depth = s.depth;
      }

      if (o.has("side_color")) {
         k.sideColor = (float[])s.sideColor.clone();
      }

      if (o.has("side_auto")) {
         k.sideAuto = s.sideAuto;
      }

      if (o.has("font")) {
         k.font = s.font;
      }

      if (o.has("font_name")) {
         k.fontName = s.fontName;
      }

      if (o.has("anim_in")) {
         k.animIn = s.animIn;
      }

      if (o.has("anim_out")) {
         k.animOut = s.animOut;
      }

      if (o.has("anim_seconds")) {
         k.animSeconds = s.animSeconds;
      }

      if (o.has("wave")) {
         k.wave = s.wave;
      }

      if (o.has("wave_height")) {
         k.waveHeight = s.waveHeight;
      }
   }

   private static JsonArray array(float[] values) {
      JsonArray a = new JsonArray();

      for (float v : values) {
         a.add(v);
      }

      return a;
   }
}
