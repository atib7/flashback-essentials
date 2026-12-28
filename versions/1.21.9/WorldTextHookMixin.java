package com.flashbackessentials.mixin;

import com.flashbackessentials.WorldTextRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.state.WorldRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stands in for Fabric's AFTER_ENTITIES world event, which this release lacks. */
@Mixin(WorldRenderer.class)
public class WorldTextHookMixin {
   @Inject(method = "renderTargetBlockOutline", at = @At("HEAD"))
   private void flashbackessentials$text(VertexConsumerProvider.Immediate consumers, MatrixStack matrices,
                                         boolean translucent, WorldRenderState state, CallbackInfo ci) {
      if (!translucent) {
         WorldTextRenderer.render(consumers);
      }
   }
}
