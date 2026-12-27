package com.flashbackessentials.camera;

import com.flashbackessentials.EssentialsSettings;
import com.flashbackessentials.Features;
import com.flashbackessentials.GuideSettings;
import com.flashbackessentials.Guides;
import com.flashbackessentials.ui.EssentialsUi;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.type.ImInt;

public final class CameraMenu {
   public static final char ICON_DELETE = '\ue872';
   public static final char ICON_SAVE = '\ue161';
   public static final char ICON_MAP = '\ue55b';
   public static final char ICON_CROP = '\ue3be';
   public static final char ICON_SHOT = '\ue3af';
   public static final char ICON_EDIT = '\ue3c9';
   public static final char[] ICONS = new char[]{'\ue872', '\ue161', '\ue55b', '\ue3be', '\ue3af', '\ue3c9'};

   private CameraMenu() {
   }

   public static String frameTooltip(int frame) {
      return Guides.isLetterbox(frame) ? "Letterbox preview\nTick Render in export to keep the bars" : "Crop preview, editor only";
   }

   public static void exportCheckbox(String id) {
      EssentialsSettings s = EssentialsSettings.get();
      if (ImGui.checkbox("Render in export##" + id, s.letterboxInExport)) {
         s.letterboxInExport = !s.letterboxInExport;
         EssentialsSettings.changed();
      }

      ImGui.setItemTooltip(EssentialsUi.esc("The black bars go into exported videos too"));
   }

   public static void panel() {
      float label = EssentialsUi.px(64.0F);
      if (Features.GUIDES.on()) {
         EssentialsSettings s = EssentialsSettings.get();
         EssentialsUi.label("Frame", label);
         ImGui.setNextItemWidth(-1.0F);
         ImInt frame = new ImInt(s.frameOverlay);
         if (ImGui.combo("##fbeTabFrame", frame, Guides.FRAMES)) {
            s.frameOverlay = frame.get();
            EssentialsSettings.changed();
         }

         ImGui.setItemTooltip(EssentialsUi.esc(frameTooltip(s.frameOverlay)));
         if (Guides.isLetterbox(s.frameOverlay)) {
            ImGui.setCursorPosX(label);
            exportCheckbox("fbeTabFrameExport");
         }

         EditorState state = EditorStateManager.getCurrent();
         if (state != null) {
            GuideSettings settings = (GuideSettings)state.replayVisuals;
            String current = state.replayVisuals.ruleOfThirdsGuide ? "rule_of_thirds" : settings.flashbacktext$guide();
            if (current.isEmpty()) {
               current = "off";
            }

            EssentialsUi.label("Guide", label);
            boolean flippable = Guides.flippable(current);
            ImGui.setNextItemWidth(flippable ? -EssentialsUi.px(50.0F) : -1.0F);
            ImInt choice = new ImInt(Guides.index(current));
            if (ImGui.combo("##fbeTabGuide", choice, Guides.NAMES)) {
               String id = Guides.IDS[choice.get()];
               state.replayVisuals.ruleOfThirdsGuide = id.equals("rule_of_thirds");
               settings.flashbacktext$setGuide(id);
               state.markDirty();
            }

            if (flippable) {
               ImGui.sameLine();
               if (ImGui.button("Flip##fbeTabGuideFlip", -1.0F, 0.0F)) {
                  settings.flashbacktext$setGuideFlip(settings.flashbacktext$guideFlip() + 1 & 3);
                  state.markDirty();
               }
            }
         }

         ImGui.spacing();
      }

      if (Features.PATH_PREVIEW.on()) {
         ImGui.textDisabled(EssentialsUi.esc("Camera path"));
         CameraPathPreview.drawEmbedded();
      }
   }
}
