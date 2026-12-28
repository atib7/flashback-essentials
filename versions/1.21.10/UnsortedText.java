package com.flashbackessentials;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;

public final class UnsortedText implements VertexConsumerProvider {
   private static final Map<RenderLayer, RenderLayer> COPIES = new IdentityHashMap<>();
   private static boolean failed;
   private final VertexConsumerProvider base;

   public UnsortedText(VertexConsumerProvider base) {
      this.base = base;
   }

   @Override
   public VertexConsumer getBuffer(RenderLayer layer) {
      return this.base.getBuffer(unsorted(layer));
   }

   private static RenderLayer unsorted(RenderLayer layer) {
      return !failed && layer.isTranslucent()
         ? COPIES.computeIfAbsent(
            layer,
            l -> {
               try {
                  RenderLayer.MultiPhase source = (RenderLayer.MultiPhase)l;
                  // Same layer with translucency sorting switched off.
                  return RenderLayer.of(source.name, source.expectedBufferSize, source.hasCrumbling, false,
                     source.pipeline, source.phases);
               } catch (Throwable var2) {
                  failed = true;
                  FlashbackEssentials.LOGGER.warn("Flashback Essentials couldn't make an unsorted text layer; 3D text may look solid while fading", var2);
                  return (RenderLayer)l;
               }
            }
         )
         : layer;
   }
}
