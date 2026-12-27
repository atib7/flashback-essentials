package com.flashbackessentials.mixin;

import com.flashbackessentials.GuideSettings;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.font.TextRenderer.TextLayerType;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.command.LabelCommandRenderer;
import net.minecraft.text.Text;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({LabelCommandRenderer.class})
public class NametagBehindBlocksMixin {
   @WrapOperation(
      method = {"render"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/font/TextRenderer;draw(Lnet/minecraft/text/Text;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/client/font/TextRenderer$TextLayerType;II)V"
      )}
   )
   private void flashbackessentials$depthTested(
      TextRenderer renderer,
      Text text,
      float x,
      float y,
      int colour,
      boolean shadow,
      Matrix4f matrix,
      VertexConsumerProvider consumers,
      TextLayerType layer,
      int background,
      int light,
      Operation<Void> original
   ) {
      if (layer == TextLayerType.SEE_THROUGH && Flashback.isInReplay()) {
         EditorState state = EditorStateManager.getCurrent();
         if (state != null && ((GuideSettings)state.replayVisuals).flashbackessentials$nametagsBehindBlocks()) {
            layer = TextLayerType.NORMAL;
         }
      }

      original.call(renderer, text, x, y, colour, shadow, matrix, consumers, layer, background, light);
   }
}
