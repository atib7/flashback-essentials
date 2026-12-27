package com.flashbackessentials.mixin;

import com.flashbackessentials.EssentialsSettings;
import com.flashbackessentials.Features;
import com.flashbackessentials.GuideSettings;
import com.flashbackessentials.Guides;
import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {ReplayUI.class},
   remap = false
)
public class ReplayUIGuideMixin {
   @Inject(
      method = {"drawOverlayInternal"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Limgui/moulberry90/ImGui;render()V",
         remap = false
      )}
   )
   private static void flashbacktext$drawGuide(CallbackInfo ci) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.currentScreen == null && client.getOverlay() == null) {
         EditorState state = EditorStateManager.getCurrent();
         if (state != null && Features.GUIDES.on()) {
            float var10001 = ReplayUI.frameX;
            float var10002 = ReplayUI.frameY;
            float var10003 = ReplayUI.frameWidth;
            Guides.drawFrame(EssentialsSettings.get().frameOverlay, var10001, var10002, var10003, ReplayUI.frameHeight);
            if (!state.replayVisuals.ruleOfThirdsGuide) {
               GuideSettings settings = (GuideSettings)state.replayVisuals;
               Guides.draw(
                  settings.flashbacktext$guide(),
                  settings.flashbacktext$guideFlip(),
                  ReplayUI.frameX,
                  ReplayUI.frameY,
                  ReplayUI.frameWidth,
                  ReplayUI.frameHeight
               );
            }
         }
      }
   }
}
