package com.flashbackessentials.workflow;

import com.flashbackessentials.EssentialsSettings;
import com.flashbackessentials.ui.EssentialsUi;
import com.moulberry.flashback.Flashback;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.ImGuiViewport;
import imgui.moulberry90.type.ImBoolean;

public final class WhatsNew {
   public static final String VERSION = "2.6.0";
   private static final String[][] NEW = new String[][]{
      {"Signs and books in POV", "Spectate yourself: typing plays back with the cursor, page turns and signing"},
      {"Creative menu in POV", "Tabs, search, scrolling, tooltips and the item on your cursor"}
   };
   private static final String[][] OLDER = new String[][]{
      {"Depth of Field", "Add Element -> Depth of Field. Right-click a keyframe for lens looks and focus"},
      {"Shader packs", "Works with Iris packs, and switches off the pack's own depth of field while it's on"},
      {"Match camera", "Track Entity keyframe, under Position Offset. Also Camera Mount -> Fine-tune"},
      {"Letterbox in exports", "Pick a letterbox Frame, then tick Render in export (Essentials -> Camera)"}
   };
   private static boolean open;
   private static final ImBoolean OPEN = new ImBoolean(true);

   private WhatsNew() {
   }

   public static void show() {
      open = true;
   }

   public static void draw() {
      EssentialsSettings s = EssentialsSettings.get();
      if (!"2.6.0".equals(s.whatsNewSeen)) {
         s.whatsNewSeen = "2.6.0";
         EssentialsSettings.changed();
         open = true;
      }

      if (open && !Flashback.isExporting()) {
         ImGuiViewport viewport = ImGui.getMainViewport();
         ImGui.setNextWindowPos(viewport.getCenterX(), viewport.getCenterY(), 8, 0.5F, 0.5F);
         OPEN.set(true);
         if (ImGui.begin("What's new in Flashback Essentials 2.6.0###fbeWhatsNew", OPEN, 352)) {
            list(NEW);
            ImGui.spacing();
            ImGui.textDisabled("From 2.4.0 and 2.5.0");
            list(OLDER);
            ImGui.spacing();
            if (ImGui.button("Got it##fbeWhatsNewOk", EssentialsUi.px(90.0F), 0.0F)) {
               open = false;
            }
         }

         ImGui.end();
         if (!OPEN.get()) {
            open = false;
         }
      }
   }

   private static void list(String[][] rows) {
      float column = 0.0F;

      for (String[][] group : new String[][][]{NEW, OLDER}) {
         for (String[] row : group) {
            column = Math.max(column, ImGui.calcTextSizeX(row[0]));
         }
      }

      column += ImGui.getStyle().getIndentSpacing() + EssentialsUi.px(16.0F);

      for (String[] row : rows) {
         ImGui.pushStyleColor(0, -11553537);
         ImGui.bulletText(EssentialsUi.esc(row[0]));
         ImGui.popStyleColor();
         ImGui.sameLine(column);
         ImGui.textUnformatted(EssentialsUi.esc(row[1]));
      }
   }
}
