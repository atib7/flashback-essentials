package com.flashbackessentials.mixin;

import com.flashbackessentials.mount.MountCamera;
import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.ext.ItemInHandRendererExt;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({HeldItemRenderer.class})
public class SpectateHandsMixin {
   @Inject(
      method = {"renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/network/ClientPlayerEntity;I)V"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flashbackessentials$spectatedHands(
      float tickDelta, MatrixStack matrices, OrderedRenderCommandQueue consumers, ClientPlayerEntity player, int light, CallbackInfo ci
   ) {
      if (Flashback.isInReplay()) {
         AbstractClientPlayerEntity spectated = Flashback.getSpectatingPlayer();
         if (spectated != null && spectated != player) {
            ci.cancel();
            if (MountCamera.activeEntity() == null) {
               MinecraftClient client = MinecraftClient.getInstance();
               float delta = client.world != null && client.world.getTickManager().shouldSkipTick(spectated) ? 1.0F : tickDelta;
               ((ItemInHandRendererExt)(Object)this).flashback$renderHandsWithItems(delta, matrices, consumers, spectated, light, null);
            }
         }
      }
   }
}
