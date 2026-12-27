package com.flashbackessentials;

import com.flashbackessentials.ui.EssentialsUi;
import com.moulberry.flashback.keyframe.Keyframe;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.ImGuiInputTextCallbackData;
import imgui.moulberry90.callback.ImGuiInputTextCallback;
import imgui.moulberry90.type.ImInt;
import imgui.moulberry90.type.ImString;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;

public final class TextEditor {
   private static float LABEL = 92.0F;
   private static float WIDTH = 340.0F;
   private static final int MUTED = -5858406;
   private static final int FAINT = -8753298;
   private static final int X_RED = -11840539;
   private static final int Y_GREEN = -10835113;
   private static final int Z_BLUE = -2060470;
   private static final int ACCENT = -1543398;
   private static final int OFF = -12766157;
   private static final int NEW_PURPLE = -560733;
   public static final char ICON_CAMERA = '\ue412';
   public static final char ICON_TARGET = '\ue55c';
   public static final char ICON_EYE = '\ue8f4';
   public static final char ICON_DELETE = '\ue872';
   public static final char ICON_ALIGN_LEFT = '\ue236';
   public static final char ICON_ALIGN_CENTER = '\ue234';
   public static final char ICON_ALIGN_RIGHT = '\ue237';
   public static final char[] ICONS = new char[]{'\ue412', '\ue55c', '\ue8f4', '\ue872', '\ue236', '\ue234', '\ue237'};
   private static final int TEXT_CAPACITY = 4096;
   private static TextKeyframe editing;
   private static ImString textBuffer;
   private static final ImString hexBuffer = new ImString(16);
   private static boolean hexActive;
   private static int selStart;
   private static int selEnd;
   private static int cursor;
   private static String pendingText;
   private static final ImGuiInputTextCallback CALLBACK = new ImGuiInputTextCallback() {
      public void accept(ImGuiInputTextCallbackData data) {
         TextEditor.selStart = Math.min(data.getSelectionStart(), data.getSelectionEnd());
         TextEditor.selEnd = Math.max(data.getSelectionStart(), data.getSelectionEnd());
         TextEditor.cursor = data.getCursorPos();
      }
   };
   private static final float[][] QUICK_COLOURS = new float[][]{
      {1.0F, 1.0F, 1.0F}, {1.0F, 0.82F, 0.25F}, {1.0F, 0.33F, 0.33F}, {0.33F, 1.0F, 1.0F}, {0.33F, 1.0F, 0.33F}, {0.0F, 0.0F, 0.0F}
   };
   private static final String[] QUICK_NAMES = new String[]{"White", "Gold", "Red", "Aqua", "Green", "Black"};
   private static final String[][] FORMATS = new String[][]{{"B", "l", "Bold"}, {"I", "o", "Italic"}, {"U", "n", "Underline"}, {"S", "m", "Strikethrough"}};
   private static final String[] COLOUR_CODES = new String[]{"f", "6", "e", "a", "b", "c", "d", "9", "7", "0"};
   private static final int[] COLOUR_VALUES = new int[]{-1, -16733441, -11141121, -11141291, -171, -11184641, -43521, -43691, -5592406, -16777216};
   private static final String[] COLOUR_NAMES = new String[]{"White", "Gold", "Yellow", "Green", "Aqua", "Red", "Pink", "Blue", "Grey", "Black"};

   private TextEditor() {
   }

   public static void draw(TextKeyframe k, Consumer<Consumer<Keyframe>> update) {
      LABEL = EssentialsUi.px(92.0F);
      WIDTH = EssentialsUi.px(340.0F);
      if (editing != k || textBuffer == null) {
         editing = k;
         textBuffer = new ImString(k.text == null ? "" : k.text, 4096);
         selStart = selEnd = cursor = textBuffer.get().getBytes(StandardCharsets.UTF_8).length;
      }

      if (pendingText != null) {
         String value = pendingText;
         pendingText = null;
         textBuffer.set(value);
         update.accept(f -> ((TextKeyframe)f).text = value);
      }

      drawInner(k, update);
   }

   private static void drawInner(TextKeyframe k, Consumer<Consumer<Keyframe>> update) {
      boolean advanced = EssentialsUi.keyframeHeader("text", "Text", k, update, LABEL + WIDTH);
      if (Features.PRESETS.on()) {
         label("Presets");
         TextStylePresets.draw(k, update, WIDTH);
      }

      ImGui.spacing();
      if (advanced) {
         toolbar();
      }

      ImGui.setNextItemWidth(LABEL + WIDTH);
      if (ImGui.inputTextMultiline("##flashbacktextText", textBuffer, LABEL + WIDTH, EssentialsUi.px(58.0F), 524288, CALLBACK)) {
         String value = textBuffer.get();
         update.accept(f -> ((TextKeyframe)f).text = value);
      }

      if (!advanced) {
         simple(k, update);
         ImGui.separator();
         keepOnScreen();
      } else {
         label("Font");
         k.fontPickerWidget(update, WIDTH);
         ImGui.spacing();
         float room = Math.max(EssentialsUi.px(160.0F), ImGui.getMainViewport().getWorkSizeY() - EssentialsUi.px(290.0F));
         ImGui.setNextWindowSizeConstraints(LABEL + WIDTH + EssentialsUi.px(24.0F), 0.0F, LABEL + WIDTH + EssentialsUi.px(24.0F), room);
         ImGui.beginChild("##flashbacktextSections", LABEL + WIDTH + EssentialsUi.px(24.0F), 0.0F, 32, 0);
         if (section("Transform", true, false, k.faceCamera ? "Faces camera" : "Fixed rotation")) {
            transform(k, update);
         }

         if (section("Look", true, false, String.format(Locale.ROOT, "%.2f blocks", k.size))) {
            look(k, update);
         }

         String animSummary = k.animIn == 0 && k.animOut == 0 && !k.wave
            ? String.format(Locale.ROOT, "Opacity %.0f%% · Typed %.0f%%", k.color[3] * 100.0F, k.reveal * 100.0F)
            : (k.animIn != 0 ? "In: " + TextAnimation.NAMES[k.animIn] : "")
               + (k.animOut != 0 ? (k.animIn != 0 ? " · " : "") + "Out: " + TextAnimation.OUT_NAMES[k.animOut] : "")
               + (!k.wave ? "" : (k.animIn == 0 && k.animOut == 0 ? "" : " · ") + "Wave");
         if (section("Animation", false, true, animSummary)) {
            animation(k, update);
         }

         boolean hasCounter = k.text != null && k.text.contains("{n}");
         if (section("Counter", false, true, hasCounter ? "{n} = " + Counter.format(k.number, k.numberStyle, k.decimals) : "Off")) {
            counter(k, update, hasCounter);
         }

         if (section("3D text", false, true, k.depth > 0.001F ? String.format(Locale.ROOT, "%.2f blocks deep", k.depth) : "Flat")) {
            threeD(k, update);
         }

         ImGui.endChild();
         ImGui.separator();
         keepOnScreen();
      }
   }

   private static void simple(TextKeyframe k, Consumer<Consumer<Keyframe>> update) {
      label("Size");
      float[] size = new float[]{k.size};
      ImGui.setNextItemWidth(WIDTH);
      if (ImGui.dragFloat("##simpleSize", size, 0.01F, 0.02F, 64.0F, "%.2f blocks")) {
         float v = Math.max(0.02F, size[0]);
         update.accept(f -> ((TextKeyframe)f).size = v);
      }

      label("Colour");
      float[] rgb = new float[]{k.color[0], k.color[1], k.color[2]};
      if (ImGui.colorEdit3("##simpleColour", rgb, 160)) {
         update.accept(f -> {
            TextKeyframe t = (TextKeyframe)f;
            t.color = new float[]{rgb[0], rgb[1], rgb[2], t.color[3]};
         });
      }

      for (int i = 0; i < QUICK_COLOURS.length; i++) {
         ImGui.sameLine(0.0F, EssentialsUi.px(i == 0 ? 10.0F : 4.0F));
         float[] c = QUICK_COLOURS[i];
         int abgr = 0xFF000000 | Math.round(c[2] * 255.0F) << 16 | Math.round(c[1] * 255.0F) << 8 | Math.round(c[0] * 255.0F);
         ImGui.pushStyleColor(21, abgr);
         ImGui.pushStyleColor(22, abgr);
         ImGui.pushStyleColor(23, abgr);
         if (ImGui.button("##quick" + i, ImGui.getFrameHeight(), ImGui.getFrameHeight())) {
            update.accept(f -> {
               TextKeyframe t = (TextKeyframe)f;
               t.color = new float[]{c[0], c[1], c[2], t.color[3]};
            });
         }

         ImGui.popStyleColor(3);
         ImGui.setItemTooltip(QUICK_NAMES[i]);
      }

      label("Comes in");
      float half = (WIDTH - EssentialsUi.px(8.0F)) / 2.0F;
      ImGui.setNextItemWidth(half);
      ImInt in = new ImInt(k.animIn);
      if (ImGui.combo("##simpleIn", in, TextAnimation.NAMES)) {
         int v = in.get();
         update.accept(f -> ((TextKeyframe)f).animIn = v);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Set on the first keyframe"));
      ImGui.sameLine(0.0F, EssentialsUi.px(8.0F));
      ImGui.setNextItemWidth(half);
      ImInt out = new ImInt(k.animOut);
      if (ImGui.combo("##simpleOut", out, TextAnimation.OUT_NAMES)) {
         int v = out.get();
         update.accept(f -> ((TextKeyframe)f).animOut = v);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Goes out (set on the last keyframe)"));
      label("Place");
      if (ImGui.button("\ue412  In front of camera##simpleInFront")) {
         update.accept(f -> TextKeyframeType.placeInFrontOfCamera((TextKeyframe)f));
      }

      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      if (!k.faceCamera) {
         ImGui.pushStyleColor(21, -12766157);
      }

      if (ImGui.button("\ue8f4  Face camera##simpleFace")) {
         boolean v = !k.faceCamera;
         update.accept(f -> ((TextKeyframe)f).faceCamera = v);
      }

      if (!k.faceCamera) {
         ImGui.popStyleColor();
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Always turn to face the camera"));
      ImGui.spacing();
      hint("More (box, outline, 3D, counter...): Advanced");
   }

   private static void keepOnScreen() {
      float top = ImGui.getMainViewport().getWorkPosY();
      float bottom = top + ImGui.getMainViewport().getWorkSizeY();
      float y = ImGui.getWindowPosY();
      float height = ImGui.getWindowHeight();
      if (y + height > bottom - 4.0F) {
         ImGui.setWindowPos(ImGui.getWindowPosX(), Math.max(top + 4.0F, bottom - 4.0F - height));
      }
   }

   static String time(int ticks) {
      int seconds = ticks / 20;
      return String.format(Locale.ROOT, "%02d:%02d.%02d", seconds / 60, seconds % 60, ticks % 20 * 5);
   }

   private static void toolbar() {
      for (String[] f : FORMATS) {
         if (ImGui.button(f[0] + "##fmt" + f[1], EssentialsUi.px(22.0F), EssentialsUi.px(22.0F))) {
            wrapSelection("&" + f[1]);
         }

         ImGui.setItemTooltip(EssentialsUi.esc(f[2] + " (&" + f[1] + ")"));
         ImGui.sameLine(0.0F, EssentialsUi.px(3.0F));
      }

      ImGui.sameLine(0.0F, EssentialsUi.px(10.0F));

      for (int i = 0; i < COLOUR_CODES.length; i++) {
         ImGui.pushStyleColor(21, COLOUR_VALUES[i]);
         ImGui.pushStyleColor(22, COLOUR_VALUES[i]);
         ImGui.pushStyleColor(23, COLOUR_VALUES[i]);
         if (ImGui.button("##col" + COLOUR_CODES[i], EssentialsUi.px(16.0F), EssentialsUi.px(16.0F))) {
            wrapSelection("&" + COLOUR_CODES[i]);
         }

         ImGui.popStyleColor(3);
         ImGui.setItemTooltip(EssentialsUi.esc(COLOUR_NAMES[i] + " (&" + COLOUR_CODES[i] + ")"));
         ImGui.sameLine(0.0F, EssentialsUi.px(3.0F));
      }

      ImGui.newLine();
   }

   private static void wrapSelection(String code) {
      String text = textBuffer.get();
      byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
      int start = charIndex(bytes, selStart);
      int end = charIndex(bytes, selEnd);
      int at = charIndex(bytes, cursor);
      String result;
      if (end > start) {
         result = text.substring(0, start) + code + text.substring(start, end) + "&r" + text.substring(end);
         String before = result.substring(0, start + code.length());
         selStart = before.getBytes(StandardCharsets.UTF_8).length;
         selEnd = selStart + text.substring(start, end).getBytes(StandardCharsets.UTF_8).length;
         cursor = selEnd;
      } else {
         result = text.substring(0, at) + code + text.substring(at);
      }

      pendingText = result;
   }

   private static int charIndex(byte[] utf8, int byteOffset) {
      byteOffset = Math.max(0, Math.min(utf8.length, byteOffset));
      return new String(utf8, 0, byteOffset, StandardCharsets.UTF_8).length();
   }

   private static boolean section(String title, boolean openByDefault, boolean isNew, String summary) {
      return EssentialsUi.section("text" + title, title, openByDefault, isNew, summary);
   }

   private static void label(String text) {
      ImGui.alignTextToFramePadding();
      ImGui.pushStyleColor(0, -5858406);
      ImGui.textUnformatted(text);
      ImGui.popStyleColor();
      ImGui.sameLine(LABEL);
   }

   private static void hint(String text) {
      ImGui.setCursorPosX(LABEL);
      ImGui.pushStyleColor(0, -8753298);
      ImGui.textUnformatted(text);
      ImGui.popStyleColor();
   }

   private static boolean axis(String id, String tag, int colour, float[] value, float speed, float min, float max, String format, float width) {
      ImGui.pushStyleColor(21, colour);
      ImGui.pushStyleColor(22, colour);
      ImGui.pushStyleColor(23, colour);
      ImGui.button(tag + "##tag" + id, EssentialsUi.px(18.0F), 0.0F);
      ImGui.popStyleColor(3);
      ImGui.sameLine(0.0F, 0.0F);
      ImGui.setNextItemWidth(width - EssentialsUi.px(18.0F));
      return ImGui.dragFloat("##" + id, value, speed, min, max, format);
   }

   private static boolean iconButton(char icon, String id, String tooltip) {
      boolean clicked = ImGui.button(icon + "##" + id, EssentialsUi.px(26.0F), 0.0F);
      ImGui.setItemTooltip(EssentialsUi.esc(tooltip));
      return clicked;
   }

   private static void transform(TextKeyframe k, Consumer<Consumer<Keyframe>> update) {
      float field = (WIDTH - 2.0F * EssentialsUi.px(26.0F) - 4.0F * EssentialsUi.px(4.0F)) / 3.0F;
      label("Position");
      float[] x = new float[]{(float)k.x};
      float[] y = new float[]{(float)k.y};
      float[] z = new float[]{(float)k.z};
      if (axis("px", "X", -11840539, x, 0.05F, -3.0E7F, 3.0E7F, "%.2f", field)) {
         update.accept(f -> ((TextKeyframe)f).x = x[0]);
      }

      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      if (axis("py", "Y", -10835113, y, 0.05F, -3.0E7F, 3.0E7F, "%.2f", field)) {
         update.accept(f -> ((TextKeyframe)f).y = y[0]);
      }

      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      if (axis("pz", "Z", -2060470, z, 0.05F, -3.0E7F, 3.0E7F, "%.2f", field)) {
         update.accept(f -> ((TextKeyframe)f).z = z[0]);
      }

      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      if (iconButton('\ue412', "infront", "Place in front of the camera")) {
         update.accept(f -> TextKeyframeType.placeInFrontOfCamera((TextKeyframe)f));
      }

      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      if (iconButton('\ue55c', "tocam", "Move to the camera")) {
         Vec3d cam = MinecraftClient.getInstance().gameRenderer.getCamera().getCameraPos();
         update.accept(f -> {
            TextKeyframe t = (TextKeyframe)f;
            t.x = cam.x;
            t.y = cam.y;
            t.z = cam.z;
         });
      }

      label("Rotation");
      ImGui.beginDisabled(k.faceCamera);
      float[] yaw = new float[]{k.yaw};
      float[] pitch = new float[]{k.pitch};
      float[] roll = new float[]{k.roll};
      if (axis("ry", "Y", -11840539, yaw, 0.5F, -360.0F, 360.0F, "%.1f°", field)) {
         update.accept(f -> ((TextKeyframe)f).yaw = yaw[0]);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Yaw"));
      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      if (axis("rp", "P", -10835113, pitch, 0.5F, -90.0F, 90.0F, "%.1f°", field)) {
         update.accept(f -> ((TextKeyframe)f).pitch = pitch[0]);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Pitch"));
      ImGui.endDisabled();
      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      if (axis("rr", "R", -2060470, roll, 0.5F, -360.0F, 360.0F, "%.1f°", field)) {
         update.accept(f -> ((TextKeyframe)f).roll = roll[0]);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Roll"));
      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      if (iconButton('\ue8f4', "facenow", "Turn to face the camera now")) {
         update.accept(f -> TextKeyframeType.faceCamera((TextKeyframe)f));
      }

      ImGui.setCursorPosX(LABEL);
      if (ImGui.checkbox("Always face the camera", k.faceCamera)) {
         boolean v = !k.faceCamera;
         update.accept(f -> ((TextKeyframe)f).faceCamera = v);
      }

      ImGui.spacing();
   }

   private static void look(TextKeyframe k, Consumer<Consumer<Keyframe>> update) {
      label("Size");
      float[] size = new float[]{k.size};
      ImGui.setNextItemWidth(WIDTH - 3.0F * EssentialsUi.px(28.0F) - EssentialsUi.px(8.0F));
      if (ImGui.dragFloat("##size", size, 0.01F, 0.02F, 64.0F, "%.2f blocks")) {
         float v = Math.max(0.02F, size[0]);
         update.accept(f -> ((TextKeyframe)f).size = v);
      }

      ImGui.sameLine(0.0F, EssentialsUi.px(8.0F));
      char[] alignIcons = new char[]{'\ue236', '\ue234', '\ue237'};
      String[] alignNames = new String[]{"Align left", "Align centre", "Align right"};

      for (int i = 0; i < 3; i++) {
         boolean on = k.align == i;
         if (!on) {
            ImGui.pushStyleColor(21, -12766157);
         }

         if (ImGui.button(alignIcons[i] + "##align" + i, EssentialsUi.px(26.0F), 0.0F)) {
            int v = i;
            update.accept(f -> ((TextKeyframe)f).align = v);
         }

         if (!on) {
            ImGui.popStyleColor();
         }

         ImGui.setItemTooltip(EssentialsUi.esc(alignNames[i]));
         if (i < 2) {
            ImGui.sameLine(0.0F, EssentialsUi.px(2.0F));
         }
      }

      label("Colour");
      float[] rgb = new float[]{k.color[0], k.color[1], k.color[2]};
      if (ImGui.colorEdit3("##colour", rgb, 160)) {
         update.accept(f -> {
            TextKeyframe t = (TextKeyframe)f;
            t.color = new float[]{rgb[0], rgb[1], rgb[2], t.color[3]};
         });
      }

      ImGui.sameLine(0.0F, EssentialsUi.px(6.0F));
      ImGui.setNextItemWidth(EssentialsUi.px(84.0F));
      if (!hexActive) {
         hexBuffer.set(hex(k.color));
      }

      boolean entered = ImGui.inputText("##hex", hexBuffer, 72);
      boolean left = ImGui.isItemDeactivatedAfterEdit();
      hexActive = ImGui.isItemActive();
      if (entered || left) {
         float[] parsed = parseHex(hexBuffer.get());
         if (parsed != null) {
            update.accept(f -> {
               TextKeyframe t = (TextKeyframe)f;
               t.color = new float[]{parsed[0], parsed[1], parsed[2], t.color[3]};
            });
         }
      }

      ImGui.sameLine(0.0F, EssentialsUi.px(6.0F));
      ImGui.setNextItemWidth(WIDTH - EssentialsUi.px(24.0F) - EssentialsUi.px(6.0F) - EssentialsUi.px(84.0F) - EssentialsUi.px(6.0F));
      float[] opacity = new float[]{k.color[3] * 100.0F};
      if (ImGui.sliderFloat("##opacity", opacity, 0.0F, 100.0F, "Opacity %.0f%%")) {
         float v = opacity[0] / 100.0F;
         update.accept(f -> ((TextKeyframe)f).color[3] = v);
      }

      label("Box");
      if (ImGui.checkbox("##box", k.background)) {
         boolean v = !k.background;
         update.accept(f -> ((TextKeyframe)f).background = v);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Background box"));
      ImGui.sameLine(0.0F, EssentialsUi.px(6.0F));
      ImGui.beginDisabled(!k.background);
      float[] boxRgb = new float[]{k.backgroundColor[0], k.backgroundColor[1], k.backgroundColor[2]};
      if (ImGui.colorEdit3("##boxcolour", boxRgb, 160)) {
         update.accept(f -> {
            TextKeyframe t = (TextKeyframe)f;
            t.backgroundColor = new float[]{boxRgb[0], boxRgb[1], boxRgb[2], t.backgroundColor[3]};
         });
      }

      ImGui.sameLine(0.0F, EssentialsUi.px(6.0F));
      ImGui.setNextItemWidth(WIDTH - EssentialsUi.px(24.0F) - EssentialsUi.px(6.0F) - EssentialsUi.px(24.0F) - EssentialsUi.px(6.0F));
      float[] boxOpacity = new float[]{k.backgroundColor[3] * 100.0F};
      if (ImGui.sliderFloat("##boxopacity", boxOpacity, 0.0F, 100.0F, "Box opacity %.0f%%")) {
         float v = boxOpacity[0] / 100.0F;
         update.accept(f -> ((TextKeyframe)f).backgroundColor[3] = v);
      }

      ImGui.endDisabled();
      label("Outline");
      if (ImGui.checkbox("##outline", k.outline)) {
         boolean v = !k.outline;
         update.accept(f -> ((TextKeyframe)f).outline = v);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Letter outline"));
      ImGui.sameLine(0.0F, EssentialsUi.px(6.0F));
      ImGui.beginDisabled(!k.outline);
      float[] outlineRgb = (float[])k.outlineColor.clone();
      if (ImGui.colorEdit3("##outlinecolour", outlineRgb, 160)) {
         update.accept(f -> ((TextKeyframe)f).outlineColor = (float[])outlineRgb.clone());
      }

      ImGui.endDisabled();
      StringBuilder onx = new StringBuilder();
      if (k.shadow && k.depth <= 0.001F) {
         onx.append("Shadow, ");
      }

      if (k.bothSides) {
         onx.append("From behind, ");
      }

      if (k.throughBlocks) {
         onx.append("Through blocks, ");
      }

      if (k.worldLight) {
         onx.append("World lighting, ");
      }

      String moreLabel = onx.isEmpty() ? "More" : "More (" + onx.substring(0, onx.length() - 2) + ")";
      ImGui.setCursorPosX(LABEL - ImGui.getTreeNodeToLabelSpacing());
      if (!ImGui.treeNodeEx(EssentialsUi.esc(moreLabel) + "###flashbacktextMore", 8)) {
         ImGui.spacing();
      } else {
         float second = LABEL + WIDTH / 2.0F;
         ImGui.setCursorPosX(LABEL);
         ImGui.beginDisabled(k.depth > 0.001F);
         if (ImGui.checkbox("Shadow", k.shadow)) {
            boolean v = !k.shadow;
            update.accept(f -> ((TextKeyframe)f).shadow = v);
         }

         ImGui.endDisabled();
         if (k.depth > 0.001F) {
            ImGui.setItemTooltip(EssentialsUi.esc("Off for 3D text"));
         }

         ImGui.sameLine(second);
         if (ImGui.checkbox("Readable from behind", k.bothSides)) {
            boolean v = !k.bothSides;
            update.accept(f -> ((TextKeyframe)f).bothSides = v);
         }

         ImGui.setCursorPosX(LABEL);
         if (ImGui.checkbox("Show through blocks", k.throughBlocks)) {
            boolean v = !k.throughBlocks;
            update.accept(f -> ((TextKeyframe)f).throughBlocks = v);
         }

         ImGui.sameLine(second);
         if (ImGui.checkbox("World lighting", k.worldLight)) {
            boolean v = !k.worldLight;
            update.accept(f -> ((TextKeyframe)f).worldLight = v);
         }

         ImGui.spacing();
      }
   }

   private static void animation(TextKeyframe k, Consumer<Consumer<Keyframe>> update) {
      label("Opacity");
      ImGui.setNextItemWidth(WIDTH);
      float[] opacity = new float[]{k.color[3] * 100.0F};
      if (ImGui.sliderFloat("##animopacity", opacity, 0.0F, 100.0F, "%.0f%%")) {
         float v = opacity[0] / 100.0F;
         update.accept(f -> ((TextKeyframe)f).color[3] = v);
      }

      hint("0% on a keyframe fades it");
      label("Typewriter");
      ImGui.setNextItemWidth(WIDTH);
      float[] reveal = new float[]{k.reveal * 100.0F};
      if (ImGui.sliderFloat("##typewriter", reveal, 0.0F, 100.0F, "%.0f%% typed")) {
         float v = Math.max(0.0F, Math.min(1.0F, reveal[0] / 100.0F));
         update.accept(f -> ((TextKeyframe)f).reveal = v);
      }

      hint("Types up to the next keyframe");
      ImGui.spacing();
      label("In / Out");
      float third = (WIDTH - EssentialsUi.px(8.0F)) / 3.0F;
      ImGui.setNextItemWidth(third);
      ImInt in = new ImInt(k.animIn);
      if (ImGui.combo("##animIn", in, TextAnimation.NAMES)) {
         int v = in.get();
         update.accept(f -> ((TextKeyframe)f).animIn = v);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("In (set on the first keyframe)"));
      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      ImGui.setNextItemWidth(third);
      ImInt out = new ImInt(k.animOut);
      if (ImGui.combo("##animOut", out, TextAnimation.OUT_NAMES)) {
         int v = out.get();
         update.accept(f -> ((TextKeyframe)f).animOut = v);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Out (set on the last keyframe)"));
      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      ImGui.setNextItemWidth(WIDTH - 2.0F * third - EssentialsUi.px(8.0F));
      float[] seconds = new float[]{k.animSeconds};
      if (ImGui.sliderFloat("##animSeconds", seconds, 0.1F, 3.0F, "%.1f s")) {
         float v = Math.max(0.05F, seconds[0]);
         update.accept(f -> ((TextKeyframe)f).animSeconds = v);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Animation length"));
      label("Wave");
      if (ImGui.checkbox("##wave", k.wave)) {
         boolean v = !k.wave;
         update.accept(f -> ((TextKeyframe)f).wave = v);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Letters bob in a wave"));
      ImGui.sameLine(0.0F, EssentialsUi.px(6.0F));
      ImGui.beginDisabled(!k.wave);
      ImGui.setNextItemWidth(WIDTH - EssentialsUi.px(30.0F));
      float[] height = new float[]{k.waveHeight};
      if (ImGui.sliderFloat("##waveHeight", height, 0.2F, 6.0F, "Height %.1f")) {
         float v = height[0];
         update.accept(f -> ((TextKeyframe)f).waveHeight = v);
      }

      ImGui.endDisabled();
      ImGui.spacing();
   }

   private static void counter(TextKeyframe k, Consumer<Consumer<Keyframe>> update, boolean hasCounter) {
      if (hasCounter) {
         label("Number");
         ImGui.setNextItemWidth(WIDTH);
         float[] value = new float[]{(float)k.number};
         if (ImGui.dragFloat("##number", value, Math.max(0.01F, Math.abs(value[0]) / 200.0F), -1.0E12F, 1.0E12F, "%.2f")) {
            double v = value[0];
            update.accept(f -> ((TextKeyframe)f).number = v);
         }

         hint("Counts to the next keyframe's number.");
         label("Style");

         for (int i = 0; i < Counter.STYLES.length; i++) {
            boolean on = k.numberStyle == i;
            if (!on) {
               ImGui.pushStyleColor(21, -12766157);
            }

            if (ImGui.button(Counter.STYLES[i] + "##numstyle" + i, (WIDTH - 3.0F * EssentialsUi.px(2.0F)) / 4.0F, 0.0F)) {
               int v = i;
               update.accept(f -> ((TextKeyframe)f).numberStyle = v);
            }

            if (!on) {
               ImGui.popStyleColor();
            }

            if (i < Counter.STYLES.length - 1) {
               ImGui.sameLine(0.0F, EssentialsUi.px(2.0F));
            }
         }

         if (k.numberStyle == 3) {
            hint("Time style: the number is in seconds.");
         }

         label("Decimals");
         ImGui.setNextItemWidth(EssentialsUi.px(100.0F));
         ImInt decimals = new ImInt(k.decimals);
         if (ImGui.inputInt("##decimals", decimals)) {
            int v = Math.max(0, Math.min(6, decimals.get()));
            update.accept(f -> ((TextKeyframe)f).decimals = v);
         }

         ImGui.sameLine(0.0F, EssentialsUi.px(12.0F));
         ImGui.pushStyleColor(0, -5858406);
         ImGui.text(EssentialsUi.esc("Shows: " + Counter.format(k.number, k.numberStyle, k.decimals)));
         ImGui.popStyleColor();
         ImGui.spacing();
      } else {
         ImGui.setCursorPosX(LABEL);
         if (ImGui.button("Add {n} to the text", WIDTH, 0.0F)) {
            String text = (k.text == null ? "" : k.text) + (k.text != null && !k.text.isEmpty() ? " " : "") + "{n}";
            pendingText = text;
         }

         hint("A number that counts between keyframes");
         ImGui.spacing();
      }
   }

   private static void threeD(TextKeyframe k, Consumer<Consumer<Keyframe>> update) {
      label("Depth");
      ImGui.setNextItemWidth(WIDTH);
      float[] depth = new float[]{k.depth};
      if (ImGui.dragFloat("##depth", depth, 0.005F, 0.0F, 8.0F, depth[0] <= 1.0E-4F ? "Flat" : "%.2f blocks")) {
         float v = Math.max(0.0F, depth[0]);
         update.accept(f -> ((TextKeyframe)f).depth = v);
      }

      label("Sides");
      ImGui.beginDisabled(k.sideAuto);
      float[] side = (float[])k.sideColor.clone();
      if (ImGui.colorEdit3("##sidecolour", side, 160)) {
         update.accept(f -> ((TextKeyframe)f).sideColor = (float[])side.clone());
      }

      ImGui.endDisabled();
      ImGui.sameLine(0.0F, EssentialsUi.px(8.0F));
      if (ImGui.checkbox("Darker than the front", k.sideAuto)) {
         boolean v = !k.sideAuto;
         update.accept(f -> ((TextKeyframe)f).sideAuto = v);
      }

      ImGui.spacing();
   }

   private static String hex(float[] c) {
      return String.format(Locale.ROOT, "#%02X%02X%02X", Math.round(c[0] * 255.0F), Math.round(c[1] * 255.0F), Math.round(c[2] * 255.0F));
   }

   private static float[] parseHex(String s) {
      s = s.trim().replace("#", "");
      if (s.length() != 6) {
         return null;
      } else {
         try {
            int v = Integer.parseInt(s, 16);
            return new float[]{(v >> 16 & 0xFF) / 255.0F, (v >> 8 & 0xFF) / 255.0F, (v & 0xFF) / 255.0F};
         } catch (NumberFormatException var2) {
            return null;
         }
      }
   }
}
