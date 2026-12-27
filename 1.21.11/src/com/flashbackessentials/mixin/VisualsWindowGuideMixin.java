package com.flashbackessentials.mixin;

import com.flashbackessentials.EssentialsSettings;
import com.flashbackessentials.Features;
import com.flashbackessentials.GuideSettings;
import com.flashbackessentials.Guides;
import com.flashbackessentials.camera.CameraMenu;
import com.flashbackessentials.presets.LensPresets;
import com.flashbackessentials.presets.VisualsPresetsUi;
import com.flashbackessentials.ui.EssentialsPanel;
import com.flashbackessentials.ui.EssentialsUi;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.moulberry.flashback.editor.ui.windows.VisualsWindow;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import com.moulberry.flashback.visuals.ReplayVisuals;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.type.ImInt;
import net.minecraft.client.resource.language.I18n;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {VisualsWindow.class},
   remap = false
)
public class VisualsWindowGuideMixin {
   @WrapOperation(
      method = {"render"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lcom/moulberry/flashback/editor/ui/ImGuiHelper;separatorWithText(Ljava/lang/String;)V",
         remap = false
      )}
   )
   private static void flashbackessentials$presetsAtTop(String label, Operation<Void> original) {
      if (label.equals(I18n.translate("flashback.visuals.gui")) && EditorStateManager.getCurrent() != null) {
         EssentialsPanel.rememberVisualsDock();
         VisualsPresetsUi.draw();
      }

      original.call(label);
   }

   @WrapOperation(
      method = {"render"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Limgui/moulberry90/ImGui;sliderFloat(Ljava/lang/String;[FFFLjava/lang/String;)Z",
         remap = false
      )}
   )
   private static boolean flashbackessentials$fovPresets(String label, float[] value, float min, float max, String format, Operation<Boolean> original) {
      if (label.equals(I18n.translate("flashback.fov")) && EditorStateManager.getCurrent() != null) {
         LensPresets.FOV.row(EssentialsUi.px(56.0F), "FOV presets, hover to preview");
      }

      return original.call(label, value, min, max, format);
   }

   @WrapOperation(
      method = {"render"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Limgui/moulberry90/ImGui;checkbox(Ljava/lang/String;Z)Z",
         remap = false
      )}
   )
   private static boolean flashbacktext$guideDropDown(String label, boolean value, Operation<Boolean> original) {
      if (label.equals(I18n.translate("flashback.visuals.world.render_nametags"))) {
         boolean result = original.call(label, value);
         EditorState tagState = EditorStateManager.getCurrent();
         if (tagState != null && tagState.replayVisuals.renderNametags != result) {
            GuideSettings tags = (GuideSettings)tagState.replayVisuals;
            ImGui.indent();
            if (ImGui.checkbox("Hide behind blocks##flashbackessentialsNametags", tags.flashbackessentials$nametagsBehindBlocks())) {
               tags.flashbackessentials$setNametagsBehindBlocks(!tags.flashbackessentials$nametagsBehindBlocks());
               tagState.markDirty();
            }

            if (ImGui.isItemHovered()) {
               ImGui.setTooltip(EssentialsUi.esc("Walls cover name tags"));
            }

            ImGui.unindent();
         }

         return result;
      } else if (label.equals(I18n.translate("flashback.split_yx"))) {
         if (EditorStateManager.getCurrent() != null) {
            LensPresets.SHAKE.row(EssentialsUi.px(56.0F), "Camera shake presets, hover to preview");
         }

         return original.call(label, value);
      } else if (!label.equals(I18n.translate("flashback.rule_of_thirds_guide"))) {
         return original.call(label, value);
      } else {
         EditorState state = EditorStateManager.getCurrent();
         if (state == null) {
            return original.call(label, value);
         } else {
            ReplayVisuals visuals = state.replayVisuals;
            GuideSettings settings = (GuideSettings)visuals;
            if (!Features.GUIDES.on()) {
               boolean result = original.call(label, value);
               flashbackessentials$smoothJoins(state, settings);
               return result;
            } else {
               String current = visuals.ruleOfThirdsGuide ? "rule_of_thirds" : settings.flashbacktext$guide();
               if (current.isEmpty()) {
                  current = "off";
               }

               ImInt choice = new ImInt(Guides.index(current));
               boolean flippable = Guides.flippable(current);
               ImGui.setNextItemWidth(
                  Math.max(EssentialsUi.px(80.0F), ImGui.getContentRegionAvailX() - (flippable ? EssentialsUi.px(95.0F) : EssentialsUi.px(50.0F)))
               );
               if (ImGui.combo("Guide##flashbacktextGuide", choice, Guides.NAMES)) {
                  String id = Guides.IDS[choice.get()];
                  visuals.ruleOfThirdsGuide = id.equals("rule_of_thirds");
                  settings.flashbacktext$setGuide(id);
                  state.markDirty();
               }

               if (flippable) {
                  ImGui.sameLine();
                  if (ImGui.smallButton("Flip##flashbacktextGuideFlip")) {
                     settings.flashbacktext$setGuideFlip(settings.flashbacktext$guideFlip() + 1 & 3);
                     state.markDirty();
                  }
               }

               ImInt frame = new ImInt(EssentialsSettings.get().frameOverlay);
               ImGui.setNextItemWidth(Math.max(EssentialsUi.px(80.0F), ImGui.getContentRegionAvailX() - EssentialsUi.px(50.0F)));
               if (ImGui.combo("Frame##flashbackessentialsFrame", frame, Guides.FRAMES)) {
                  EssentialsSettings.get().frameOverlay = frame.get();
                  EssentialsSettings.changed();
               }

               if (ImGui.isItemHovered()) {
                  ImGui.setTooltip(EssentialsUi.esc(CameraMenu.frameTooltip(frame.get())));
               }

               if (Guides.isLetterbox(EssentialsSettings.get().frameOverlay)) {
                  ImGui.indent();
                  CameraMenu.exportCheckbox("fbeVisualsFrameExport");
                  ImGui.unindent();
               }

               flashbackessentials$smoothJoins(state, settings);
               return false;
            }
         }
      }
   }

   @Unique
   private static void flashbackessentials$smoothJoins(EditorState state, GuideSettings settings) {
      if (ImGui.checkbox("Smooth keyframe joins##flashbacktextSmooth", settings.flashbacktext$smoothJoins())) {
         settings.flashbacktext$setSmoothJoins(!settings.flashbacktext$smoothJoins());
         state.markDirty();
      }

      if (ImGui.isItemHovered()) {
         ImGui.setTooltip(EssentialsUi.esc("No jerk at Smooth keyframes\nOff: Flashback's own curve"));
      }
   }
}
