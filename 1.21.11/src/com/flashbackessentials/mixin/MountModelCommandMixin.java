package com.flashbackessentials.mixin;

import com.flashbackessentials.mount.MountHeadState;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueueImpl.ModelCommand;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.ModelWithHead;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({ModelCommandRenderer.class})
public class MountModelCommandMixin {
   @WrapOperation(
      method = {"render(Lnet/minecraft/client/render/command/OrderedRenderCommandQueueImpl$ModelCommand;Lnet/minecraft/client/render/RenderLayer;Lnet/minecraft/client/render/VertexConsumer;Lnet/minecraft/client/render/OutlineVertexConsumerProvider;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;)V"},
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/model/Model;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumer;III)V"
      )}
   )
   private void flashbacktext$withoutHead(
      Model<?> model,
      MatrixStack matrices,
      VertexConsumer vertices,
      int light,
      int overlay,
      int color,
      Operation<Void> original,
      @Local(argsOnly = true) ModelCommand<?> command
   ) {
      if (command.state() instanceof MountHeadState state && state.flashbacktext$hideHead()) {
         ModelPart head = model instanceof ModelWithHead withHead ? withHead.getHead() : null;
         ModelPart hat = model instanceof BipedEntityModel<?> biped ? biped.hat : null;
         boolean headWas = head != null && head.visible;
         boolean hatWas = hat != null && hat.visible;
         if (head != null) {
            head.visible = false;
         }

         if (hat != null) {
            hat.visible = false;
         }

         try {
            original.call(model, matrices, vertices, light, overlay, color);
         } finally {
            if (head != null) {
               head.visible = headWas;
            }

            if (hat != null) {
               hat.visible = hatWas;
            }
         }
      } else {
         original.call(model, matrices, vertices, light, overlay, color);
      }
   }
}
