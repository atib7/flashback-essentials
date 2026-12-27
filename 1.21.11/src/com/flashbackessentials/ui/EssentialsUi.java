package com.flashbackessentials.ui;

import com.flashbackessentials.EssentialsSettings;
import com.flashbackessentials.mixin.TimelineWindowAccessor;
import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.interpolation.InterpolationType;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.type.ImInt;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

public final class EssentialsUi {
   public static final int MUTED = -5858406;
   public static final int FAINT = -8753298;
   public static final int OFF = -12766157;
   public static final int NEW_PURPLE = -560733;
   public static final int DANGER = -11578407;
   public static int headerFrame = -1;
   public static boolean removeRequested;
   private static final Map<String, Long> SHOWN_OPEN = new HashMap<>();

   private EssentialsUi() {
   }

   public static boolean advanced(String editor) {
      Boolean on = EssentialsSettings.get().advancedEditors.get(editor);
      return on != null && on;
   }

   public static boolean keyframeHeader(String editor, String title, Keyframe k, Consumer<Consumer<Keyframe>> update, float endX) {
      headerFrame = ImGui.getFrameCount();
      int tick = TimelineWindowAccessor.flashbacktext$editingTick();
      boolean adv = advanced(editor);
      float simpleW = ImGui.calcTextSizeX("Simple") + px(12.0F);
      float advW = ImGui.calcTextSizeX("Advanced") + px(12.0F);
      float typeW = px(92.0F);
      float delW = px(26.0F);
      float gap = px(4.0F);
      float rightX = endX - (simpleW + advW + typeW + delW + gap * 2.0F);
      String time = "";
      if (tick >= 0) {
         int seconds = tick / 20;
         time = String.format(Locale.ROOT, "%02d:%02d.%02d", seconds / 60, seconds % 60, tick % 20 * 5);
      }

      float spacing = ImGui.getStyle().getItemSpacingX();
      boolean timeFits = !time.isEmpty() && ImGui.getCursorPosX() + ImGui.calcTextSizeX(title) + spacing + ImGui.calcTextSizeX(time) + px(8.0F) <= rightX;
      ImGui.alignTextToFramePadding();
      ImGui.textUnformatted(title);
      if (!time.isEmpty() && !timeFits) {
         ImGui.setItemTooltip(time + "  ·  tick " + tick);
      }

      if (timeFits) {
         ImGui.sameLine();
         ImGui.pushStyleColor(0, -5858406);
         ImGui.textUnformatted(time);
         ImGui.popStyleColor();
         ImGui.setItemTooltip("Tick " + tick);
      }

      ImGui.sameLine(Math.max(rightX, ImGui.getItemRectMaxX() - ImGui.getWindowPosX() + px(8.0F)));
      ImGui.pushStyleVar(14, 0.0F, ImGui.getStyle().getItemSpacingY());

      for (int i = 0; i < 2; i++) {
         boolean on = i == 1 == adv;
         if (!on) {
            ImGui.pushStyleColor(21, -12766157);
         }

         if (ImGui.button((i == 0 ? "Simple" : "Advanced") + "##fbeMode" + editor, i == 0 ? simpleW : advW, 0.0F) && !on) {
            EssentialsSettings.get().advancedEditors.put(editor, i == 1);
            EssentialsSettings.changed();
         }

         if (!on) {
            ImGui.popStyleColor();
         }

         ImGui.sameLine();
      }

      ImGui.popStyleVar();
      ImGui.sameLine(0.0F, gap);
      InterpolationType[] types = InterpolationType.INTERPOLATION_TYPES;
      ImInt type = new ImInt(k.interpolationType().ordinal());
      ImGui.setNextItemWidth(typeW);
      if (ImGui.combo("##fbeType" + editor, type, InterpolationType.getNames())) {
         InterpolationType chosen = types[type.get()];
         update.accept(f -> f.interpolationType(chosen));
      }

      ImGui.setItemTooltip("How it moves to the next keyframe");
      ImGui.sameLine(0.0F, gap);
      ImGui.pushStyleColor(21, 1431262169);
      ImGui.pushStyleColor(22, -11578407);
      if (ImGui.button("\ue872##fbeDelete" + editor, delW, 0.0F)) {
         removeRequested = true;
      }

      ImGui.popStyleColor(2);
      ImGui.setItemTooltip("Delete keyframe");
      ImGui.separator();
      return adv;
   }

   public static float px(float size) {
      float scale = ReplayUI.getUiScale();
      return size * (scale > 0.1F && scale < 10.0F ? scale : 1.0F);
   }

   public static String esc(String text) {
      return text == null ? "" : text.replace("%", "%%");
   }

   public static float iconSize() {
      return px(26.0F);
   }

   public static boolean showNew(String id) {
      return !EssentialsSettings.get().seenSections.contains(id);
   }

   private static void seen(String id) {
      EssentialsSettings s = EssentialsSettings.get();
      if (!s.seenSections.contains(id)) {
         s.seenSections.add(id);
         EssentialsSettings.changed();
      }

      SHOWN_OPEN.remove(id);
   }

   public static boolean section(String id, String title, boolean openByDefault, boolean isNew, String summary) {
      boolean open = ImGui.collapsingHeader(title + "##fbe" + id, openByDefault ? 32 : 0);
      if (!isNew || !showNew(id)) {
         isNew = false;
      } else if (open && ImGui.isItemClicked()) {
         seen(id);
      } else if (open) {
         long now = System.currentTimeMillis();
         if (now - SHOWN_OPEN.computeIfAbsent(id, x -> now) > 4000L) {
            seen(id);
         }
      }

      ImDrawList list = ImGui.getWindowDrawList();
      float minX = ImGui.getItemRectMinX();
      float minY = ImGui.getItemRectMinY();
      float maxX = ImGui.getItemRectMaxX();
      float maxY = ImGui.getItemRectMaxY();
      float textY = minY + (maxY - minY - ImGui.getTextLineHeight()) / 2.0F;
      float after = minX + ImGui.getFontSize() + ImGui.getStyle().getFramePaddingX() * 3.0F + ImGui.calcTextSizeX(title) + px(6.0F);
      if (isNew) {
         float w = ImGui.calcTextSizeX("NEW") + px(8.0F);
         list.addRectFilled(after, textY, after + w, textY + ImGui.getTextLineHeight(), -560733, px(3.0F));
         list.addText(after + px(4.0F), textY, -1, "NEW");
         after += w + px(6.0F);
      }

      if (summary != null && !summary.isEmpty() && !open) {
         String shown = summary;
         float room = maxX - px(8.0F) - after;

         while (shown.length() > 4 && ImGui.calcTextSizeX(shown) > room) {
            shown = shown.substring(0, shown.length() - 4) + "...";
         }

         if (ImGui.calcTextSizeX(shown) <= room) {
            list.addText(maxX - ImGui.calcTextSizeX(shown) - px(8.0F), textY, -5858406, shown);
         }
      }

      return open;
   }

   public static void label(String text, float labelWidth) {
      ImGui.alignTextToFramePadding();
      ImGui.pushStyleColor(0, -5858406);
      ImGui.textUnformatted(text);
      ImGui.popStyleColor();
      ImGui.sameLine(labelWidth);
   }

   public static void hint(String text, float labelWidth) {
      ImGui.setCursorPosX(labelWidth);
      ImGui.pushStyleColor(0, -8753298);
      ImGui.pushTextWrapPos(0.0F);
      ImGui.textWrapped(esc(text));
      ImGui.popTextWrapPos();
      ImGui.popStyleColor();
   }

   public static int choice(String id, String[] options, String[] tooltips, int selected, float width) {
      int clicked = -1;
      float spacing = px(2.0F);
      float each = (width - spacing * (options.length - 1)) / options.length;

      for (int i = 0; i < options.length; i++) {
         boolean on = i == selected;
         if (!on) {
            ImGui.pushStyleColor(21, -12766157);
         }

         ImGui.pushID(id + i);
         if (ImGui.button(options[i], each, 0.0F)) {
            clicked = i;
         }

         ImGui.popID();
         if (!on) {
            ImGui.popStyleColor();
         }

         if (tooltips != null && i < tooltips.length && tooltips[i] != null) {
            ImGui.setItemTooltip(esc(tooltips[i]));
         }

         if (i < options.length - 1) {
            ImGui.sameLine(0.0F, spacing);
         }
      }

      return clicked;
   }

   public static boolean iconButton(char icon, String id, String tooltip) {
      ImGui.pushStyleColor(21, -12766157);
      boolean clicked = ImGui.button(icon + "##" + id, iconSize(), 0.0F);
      ImGui.popStyleColor();
      if (tooltip != null) {
         ImGui.setItemTooltip(esc(tooltip));
      }

      return clicked;
   }

   public static boolean removeButton(char icon, String id, String tooltip) {
      ImGui.pushStyleColor(21, -12766157);
      ImGui.pushStyleColor(22, -11578407);
      boolean clicked = ImGui.button(icon + "##" + id, iconSize(), 0.0F);
      ImGui.popStyleColor(2);
      if (tooltip != null) {
         ImGui.setItemTooltip(esc(tooltip));
      }

      return clicked;
   }

   public static String fitStart(String text, float width) {
      if (ImGui.calcTextSizeX(text) <= width) {
         return text;
      } else {
         String tail = text;

         while (tail.length() > 4 && ImGui.calcTextSizeX("..." + tail) > width) {
            tail = tail.substring(1);
         }

         return "..." + tail;
      }
   }

   public static String fitEnd(String text, float width) {
      String shown = text;

      while (shown.length() > 4 && ImGui.calcTextSizeX(shown) > width) {
         shown = shown.substring(0, shown.length() - 4) + "...";
      }

      return shown;
   }
}
