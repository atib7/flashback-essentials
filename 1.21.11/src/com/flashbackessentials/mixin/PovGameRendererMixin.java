package com.flashbackessentials.mixin;

import com.flashbackessentials.Guides;
import com.flashbackessentials.pov.InventorySync;
import com.flashbackessentials.pov.ItemIcons;
import com.flashbackessentials.pov.PovOverlay;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({GameRenderer.class})
public class PovGameRendererMixin {
   @Inject(
      method = {"render"},
      at = {@At("HEAD")}
   )
   private void flashbacktext$pov_sync(RenderTickCounter counter, boolean tick, CallbackInfo ci) {
      InventorySync.apply();
   }

   @Inject(
      method = {"render"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/MinecraftClient;getOverlay()Lnet/minecraft/client/gui/screen/Overlay;",
         ordinal = 0
      )}
   )
   private void flashbacktext$pov_overlay(RenderTickCounter counter, boolean tick, CallbackInfo ci, @Local DrawContext context) {
      PovOverlay.render(context, counter);
      Guides.drawExportBars(context);
   }

   @Inject(
      method = {"render"},
      at = {@At("TAIL")}
   )
   private void flashbacktext$pov_icons(RenderTickCounter counter, boolean tick, CallbackInfo ci) {
      ItemIcons.renderPending();
   }
}
