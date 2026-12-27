package com.flashbackessentials.presets;

import com.flashbackessentials.ui.EssentialsUi;
import com.google.gson.JsonObject;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import imgui.moulberry90.ImGui;

public final class VisualsPresetsUi {
   public static final PresetDropdown DROPDOWN = new PresetDropdown(
      "flashbackessentialsVisualPresets", "Visuals presets", '\ue429', VisualPresets.STORE, null, new PresetDropdown.Handler() {
         @Override
         public JsonObject capture() {
            EditorState state = EditorStateManager.getCurrent();
            return state == null ? new JsonObject() : VisualPresets.capture(state.replayVisuals);
         }

         @Override
         public void apply(JsonObject data) {
            EditorState state = EditorStateManager.getCurrent();
            if (state != null) {
               VisualPresets.apply(data, state);
            }
         }
      }, false, "applied to every replay you open for the first time", "FOV, shake, roll, fog, time, GUI and world", 320.0F
   );

   private VisualsPresetsUi() {
   }

   public static void draw() {
      DROPDOWN.row(EssentialsUi.px(56.0F), "Save or load all Visuals settings");
      ImGui.spacing();
   }
}
