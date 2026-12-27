package com.flashbackessentials.mixin;

import com.flashbackessentials.dof.DepthOfField;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.memory.ObjectAllocator;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({GameRenderer.class})
public class DofGameRendererMixin {
   @WrapOperation(
      method = {"renderWorld"},
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/render/WorldRenderer;render(Lnet/minecraft/client/util/memory/ObjectAllocator;Lnet/minecraft/client/render/RenderTickCounter;ZLnet/minecraft/client/render/Camera;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V"
      )}
   )
   private void flashbackessentials$depthOfField(
      WorldRenderer levelRenderer,
      ObjectAllocator allocator,
      RenderTickCounter deltaTracker,
      boolean outline,
      Camera camera,
      Matrix4f view,
      Matrix4f projection,
      Matrix4f culling,
      GpuBufferSlice fog,
      Vector4f fogColor,
      boolean worldFog,
      Operation<Void> original
   ) {
      Matrix4f viewCopy = new Matrix4f(view);
      Matrix4f projectionCopy = new Matrix4f(projection);
      DepthOfField.beforeLevel(camera, projectionCopy);
      original.call(levelRenderer, allocator, deltaTracker, outline, camera, view, projection, culling, fog, fogColor, worldFog);
      DepthOfField.afterLevel(camera, viewCopy, projectionCopy);
   }
}
