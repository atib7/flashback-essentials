package com.flashbackessentials.workflow;

import com.flashbackessentials.EssentialsSettings;
import com.flashbackessentials.Features;
import com.flashbackessentials.export.ExportTools;
import com.flashbackessentials.markers.DayMarks;
import com.flashbackessentials.markers.MarkersUi;
import com.flashbackessentials.pov.PovPanel;
import com.flashbackessentials.pov.PovSettings;
import com.flashbackessentials.ui.EssentialsUi;
import com.moulberry.flashback.editor.ui.ImGuiHelper;
import com.moulberry.flashback.keyframe.KeyframeType;
import imgui.moulberry90.ImGui;
import java.util.ArrayList;
import java.util.List;

public final class PreferencesUi {
   private static float LABEL = 104.0F;

   private PreferencesUi() {
   }

   public static void draw() {
      EssentialsSettings s = EssentialsSettings.get();
      LABEL = EssentialsUi.px(104.0F);
      float width = Math.max(EssentialsUi.px(200.0F), ImGui.getContentRegionAvailX() - LABEL);
      ImGuiHelper.separatorWithText("Flashback Essentials");
      if (ImGui.smallButton("What's new##fbeWhatsNew")) {
         WhatsNew.show();
      }

      int off = s.featuresOff.size();
      if (EssentialsUi.section("prefsFeatures", "Features", false, true, off == 0 ? "All on" : off + " turned off")) {
         for (Features f : Features.values()) {
            if (ImGui.checkbox(f.title + "##fbeFeature" + f.id, f.on())) {
               f.set(!f.on());
            }

            ImGui.setItemTooltip(EssentialsUi.esc(f.detail));
         }

         EssentialsUi.hint("Off only hides it. Tracks you made still play.", ImGui.getStyle().getWindowPaddingX());
         ImGui.spacing();
      }

      String exportSummary = (s.autoNameExports ? "Scene - Job #" : "Name template")
         + "  ·  "
         + (!s.useDefaultFolder ? "Ask" : (s.skipSaveDialog ? "Default folder, not asking" : "Default folder"));
      if (EssentialsUi.section("prefsExport", "Export", true, true, exportSummary)) {
         ExportTools.outputRows(s, "prefs", LABEL, width);
         ImGui.spacing();
      }

      if (EssentialsUi.section("prefsHotkeys", "Hotkeys", false, true, Hotkeys.describe(s.exportHotkey) + "  ·  " + Hotkeys.describe(s.queueHotkey))) {
         hotkey("Export window", s.exportHotkey, width);
         hotkey("Add to queue", s.queueHotkey, width);
         EssentialsUi.hint("Click a key, then press the keys you want.", LABEL);
         ImGui.spacing();
      }

      List<String> tracks = s.defaultTracks;
      if (EssentialsUi.section("prefsTracks", "New scenes", false, true, tracks.isEmpty() ? "No extra tracks" : trackSummary(tracks))) {
         tracks(tracks, width);
         ImGui.spacing();
      }

      if (Features.POV.on() && EssentialsUi.section("prefsPovRecording", "POV recording", false, true, PovSettings.get().recordPov ? "Saving" : "Off")) {
         PovPanel.recordingPreferences();
      }

      if (Features.MARKERS.on() && EssentialsUi.section("prefsMarkers", "Event markers", false, true, DayMarks.summary(s))) {
         MarkersUi.preferences(LABEL, width);
         ImGui.spacing();
      }
   }

   private static String trackSummary(List<String> tracks) {
      List<String> names = new ArrayList<>();

      for (String id : tracks) {
         KeyframeType<?> type = DefaultTracks.type(id);
         names.add(type == null ? id : type.name());
      }

      return String.join(", ", names);
   }

   private static String trackName(KeyframeType<?> type) {
      return (type.icon() == null ? "" : type.icon() + "  ") + type.name();
   }

   private static void tracks(List<String> tracks, float width) {
      int remove = -1;
      int up = -1;

      for (int i = 0; i < tracks.size(); i++) {
         ImGui.pushID("track" + i);
         EssentialsUi.label(i == 0 ? "Start with" : "", LABEL);
         KeyframeType<?> type = DefaultTracks.type(tracks.get(i));
         String name = type == null ? tracks.get(i) + " (not installed)" : trackName(type);
         float buttons = EssentialsUi.iconSize() * 2.0F + EssentialsUi.px(4.0F);
         ImGui.pushStyleColor(21, -12766157);
         ImGui.pushStyleColor(22, -12766157);
         ImGui.pushStyleColor(23, -12766157);
         ImGui.pushStyleVar(27, 0.0F, 0.5F);
         ImGui.button(name + "##name", width - buttons - EssentialsUi.px(4.0F), 0.0F);
         ImGui.popStyleVar();
         ImGui.popStyleColor(3);
         ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
         ImGui.beginDisabled(i == 0);
         if (EssentialsUi.iconButton('\ue5d8', "up", "Move up")) {
            up = i;
         }

         ImGui.endDisabled();
         ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
         if (EssentialsUi.removeButton('\ue5cd', "remove", "Remove")) {
            remove = i;
         }

         ImGui.popID();
      }

      if (up > 0) {
         tracks.add(up - 1, tracks.remove(up));
         EssentialsSettings.changed();
      }

      if (remove >= 0) {
         tracks.remove(remove);
         EssentialsSettings.changed();
      }

      EssentialsUi.label(tracks.isEmpty() ? "Start with" : "", LABEL);
      ImGui.setNextItemWidth(width);
      if (ImGui.beginCombo("##fbeAddTrack", "\ue145  Add a track")) {
         for (KeyframeType<?> typex : DefaultTracks.choices()) {
            if (ImGui.selectable(trackName(typex))) {
               tracks.add(typex.id());
               EssentialsSettings.changed();
            }
         }

         ImGui.endCombo();
      }

      EssentialsUi.hint(tracks.isEmpty() ? "New scenes start empty, like in Flashback." : "Also used for new replays.", LABEL);
   }

   private static void hotkey(String label, EssentialsSettings.Hotkey key, float width) {
      Hotkeys.capturingDrawn = System.currentTimeMillis();
      ImGui.pushID(label);
      EssentialsUi.label(label, LABEL);
      boolean capturing = Hotkeys.capturing == key;
      String text = capturing ? "Press keys...  (Esc: cancel)" : "\ue312  " + Hotkeys.describe(key);
      if (!capturing) {
         ImGui.pushStyleColor(21, -12766157);
      }

      if (ImGui.button(text + "##key", width - EssentialsUi.iconSize() - EssentialsUi.px(4.0F), 0.0F)) {
         Hotkeys.capturing = capturing ? null : key;
      }

      if (!capturing) {
         ImGui.popStyleColor();
      }

      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      ImGui.beginDisabled(key.key == 0);
      if (EssentialsUi.removeButton('\ue5cd', "clear", "No hotkey")) {
         key.key = 0;
         if (Hotkeys.capturing == key) {
            Hotkeys.capturing = null;
         }

         EssentialsSettings.changed();
      }

      ImGui.endDisabled();
      ImGui.popID();
   }
}
