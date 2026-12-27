package com.flashbackessentials;

import java.util.function.Consumer;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.font.TextRenderer.TextLayerType;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.text.Text;
import org.joml.Matrix4f;

final class TextOut {
   private final VertexConsumerProvider base;
   private final UnsortedText unsortedBase;
   private boolean unsorted;

   TextOut(VertexConsumerProvider base) {
      this.base = base;
      this.unsortedBase = new UnsortedText(base);
   }

   void unsorted(boolean on) {
      this.unsorted = on;
   }

   private VertexConsumerProvider consumers() {
      return (VertexConsumerProvider)(this.unsorted ? this.unsortedBase : this.base);
   }

   void add(RenderLayer type, Consumer<VertexConsumer> draw) {
      draw.accept(this.consumers().getBuffer(type));
   }

   void text(TextRenderer font, String text, float x, float y, int color, boolean shadow, Matrix4f matrix, TextLayerType mode, int light) {
      font.draw(text, x, y, color, shadow, matrix, this.consumers(), mode, 0, light);
   }

   void text(TextRenderer font, Text text, float x, float y, int color, boolean shadow, Matrix4f matrix, TextLayerType mode, int light) {
      font.draw(text, x, y, color, shadow, matrix, this.consumers(), mode, 0, light);
   }
}
