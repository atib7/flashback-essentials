package com.flashbackessentials.markers;

import com.flashbackessentials.EssentialsSettings;
import com.flashbackessentials.Features;
import com.flashbackessentials.ui.EssentialsUi;
import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.editor.ui.ImGuiHelper;
import com.moulberry.flashback.playback.ReplayServer;
import com.moulberry.flashback.record.FlashbackMeta;
import com.moulberry.flashback.record.ReplayMarker;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.type.ImInt;
import imgui.moulberry90.type.ImString;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import java.util.Map.Entry;

public final class MarkersUi {
   private static final ImString search = ImGuiHelper.createResizableImString("");
   private static final ImString milestones = ImGuiHelper.createResizableImString("");
   private static boolean milestonesLoaded;
   private static final int[] QUICK_EVERY = new int[]{1, 2, 5, 10, 50, 100};

   private MarkersUi() {
   }

   public static MarkerType[] types(ReplayMarker marker) {
      String[] parts = MarkerType.parts(marker.description());
      MarkerType[] types = new MarkerType[parts.length];

      for (int i = 0; i < parts.length; i++) {
         types[i] = MarkerType.of(parts[i]);
      }

      return types;
   }

   public static boolean hidden(ReplayMarker marker) {
      if (marker != null && Features.MARKERS.on()) {
         for (MarkerType t : types(marker)) {
            if (t.enabled()) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public static boolean shownInWorld(ReplayMarker marker) {
      if (marker != null && !hidden(marker)) {
         for (MarkerType t : types(marker)) {
            if (t == MarkerType.OTHER) {
               return true;
            }
         }

         return EssentialsSettings.get().markersInWorld;
      } else {
         return false;
      }
   }

   private static int colourOf(MarkerType t) {
      return t.colour();
   }

   public static int colour(ReplayMarker marker, int original) {
      if (marker != null && Features.MARKERS.on()) {
         for (MarkerType t : types(marker)) {
            if (t.enabled()) {
               int c = colourOf(t);
               return t == MarkerType.OTHER && c == -1 ? original : c;
            }
         }

         return original;
      } else {
         return original;
      }
   }

   public static void goTo(int tick, boolean play) {
      ReplayServer server = Flashback.getReplayServer();
      if (server != null) {
         int total = Math.max(1, server.getTotalReplayTicks());
         tick = Math.max(0, Math.min(total, tick));
         server.goToReplayTick(tick);
         EditorState state = EditorStateManager.getCurrent();
         if (state != null) {
            double f = (double)tick / total;
            double width = Math.max(1.0E-4, Math.min(1.0, state.zoomMax - state.zoomMin));
            double margin = width * 0.05;
            if (f < state.zoomMin + margin || f > state.zoomMax - margin) {
               double min = Math.max(0.0, Math.min(1.0 - width, f - width / 2.0));
               state.zoomMin = min;
               state.zoomMax = min + width;
            }
         }

         if (play) {
            server.replayPaused = false;
         }
      }
   }

   public static String time(int tick) {
      int seconds = tick / 20;
      int h = seconds / 3600;
      int m = seconds / 60 % 60;
      int s = seconds % 60;
      return h > 0 ? String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s) : String.format(Locale.ROOT, "%d:%02d", m, s);
   }

   private static void dot(int rgb) {
      float h = ImGui.getTextLineHeight();
      float x = ImGui.getCursorScreenPosX();
      float y = ImGui.getCursorScreenPosY();
      ImDrawList list = ImGui.getWindowDrawList();
      int abgr = rgb < 0 ? -5592406 : 0xFF000000 | (rgb & 0xFF) << 16 | rgb & 0xFF00 | rgb >> 16 & 0xFF;
      list.addCircleFilled(x + h / 2.0F, y + h / 2.0F, h * 0.3F, abgr);
      ImGui.dummy(h, h);
      ImGui.sameLine();
   }

   public static void panel() {
      ReplayServer server = Flashback.getReplayServer();
      FlashbackMeta meta = server == null ? null : server.getMetadata();
      TreeMap<Integer, ReplayMarker> markers = meta != null && meta.replayMarkers != null ? meta.replayMarkers : new TreeMap<>();
      types(markers);
      ImGui.spacing();
      events(markers);
   }

   private static void types(TreeMap<Integer, ReplayMarker> markers) {
      EnumMap<MarkerType, Integer> counts = new EnumMap<>(MarkerType.class);

      for (ReplayMarker m : markers.values()) {
         for (MarkerType t : types(m)) {
            counts.merge(t, 1, Integer::sum);
         }
      }

      int on = 0;

      for (MarkerType t : MarkerType.values()) {
         if (t.enabled()) {
            on++;
         }
      }

      if (EssentialsUi.section("markerTypes", "Types", false, false, on + " of " + MarkerType.values().length + " shown")) {
         for (MarkerType tx : MarkerType.values()) {
            ImGui.pushID(tx.id);
            if (tx == MarkerType.OTHER) {
               ImGui.dummy(ImGui.getFrameHeight(), ImGui.getFrameHeight());
            } else {
               int c = tx.colour();
               float[] rgb = new float[]{(c >> 16 & 0xFF) / 255.0F, (c >> 8 & 0xFF) / 255.0F, (c & 0xFF) / 255.0F};
               if (ImGui.colorEdit3("##colour", rgb, 67109024)) {
                  setColour(tx, Math.round(rgb[0] * 255.0F) << 16 | Math.round(rgb[1] * 255.0F) << 8 | Math.round(rgb[2] * 255.0F));
               }

               if (ImGui.beginPopupContextItem("##colourMenu")) {
                  if (ImGui.menuItem("Default colour", "", false, tx.colour() != tx.defaultColour)) {
                     setColour(tx, tx.defaultColour);
                  }

                  ImGui.endPopup();
               }
            }

            ImGui.sameLine();
            if (ImGui.checkbox(tx.title + "##on", tx.enabled())) {
               tx.setEnabled(!tx.enabled());
            }

            if (tx == MarkerType.OTHER) {
               ImGuiHelper.tooltip(EssentialsUi.esc("Dimension changes and your own markers"));
            } else if (tx == MarkerType.DAY) {
               ImGuiHelper.tooltip(EssentialsUi.esc("Which days: Preferences"));
            }

            ImGui.sameLine();
            ImGui.textDisabled("(" + counts.getOrDefault(tx, 0) + ")");
            ImGui.popID();
         }

         EssentialsSettings settings = EssentialsSettings.get();
         if (ImGui.checkbox("Labels in the world##flashbackessentialsInWorld", settings.markersInWorld)) {
            settings.markersInWorld = !settings.markersInWorld;
            EssentialsSettings.changed();
         }

         ImGuiHelper.tooltip(EssentialsUi.esc("Editor only"));
         if (ImGui.smallButton("Show all")) {
            for (MarkerType tx : MarkerType.values()) {
               tx.setEnabled(true);
            }
         }

         ImGui.sameLine();
         if (ImGui.smallButton("Hide all")) {
            for (MarkerType tx : MarkerType.values()) {
               tx.setEnabled(false);
            }
         }

         ImGui.spacing();
      }
   }

   private static void setColour(MarkerType t, int rgb) {
      EssentialsSettings s = EssentialsSettings.get();
      if (rgb == t.defaultColour) {
         s.markerColours.remove(t.id);
      } else {
         s.markerColours.put(t.id, rgb);
      }

      EssentialsSettings.changed();
   }

   private static void events(TreeMap<Integer, ReplayMarker> markers) {
      ImGui.setNextItemWidth(-1.0F);
      ImGui.inputTextWithHint("##flashbackessentialsMarkerSearch", "\ue8b6  Search events", search);
      String query = ImGuiHelper.getString(search).trim().toLowerCase(Locale.ROOT);
      float footer = ImGui.getTextLineHeightWithSpacing() + EssentialsUi.px(4.0F);
      ImGui.beginChild("##flashbackessentialsMarkerList", 0.0F, Math.max(EssentialsUi.px(80.0F), ImGui.getContentRegionAvailY() - footer), true);
      int shown = 0;
      int current = Flashback.getReplayServer() == null ? 0 : Flashback.getReplayServer().getReplayTick();
      float playW = ImGui.calcTextSizeX(String.valueOf('\ue037')) + ImGui.getStyle().getFramePaddingX() * 2.0F;
      Iterator var6 = markers.entrySet().iterator();

      while (true) {
         Entry<Integer, ReplayMarker> e;
         ReplayMarker m;
         String description;
         while (true) {
            if (!var6.hasNext()) {
               if (shown == 0) {
                  ImGui.textDisabled(EssentialsUi.esc(markers.isEmpty() ? "No markers yet.\nNew recordings get them." : "No events match."));
               }

               ImGui.endChild();
               ImGui.textDisabled(EssentialsUi.esc(shown + " event" + (shown == 1 ? "" : "s")));
               return;
            }

            e = (Entry<Integer, ReplayMarker>)var6.next();
            m = e.getValue();
            if (!hidden(m)) {
               description = m.description() != null && !m.description().isBlank() ? m.description() : "Marker";
               if (query.isEmpty()) {
                  break;
               }

               boolean match = description.toLowerCase(Locale.ROOT).contains(query);

               for (MarkerType t : types(m)) {
                  match |= t.title.toLowerCase(Locale.ROOT).contains(query);
               }

               if (match) {
                  break;
               }
            }
         }

         shown++;
         int tick = e.getKey();
         ImGui.pushID(tick);
         boolean here = Math.abs(current - tick) <= 1;
         float rowX = ImGui.getCursorPosX();
         float rowY = ImGui.getCursorPosY();
         ImGui.setNextItemAllowOverlap();
         if (ImGui.selectable("##row", here, 0, ImGui.getContentRegionAvailX(), ImGui.getFrameHeight())) {
            goTo(tick, false);
         }

         boolean rowHovered = ImGui.isItemHovered();
         ImGui.setCursorPos(rowX + EssentialsUi.px(4.0F), rowY + ImGui.getStyle().getFramePaddingY());
         dot(colour(m, m.colour()));
         ImGui.pushStyleColor(0, here ? -8396545 : -5858406);
         ImGui.textUnformatted(time(tick));
         ImGui.popStyleColor();
         ImGui.sameLine(rowX + EssentialsUi.px(64.0F));
         String shownText = description;
         float room = ImGui.getContentRegionAvailX() - playW - EssentialsUi.px(8.0F);

         while (shownText.length() > 4 && ImGuiHelper.calcTextWidth(shownText) > room) {
            shownText = shownText.substring(0, shownText.length() - 4) + "...";
         }

         ImGui.textUnformatted(shownText);
         if (rowHovered) {
            ImGuiHelper.tooltip(EssentialsUi.esc(description + "\nClick: go to " + time(tick)));
         }

         ImGui.setCursorPos(ImGui.getWindowContentRegionMaxX() - playW, rowY);
         ImGui.pushStyleColor(21, 0);
         ImGui.pushStyleColor(0, rowHovered ? -1 : -8753298);
         if (ImGui.button("\ue037##play", playW, ImGui.getFrameHeight())) {
            goTo(tick, true);
         }

         ImGui.popStyleColor(2);
         ImGuiHelper.tooltip(EssentialsUi.esc("Play from here"));
         ImGui.setCursorPos(rowX, rowY + ImGui.getFrameHeight() + ImGui.getStyle().getItemSpacingY());
         ImGui.popID();
      }
   }

   private static String[] quickLabels() {
      String[] labels = new String[QUICK_EVERY.length];

      for (int i = 0; i < labels.length; i++) {
         labels[i] = String.valueOf(QUICK_EVERY[i]);
      }

      return labels;
   }

   private static int indexOf(int[] values, int v) {
      for (int i = 0; i < values.length; i++) {
         if (values[i] == v) {
            return i;
         }
      }

      return -1;
   }

   public static void preferences(float label, float width) {
      EssentialsSettings s = EssentialsSettings.get();
      if (!milestonesLoaded) {
         milestonesLoaded = true;
         milestones.set(s.dayMilestones);
      }

      boolean every = DayMarks.everyMode(s);
      EssentialsUi.label("Day markers", label);
      int mode = EssentialsUi.choice(
         "fbeDayMode",
         new String[]{"Every few days", "Chosen days"},
         new String[]{"Every few days, ex. every 10", "Your own days, ex. 10, 25, 50-60"},
         every ? 0 : 1,
         width
      );
      if (mode >= 0 && mode == 0 != every) {
         s.dayMarkMode = mode == 0 ? "every" : "list";
         EssentialsSettings.changed();
         every = mode == 0;
      }

      if (every) {
         EssentialsUi.label("Every", label);
         ImInt n = new ImInt(s.dayEvery);
         ImGui.setNextItemWidth(EssentialsUi.px(110.0F));
         if (ImGui.inputInt("##fbeDayEvery", n, 1, 10)) {
            s.dayEvery = Math.max(1, Math.min(1000000, n.get()));
            EssentialsSettings.changed();
         }

         ImGui.sameLine(0.0F, EssentialsUi.px(6.0F));
         ImGui.textUnformatted(s.dayEvery == 1 ? "day" : "days");
         ImGui.setCursorPosX(label);
         int picked = EssentialsUi.choice("fbeDayQuick", quickLabels(), null, indexOf(QUICK_EVERY, s.dayEvery), width);
         if (picked >= 0) {
            s.dayEvery = QUICK_EVERY[picked];
            EssentialsSettings.changed();
         }

         EssentialsUi.label("Between", label);
         float field = (width - ImGui.calcTextSizeX("and") - EssentialsUi.px(16.0F)) / 2.0F;
         ImInt from = new ImInt(s.dayFrom);
         ImGui.setNextItemWidth(field);
         if (ImGui.inputInt("##fbeDayFrom", from, 1, 10)) {
            s.dayFrom = Math.max(0, from.get());
            EssentialsSettings.changed();
         }

         ImGuiHelper.tooltip(EssentialsUi.esc("First day (0 = start)"));
         ImGui.sameLine(0.0F, EssentialsUi.px(8.0F));
         ImGui.textUnformatted("and");
         ImGui.sameLine(0.0F, EssentialsUi.px(8.0F));
         ImInt to = new ImInt(s.dayTo);
         ImGui.setNextItemWidth(field);
         if (ImGui.inputInt("##fbeDayTo", to, 1, 10)) {
            s.dayTo = Math.max(0, to.get());
            EssentialsSettings.changed();
         }

         ImGuiHelper.tooltip(EssentialsUi.esc("Last day (0 = no end)"));
         EssentialsUi.hint("0 = no limit", label);
      } else {
         EssentialsUi.label("Days", label);
         ImGui.setNextItemWidth(width);
         if (ImGui.inputText("##fbeMilestones", milestones)) {
            s.dayMilestones = ImGuiHelper.getString(milestones);
            EssentialsSettings.changed();
         }

         EssentialsUi.hint("Commas between days, ex. 10, 25, 50-60", label);
      }

      List<Long> first = DayMarks.preview(s, 8);
      long count = DayMarks.count(s);
      String preview;
      if (first.isEmpty()) {
         preview = "No days will get a marker.";
      } else {
         StringBuilder sb = new StringBuilder("Marks day");
         sb.append(first.size() == 1 && count == 1L ? " " : "s ");

         for (int i = 0; i < first.size(); i++) {
            sb.append(i == 0 ? "" : ", ").append(first.get(i));
         }

         if (count < 0L || count > first.size()) {
            sb.append(", ...");
         }

         if (count > first.size()) {
            sb.append(" (").append(count).append(" days)");
         }

         preview = sb.toString();
      }

      ImGui.setCursorPosX(label);
      ImGui.pushStyleColor(0, -8396545);
      ImGui.pushTextWrapPos(0.0F);
      ImGui.textWrapped(EssentialsUi.esc(preview));
      ImGui.popTextWrapPos();
      ImGui.popStyleColor();
      ImGui.spacing();
      EssentialsUi.label("In the world", label);
      if (ImGui.checkbox("Show event markers as labels##fbeInWorld", s.markersInWorld)) {
         s.markersInWorld = !s.markersInWorld;
         EssentialsSettings.changed();
      }

      ImGuiHelper.tooltip(EssentialsUi.esc("Labels in the world, editor only"));
      EssentialsUi.hint("Types and colours: Event Markers menu", label);
   }
}
