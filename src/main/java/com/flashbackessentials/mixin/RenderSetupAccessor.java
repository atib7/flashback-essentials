package com.flashbackessentials.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import java.util.Map;
import net.minecraft.client.render.LayeringTransform;
import net.minecraft.client.render.OutputTarget;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.TextureTransform;
import net.minecraft.client.render.RenderSetup.OutlineMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({RenderSetup.class})
public interface RenderSetupAccessor {
   @Accessor("pipeline")
   RenderPipeline flashbacktext$pipeline();

   @Accessor("textures")
   Map<String, ?> flashbacktext$textures();

   @Accessor("useLightmap")
   boolean flashbacktext$useLightmap();

   @Accessor("useOverlay")
   boolean flashbacktext$useOverlay();

   @Accessor("layeringTransform")
   LayeringTransform flashbacktext$layeringTransform();

   @Accessor("outputTarget")
   OutputTarget flashbacktext$outputTarget();

   @Accessor("textureTransform")
   TextureTransform flashbacktext$textureTransform();

   @Accessor("outlineMode")
   OutlineMode flashbacktext$outlineMode();

   @Accessor("hasCrumbling")
   boolean flashbacktext$hasCrumbling();

   @Accessor("expectedBufferSize")
   int flashbacktext$expectedBufferSize();

   @Invoker("<init>")
   static RenderSetup flashbacktext$create(
      RenderPipeline pipeline,
      Map<String, ?> textures,
      boolean useLightmap,
      boolean useOverlay,
      LayeringTransform layeringTransform,
      OutputTarget outputTarget,
      TextureTransform textureTransform,
      OutlineMode outlineMode,
      boolean hasCrumbling,
      boolean translucent,
      int expectedBufferSize
   ) {
      throw new AssertionError();
   }
}
