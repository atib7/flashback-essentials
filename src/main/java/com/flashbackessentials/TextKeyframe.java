package com.flashbackessentials;

import com.flashbackessentials.ui.EssentialsUi;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.google.gson.annotations.JsonAdapter;
import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.KeyframeType;
import com.moulberry.flashback.keyframe.change.KeyframeChange;
import com.moulberry.flashback.keyframe.interpolation.InterpolationType;
import com.moulberry.flashback.spline.CatmullRom;
import com.moulberry.flashback.spline.Hermite;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.type.ImString;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.function.Function;
import org.joml.Vector3d;

@JsonAdapter(TextKeyframe.Adapter.class)
public class TextKeyframe extends Keyframe {
   public static final int ALIGN_LEFT = 0;
   public static final int ALIGN_CENTER = 1;
   public static final int ALIGN_RIGHT = 2;
   private static final String[] ALIGNMENTS = new String[]{"Left", "Center", "Right"};
   private static final int TEXT_CAPACITY = 4096;
   public String text = "Your text";
   public int align = 1;
   public double x;
   public double y;
   public double z;
   public float yaw;
   public float pitch;
   public float roll;
   public float size = 0.5F;
   public float[] color = new float[]{1.0F, 1.0F, 1.0F, 1.0F};
   public boolean shadow = true;
   public boolean background = false;
   public float[] backgroundColor = new float[]{0.0F, 0.0F, 0.0F, 0.55F};
   public boolean throughBlocks = false;
   public boolean worldLight = false;
   public boolean bothSides = true;
   public float reveal = 1.0F;
   public boolean faceCamera = false;
   public double number = 0.0;
   public int numberStyle = 0;
   public int decimals = 0;
   public float depth = 0.0F;
   public float[] sideColor = new float[]{0.35F, 0.35F, 0.35F};
   public boolean sideAuto = true;
   public String font = "";
   public String fontName = "";
   public int animIn = 0;
   public int animOut = 0;
   public float animSeconds = 0.6F;
   public boolean wave = false;
   public float waveHeight = 1.5F;
   public boolean outline = false;
   public float[] outlineColor = new float[]{0.0F, 0.0F, 0.0F};
   private static TextKeyframe editing;
   private static ImString editBuffer;
   private static final ImString fontSearch = new ImString(128);
   private static final int STAR_YELLOW = -16721921;
   private static final int STAR_OUTLINE = -3618616;

   @Override
   public KeyframeType<?> keyframeType() {
      return TextKeyframeType.INSTANCE;
   }

   @Override
   public Keyframe copy() {
      TextKeyframe c = new TextKeyframe();
      c.interpolationType(this.interpolationType());
      c.text = this.text;
      c.align = this.align;
      c.x = this.x;
      c.y = this.y;
      c.z = this.z;
      c.yaw = this.yaw;
      c.pitch = this.pitch;
      c.roll = this.roll;
      c.size = this.size;
      c.color = (float[])this.color.clone();
      c.shadow = this.shadow;
      c.background = this.background;
      c.backgroundColor = (float[])this.backgroundColor.clone();
      c.throughBlocks = this.throughBlocks;
      c.worldLight = this.worldLight;
      c.bothSides = this.bothSides;
      c.reveal = this.reveal;
      c.font = this.font;
      c.fontName = this.fontName;
      c.faceCamera = this.faceCamera;
      c.number = this.number;
      c.numberStyle = this.numberStyle;
      c.decimals = this.decimals;
      c.depth = this.depth;
      c.sideColor = (float[])this.sideColor.clone();
      c.sideAuto = this.sideAuto;
      c.animIn = this.animIn;
      c.animOut = this.animOut;
      c.animSeconds = this.animSeconds;
      c.wave = this.wave;
      c.waveHeight = this.waveHeight;
      c.outline = this.outline;
      c.outlineColor = (float[])this.outlineColor.clone();
      return c;
   }

   @Override
   public KeyframeChange createChange() {
      return TextChange.of(this);
   }

   @Override
   public KeyframeChange createSmoothInterpolatedChange(Keyframe p1, Keyframe p2, Keyframe p3, float t0, float t1, float t2, float t3, float amount) {
      TextKeyframe k0 = this;
      TextKeyframe k1 = (TextKeyframe)p1;
      TextKeyframe k2 = (TextKeyframe)p2;
      TextKeyframe k3 = (TextKeyframe)p3;
      float time1 = t1 - t0;
      float time2 = t2 - t0;
      float time3 = t3 - t0;
      TextChange c = TextChange.of(k1);
      Vector3d pos = CatmullRom.position(
         new Vector3d(this.x, this.y, this.z),
         new Vector3d(k1.x, k1.y, k1.z),
         new Vector3d(k2.x, k2.y, k2.z),
         new Vector3d(k3.x, k3.y, k3.z),
         time1,
         time2,
         time3,
         amount
      );
      c.x = pos.x;
      c.y = pos.y;
      c.z = pos.z;
      c.yaw = CatmullRom.degrees(this.yaw, k1.yaw, k2.yaw, k3.yaw, time1, time2, time3, amount);
      c.pitch = CatmullRom.value(this.pitch, k1.pitch, k2.pitch, k3.pitch, time1, time2, time3, amount);
      c.roll = CatmullRom.degrees(this.roll, k1.roll, k2.roll, k3.roll, time1, time2, time3, amount);
      c.size = Math.max(0.01F, (float)SmoothJoins.steady(this.size, k1.size, k2.size, k3.size, time1, time2, time3, amount));
      c.reveal = clamp01((float)SmoothJoins.steady(this.reveal, k1.reveal, k2.reveal, k3.reveal, time1, time2, time3, amount));
      c.number = SmoothJoins.steady(this.number, k1.number, k2.number, k3.number, time1, time2, time3, amount);
      c.depth = Math.max(0.0F, (float)SmoothJoins.steady(this.depth, k1.depth, k2.depth, k3.depth, time1, time2, time3, amount));

      for (int i = 0; i < 3; i++) {
         c.sideColor[i] = clamp01((float)SmoothJoins.steady(k0.sideColor[i], k1.sideColor[i], k2.sideColor[i], k3.sideColor[i], time1, time2, time3, amount));
      }

      for (int i = 0; i < 3; i++) {
         c.outlineColor[i] = clamp01(
            (float)SmoothJoins.steady(k0.outlineColor[i], k1.outlineColor[i], k2.outlineColor[i], k3.outlineColor[i], time1, time2, time3, amount)
         );
      }

      c.waveHeight = (float)SmoothJoins.steady(k0.waveHeight, k1.waveHeight, k2.waveHeight, k3.waveHeight, time1, time2, time3, amount);

      for (int i = 0; i < 4; i++) {
         c.color[i] = clamp01((float)SmoothJoins.steady(k0.color[i], k1.color[i], k2.color[i], k3.color[i], time1, time2, time3, amount));
         c.backgroundColor[i] = clamp01(
            (float)SmoothJoins.steady(k0.backgroundColor[i], k1.backgroundColor[i], k2.backgroundColor[i], k3.backgroundColor[i], time1, time2, time3, amount)
         );
      }

      return c;
   }

   @Override
   public KeyframeChange createHermiteInterpolatedChange(Map<Float, Keyframe> keyframes, float tick) {
      TextKeyframe left = null;
      float leftTick = Float.NEGATIVE_INFINITY;
      Map<Float, Vector3d> positions = new HashMap<>();

      for (Entry<Float, Keyframe> e : keyframes.entrySet()) {
         TextKeyframe k = (TextKeyframe)e.getValue();
         positions.put(e.getKey(), new Vector3d(k.x, k.y, k.z));
         if (e.getKey() <= tick && e.getKey() > leftTick) {
            leftTick = e.getKey();
            left = k;
         }
      }

      TextChange c = TextChange.of(left != null ? left : this);
      Vector3d pos = Hermite.position(positions, tick);
      c.x = pos.x;
      c.y = pos.y;
      c.z = pos.z;
      c.yaw = (float)Hermite.degrees(values(keyframes, k -> (double)k.yaw), tick);
      c.pitch = (float)Hermite.value(values(keyframes, k -> (double)k.pitch), tick);
      c.roll = (float)Hermite.degrees(values(keyframes, k -> (double)k.roll), tick);
      c.size = Math.max(0.01F, (float)Hermite.value(values(keyframes, k -> (double)k.size), tick));
      c.reveal = clamp01((float)Hermite.value(values(keyframes, k -> (double)k.reveal), tick));
      c.number = Hermite.value(values(keyframes, k -> k.number), tick);
      c.depth = Math.max(0.0F, (float)Hermite.value(values(keyframes, k -> (double)k.depth), tick));

      for (int i = 0; i < 3; i++) {
         int channel = i;
         c.sideColor[i] = clamp01((float)Hermite.value(values(keyframes, k -> (double)k.sideColor[channel]), tick));
      }

      for (int i = 0; i < 3; i++) {
         int channel = i;
         c.outlineColor[i] = clamp01((float)Hermite.value(values(keyframes, k -> (double)k.outlineColor[channel]), tick));
      }

      c.waveHeight = (float)Hermite.value(values(keyframes, k -> (double)k.waveHeight), tick);

      for (int i = 0; i < 4; i++) {
         int channel = i;
         c.color[i] = clamp01((float)Hermite.value(values(keyframes, k -> (double)k.color[channel]), tick));
         c.backgroundColor[i] = clamp01((float)Hermite.value(values(keyframes, k -> (double)k.backgroundColor[channel]), tick));
      }

      return c;
   }

   private static Map<Float, Double> values(Map<Float, Keyframe> keyframes, Function<TextKeyframe, Double> value) {
      Map<Float, Double> map = new HashMap<>();
      keyframes.forEach((tick, k) -> map.put(tick, value.apply((TextKeyframe)k)));
      return map;
   }

   private static float clamp01(float f) {
      return Math.max(0.0F, Math.min(1.0F, f));
   }

   @Override
   public void renderEditKeyframe(Consumer<Consumer<Keyframe>> update) {
      TextEditor.draw(this, update);
   }

   void fontPickerWidget(Consumer<Consumer<Keyframe>> update, float width) {
      String current = this.font != null && !this.font.isEmpty() ? SystemFonts.nameOf(this.font, this.fontName) : "Minecraft (default)";
      ImGui.setNextItemWidth(width);
      if (ImGui.beginCombo("##flashbacktextFont", current)) {
         if (ImGui.isWindowAppearing()) {
            fontSearch.set("");
            ImGui.setKeyboardFocusHere();
         }

         ImGui.setNextItemWidth(EssentialsUi.px(250.0F));
         ImGui.inputTextWithHint("##flashbacktextFontSearch", "Search fonts", fontSearch);
         String search = fontSearch.get().trim().toLowerCase(Locale.ROOT);
         ImGui.dummy(ImGui.getTextLineHeight(), ImGui.getTextLineHeight());
         ImGui.sameLine();
         if (ImGui.selectable("Minecraft (default)", this.font == null || this.font.isEmpty())) {
            update.accept(k -> {
               ((TextKeyframe)k).font = "";
               ((TextKeyframe)k).fontName = "";
            });
         }

         List<SystemFonts.Entry> fonts = SystemFonts.list();
         if (fonts.isEmpty()) {
            ImGui.textDisabled(EssentialsUi.esc(SystemFonts.searching() ? "Finding fonts on this computer..." : "No fonts found on this computer"));
         }

         List<SystemFonts.Entry> ordered = new ArrayList<>(fonts.size());

         for (SystemFonts.Entry entry : fonts) {
            if (FavouriteFonts.contains(entry.name())) {
               ordered.add(entry);
            }
         }

         int favourites = ordered.size();

         for (SystemFonts.Entry entryx : fonts) {
            if (!FavouriteFonts.contains(entryx.name())) {
               ordered.add(entryx);
            }
         }

         int shown = 0;

         for (int i = 0; i < ordered.size(); i++) {
            SystemFonts.Entry entryxx = ordered.get(i);
            if (search.isEmpty() || entryxx.name().toLowerCase(Locale.ROOT).contains(search)) {
               if (i == favourites && favourites > 0 && shown > 0) {
                  ImGui.separator();
               }

               if (++shown > 400) {
                  ImGui.textDisabled(EssentialsUi.esc("Type to search for more..."));
                  break;
               }

               this.fontRow(entryxx, update);
            }
         }

         ImGui.endCombo();
      }
   }

   private void fontRow(SystemFonts.Entry entry, Consumer<Consumer<Keyframe>> update) {
      boolean favourite = FavouriteFonts.contains(entry.name());
      float size = ImGui.getTextLineHeight();
      float x = ImGui.getCursorScreenPosX();
      float y = ImGui.getCursorScreenPosY();
      boolean rowHovered = ImGui.isMouseHoveringRect(x, y, x + ImGui.getContentRegionAvailX(), y + size);
      if (ImGui.invisibleButton("##star" + entry.key(), size, size)) {
         FavouriteFonts.toggle(entry.name());
         favourite = !favourite;
      }

      boolean starHovered = ImGui.isItemHovered();
      if (starHovered) {
         ImGui.setTooltip(EssentialsUi.esc(favourite ? "Remove from favourites" : "Favourite: keep at the top"));
      }

      if (favourite) {
         drawStar(x + size / 2.0F, y + size / 2.0F, size * 0.48F, -16721921, true);
      } else if (rowHovered) {
         drawStar(x + size / 2.0F, y + size / 2.0F, size * 0.48F, starHovered ? -16721921 : -3618616, false);
      }

      ImGui.sameLine();
      if (ImGui.selectable(entry.name() + "##" + entry.key(), entry.key().equals(this.font))) {
         update.accept(k -> {
            ((TextKeyframe)k).font = entry.key();
            ((TextKeyframe)k).fontName = entry.name();
         });
      }
   }

   private static void drawStar(float cx, float cy, float radius, int colour, boolean filled) {
      ImDrawList list = ImGui.getWindowDrawList();
      float[] px = new float[10];
      float[] py = new float[10];

      for (int i = 0; i < 10; i++) {
         double angle = (-Math.PI / 2) + i * Math.PI / 5.0;
         float r = i % 2 == 0 ? radius : radius * 0.45F;
         px[i] = cx + (float)(Math.cos(angle) * r);
         py[i] = cy + (float)(Math.sin(angle) * r);
      }

      for (int i = 0; i < 10; i++) {
         int j = (i + 1) % 10;
         if (filled) {
            list.addTriangleFilled(cx, cy, px[i], py[i], px[j], py[j], colour);
         } else {
            list.addLine(px[i], py[i], px[j], py[j], colour, EssentialsUi.px(1.5F));
         }
      }
   }

   public JsonObject toJson() {
      JsonObject o = new JsonObject();
      o.addProperty("type", "flashbacktext:text");
      o.addProperty("text", this.text);
      o.addProperty("align", this.align);
      o.addProperty("x", this.x);
      o.addProperty("y", this.y);
      o.addProperty("z", this.z);
      o.addProperty("yaw", this.yaw);
      o.addProperty("pitch", this.pitch);
      o.addProperty("roll", this.roll);
      o.addProperty("size", this.size);
      o.add("color", array(this.color));
      o.addProperty("shadow", this.shadow);
      o.addProperty("background", this.background);
      o.add("background_color", array(this.backgroundColor));
      o.addProperty("through_blocks", this.throughBlocks);
      o.addProperty("world_light", this.worldLight);
      o.addProperty("both_sides", this.bothSides);
      o.addProperty("reveal", this.reveal);
      o.addProperty("face_camera", this.faceCamera);
      o.addProperty("number", this.number);
      o.addProperty("number_style", this.numberStyle);
      o.addProperty("decimals", this.decimals);
      o.addProperty("depth", this.depth);
      o.add("side_color", array(this.sideColor));
      o.addProperty("side_auto", this.sideAuto);
      o.addProperty("font", this.font == null ? "" : this.font);
      o.addProperty("font_name", this.fontName == null ? "" : this.fontName);
      o.addProperty("anim_in", this.animIn);
      o.addProperty("anim_out", this.animOut);
      o.addProperty("anim_seconds", this.animSeconds);
      o.addProperty("wave", this.wave);
      o.addProperty("wave_height", this.waveHeight);
      o.addProperty("outline", this.outline);
      o.add("outline_color", array(this.outlineColor));
      return o;
   }

   public static TextKeyframe fromJson(JsonObject o) {
      TextKeyframe k = new TextKeyframe();
      if (o.has("text")) {
         k.text = o.get("text").getAsString();
      }

      if (o.has("align")) {
         k.align = o.get("align").getAsInt();
      }

      if (o.has("x")) {
         k.x = o.get("x").getAsDouble();
      }

      if (o.has("y")) {
         k.y = o.get("y").getAsDouble();
      }

      if (o.has("z")) {
         k.z = o.get("z").getAsDouble();
      }

      if (o.has("yaw")) {
         k.yaw = o.get("yaw").getAsFloat();
      }

      if (o.has("pitch")) {
         k.pitch = o.get("pitch").getAsFloat();
      }

      if (o.has("roll")) {
         k.roll = o.get("roll").getAsFloat();
      }

      if (o.has("size")) {
         k.size = o.get("size").getAsFloat();
      }

      if (o.has("color")) {
         k.color = floats(o.get("color"), k.color);
      }

      if (o.has("shadow")) {
         k.shadow = o.get("shadow").getAsBoolean();
      }

      if (o.has("background")) {
         k.background = o.get("background").getAsBoolean();
      }

      if (o.has("background_color")) {
         k.backgroundColor = floats(o.get("background_color"), k.backgroundColor);
      }

      if (o.has("through_blocks")) {
         k.throughBlocks = o.get("through_blocks").getAsBoolean();
      }

      if (o.has("world_light")) {
         k.worldLight = o.get("world_light").getAsBoolean();
      }

      if (o.has("both_sides")) {
         k.bothSides = o.get("both_sides").getAsBoolean();
      }

      if (o.has("backgroundColor")) {
         k.backgroundColor = floats(o.get("backgroundColor"), k.backgroundColor);
      }

      if (o.has("throughBlocks")) {
         k.throughBlocks = o.get("throughBlocks").getAsBoolean();
      }

      if (o.has("worldLight")) {
         k.worldLight = o.get("worldLight").getAsBoolean();
      }

      if (o.has("bothSides")) {
         k.bothSides = o.get("bothSides").getAsBoolean();
      }

      if (o.has("reveal")) {
         k.reveal = o.get("reveal").getAsFloat();
      }

      if (o.has("face_camera")) {
         k.faceCamera = o.get("face_camera").getAsBoolean();
      }

      if (o.has("number")) {
         k.number = o.get("number").getAsDouble();
      }

      if (o.has("number_style")) {
         k.numberStyle = o.get("number_style").getAsInt();
      }

      if (o.has("decimals")) {
         k.decimals = o.get("decimals").getAsInt();
      }

      if (o.has("depth")) {
         k.depth = o.get("depth").getAsFloat();
      }

      if (o.has("side_color")) {
         k.sideColor = floats(o.get("side_color"), k.sideColor);
      }

      if (o.has("side_auto")) {
         k.sideAuto = o.get("side_auto").getAsBoolean();
      }

      if (o.has("font")) {
         k.font = o.get("font").getAsString();
      }

      if (o.has("font_name")) {
         k.fontName = o.get("font_name").getAsString();
      }

      if (o.has("fontName")) {
         k.fontName = o.get("fontName").getAsString();
      }

      if (o.has("anim_in")) {
         k.animIn = o.get("anim_in").getAsInt();
      }

      if (o.has("anim_out")) {
         k.animOut = o.get("anim_out").getAsInt();
      }

      if (o.has("anim_seconds")) {
         k.animSeconds = o.get("anim_seconds").getAsFloat();
      }

      if (o.has("wave")) {
         k.wave = o.get("wave").getAsBoolean();
      }

      if (o.has("wave_height")) {
         k.waveHeight = o.get("wave_height").getAsFloat();
      }

      if (o.has("outline")) {
         k.outline = o.get("outline").getAsBoolean();
      }

      if (o.has("outline_color")) {
         k.outlineColor = floats(o.get("outline_color"), k.outlineColor);
      }

      return k;
   }

   public static boolean looksLikeOldText(JsonObject o) {
      return !o.has("type") && o.has("text") && o.has("reveal") && o.has("bothSides");
   }

   public static TextKeyframe read(JsonObject object, JsonDeserializationContext context) {
      TextKeyframe keyframe = fromJson(object);
      JsonElement interpolation = object.has("interpolation_type") ? object.get("interpolation_type") : object.get("interpolationType");
      if (interpolation != null && !interpolation.isJsonNull()) {
         keyframe.interpolationType(context.deserialize(interpolation, InterpolationType.class));
      }

      return keyframe;
   }

   private static JsonArray array(float[] values) {
      JsonArray a = new JsonArray();

      for (float v : values) {
         a.add(v);
      }

      return a;
   }

   private static float[] floats(JsonElement element, float[] fallback) {
      JsonArray a = element.getAsJsonArray();
      if (a.size() != fallback.length) {
         return fallback;
      } else {
         float[] r = new float[a.size()];

         for (int i = 0; i < r.length; i++) {
            r[i] = a.get(i).getAsFloat();
         }

         return r;
      }
   }

   public static class Adapter implements JsonSerializer<TextKeyframe>, JsonDeserializer<TextKeyframe> {
      public JsonElement serialize(TextKeyframe src, Type typeOfSrc, JsonSerializationContext context) {
         JsonObject object = src.toJson();
         object.add("interpolation_type", context.serialize(src.interpolationType()));
         return object;
      }

      public TextKeyframe deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
         return TextKeyframe.read(json.getAsJsonObject(), context);
      }
   }
}
