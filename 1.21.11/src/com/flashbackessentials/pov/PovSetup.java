package com.flashbackessentials.pov;

import com.moulberry.flashback.action.ActionRegistry;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.gui.screen.ingame.HandledScreen;

public final class PovSetup {
   private PovSetup() {
   }

   public static void init() {
      ActionRegistry.register(PovAction.INSTANCE);
      ActionRegistry.register(PovExtraAction.INSTANCE);
      ActionRegistry.register(PovMoreAction.INSTANCE);
      PayloadTypeRegistry.playS2C().register(PovPayload.ID, PovPayload.CODEC);
      ClientPlayNetworking.registerGlobalReceiver(PovPayload.ID, (payload, context) -> PovClient.accept(payload.state()));
      ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
         if (screen instanceof HandledScreen || PovPages.isPage(screen)) {
            ScreenEvents.afterRender(screen).register((s, context, mouseX, mouseY, delta) -> PovRecorder.onFrame(s));
            ScreenMouseEvents.afterMouseClick(screen).register((s, click, consumed) -> {
               PovRecorder.onClick(s, click.button());
               return consumed;
            });
         }
      });
      ClientTickEvents.END_CLIENT_TICK.register(client -> {
         InventorySync.apply();
         PovOverlay.tick();
         PovSettings.saveIfNeeded();
         Fakes.saveIfNeeded();
      });
   }
}
