package com.flashbackessentials.ui;

import com.flashbackessentials.EssentialsSettings;
import com.flashbackessentials.Features;
import com.flashbackessentials.FlashbackEssentials;
import com.flashbackessentials.camera.CameraMenu;
import com.flashbackessentials.camera.ShotsBar;
import com.flashbackessentials.markers.MarkersUi;
import com.flashbackessentials.pov.PovPanel;
import com.moulberry.flashback.Flashback;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImGui;
import java.util.ArrayList;
import java.util.List;

public final class EssentialsPanel {
   private static final String WINDOW = "Essentials###flashbackessentialsPanel";
   private static int visualsDock;
   private static int framesWaited;
   private static boolean focusNext;
   private static boolean warned;

   private EssentialsPanel() {
   }

   public static void rememberVisualsDock() {
      int id = ImGui.getWindowDockID();
      if (id != 0) {
         visualsDock = id;
      }
   }

   public static void show(EssentialsPanel.Tab tab) {
      EssentialsSettings.get().panelTab = tab.name();
      EssentialsSettings.changed();
      focusNext = true;
   }

   static List<EssentialsPanel.Tab> tabs() {
      List<EssentialsPanel.Tab> tabs = new ArrayList<>();
      if (Features.POV.on()) {
         tabs.add(EssentialsPanel.Tab.POV);
      }

      if (Features.MARKERS.on()) {
         tabs.add(EssentialsPanel.Tab.MARKERS);
      }

      if (Features.SHOTS.on()) {
         tabs.add(EssentialsPanel.Tab.SHOTS);
      }

      if (Features.PATH_PREVIEW.on() || Features.GUIDES.on()) {
         tabs.add(EssentialsPanel.Tab.CAMERA);
      }

      return tabs;
   }

   private static EssentialsPanel.Tab current(List<EssentialsPanel.Tab> tabs) {
      String saved = EssentialsSettings.get().panelTab;

      for (EssentialsPanel.Tab t : tabs) {
         if (t.name().equals(saved)) {
            return t;
         }
      }

      return tabs.get(0);
   }

   public static void draw() {
      if (Flashback.isInReplay() && !Flashback.isExporting()) {
         List<EssentialsPanel.Tab> tabs = tabs();
         if (!tabs.isEmpty()) {
            if (visualsDock != 0 || framesWaited++ >= 30) {
               if (visualsDock != 0) {
                  ImGui.setNextWindowDockID(visualsDock, 4);
               }

               ImGui.setNextWindowSize(EssentialsUi.px(330.0F), EssentialsUi.px(560.0F), 4);
               if (focusNext) {
                  focusNext = false;
                  ImGui.setNextWindowFocus();
               }

               if (ImGui.begin("Essentials###flashbackessentialsPanel")) {
                  try {
                     EssentialsPanel.Tab tab = current(tabs);
                     tabBar(tabs, tab);
                     ImGui.separator();
                     ImGui.beginChild("##fbePanelBody", 0.0F, 0.0F, 0, 0);

                     try {
                        ImGui.spacing();
                        switch (tab) {
                           case POV:
                              PovPanel.drawEmbedded();
                              break;
                           case MARKERS:
                              MarkersUi.panel();
                              break;
                           case SHOTS:
                              ShotsBar.panel();
                              break;
                           case CAMERA:
                              CameraMenu.panel();
                        }
                     } finally {
                        ImGui.endChild();
                     }
                  } catch (Throwable var6) {
                     if (!warned) {
                        warned = true;
                        FlashbackEssentials.LOGGER.error("Essentials panel failed", var6);
                     }
                  }
               }

               ImGui.end();
            }
         }
      }
   }

   private static void tabBar(List<EssentialsPanel.Tab> tabs, EssentialsPanel.Tab currentTab) {
      float gap = EssentialsUi.px(4.0F);
      float width = (ImGui.getContentRegionAvailX() - gap * (tabs.size() - 1)) / tabs.size();
      float height = ImGui.getTextLineHeight() * 2.0F + EssentialsUi.px(14.0F);

      for (int i = 0; i < tabs.size(); i++) {
         EssentialsPanel.Tab t = tabs.get(i);
         if (i > 0) {
            ImGui.sameLine(0.0F, gap);
         }

         boolean on = t == currentTab;
         float x = ImGui.getCursorScreenPosX();
         float y = ImGui.getCursorScreenPosY();
         if (!on) {
            ImGui.pushStyleColor(21, -13753308);
         }

         if (ImGui.button("##fbeTab" + t.name(), width, height)) {
            EssentialsSettings.get().panelTab = t.name();
            EssentialsSettings.changed();
         }

         if (!on) {
            ImGui.popStyleColor();
         }

         ImDrawList list = ImGui.getWindowDrawList();
         int colour = on ? -1 : -2831671;
         String icon = String.valueOf(t.icon);
         float lineH = ImGui.getTextLineHeight();
         float top = y + (height - lineH * 2.0F - EssentialsUi.px(2.0F)) / 2.0F;
         list.addText(x + (width - ImGui.calcTextSizeX(icon)) / 2.0F, top, colour, icon);
         list.addText(x + (width - ImGui.calcTextSizeX(t.label)) / 2.0F, top + lineH + EssentialsUi.px(2.0F), colour, t.label);
      }
   }

   public static enum Tab {
      POV("POV", '\uf19c'),
      MARKERS("Markers", '\ue153'),
      SHOTS("Shots", '\ue3af'),
      CAMERA("Camera", '\ue55b');

      final String label;
      final char icon;

      private Tab(String label, char icon) {
         this.label = label;
         this.icon = icon;
      }
   }
}
