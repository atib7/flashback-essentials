package com.flashbackessentials.dof;

import com.flashbackessentials.FlashbackEssentials;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.buffers.GpuBuffer.MappedView;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.OptionalInt;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.GpuSampler;
import net.minecraft.client.gl.MappableRingBuffer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gl.UniformType;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

public final class DofRenderer {
   private static final float[] WORK_MAX = new float[]{12.0F, 16.0F, 22.0F};
   private static final float[] STEP = new float[]{1.0F, 0.75F, 0.5F};
   private static final int CONFIG_SIZE = new Std140SizeCalculator().putMat4f().putVec4().putVec4().putVec4().putVec4().putVec2().putVec2().putVec2().get();
   private static final float DEPTH_SCALE = 2.0F;
   private static final float DEPTH_OFFSET = -1.0F;
   private static final int USAGE_UNIFORM_MAP_WRITE = 130;
   private static final RenderPipeline BLUR = pipeline("dof_blur", false);
   private static final RenderPipeline COMPOSITE = pipeline("dof_composite", true);
   private static SimpleFramebuffer low;
   private static SimpleFramebuffer out;
   private static MappableRingBuffer blurConfig;
   private static MappableRingBuffer compositeConfig;
   private static boolean failed;

   private DofRenderer() {
   }

   private static RenderPipeline pipeline(String name, boolean blurInput) {
      Builder builder = RenderPipeline.builder(RenderPipelines.POST_EFFECT_PROCESSOR_SNIPPET)
         .withLocation(Identifier.of("flashbackessentials", "pipeline/" + name))
         .withVertexShader(Identifier.ofVanilla("core/screenquad"))
         .withFragmentShader(Identifier.of("flashbackessentials", "post/" + name))
         .withSampler("DiffuseSampler")
         .withSampler("DepthSampler");
      if (blurInput) {
         builder.withSampler("BlurSampler");
      }

      return builder.withUniform("DofConfig", UniformType.UNIFORM_BUFFER).build();
   }

   public static void init() {
   }

   public static boolean failed() {
      return failed;
   }

   public static void render(Matrix4f projection, DepthOfField.Params p) {
      if (!failed) {
         Framebuffer main = MinecraftClient.getInstance().getFramebuffer();
         int w = main.textureWidth;
         int h = main.textureHeight;
         float maxPx = p.maxFrac() * h;
         if (w > 0 && h > 0 && !(maxPx < 0.5F) && main.getColorAttachment() != null && main.getDepthAttachment() != null) {
            try {
               int q = p.quality();
               float scale = Math.max(1.0F, maxPx / WORK_MAX[q]);
               int lw = Math.max(1, Math.round(w / scale));
               int lh = Math.max(1, Math.round(h / scale));
               low = sized(low, "Flashback Essentials depth of field blur", lw, lh);
               out = sized(out, "Flashback Essentials depth of field", w, h);
               if (blurConfig == null) {
                  blurConfig = new MappableRingBuffer(() -> "Flashback Essentials depth of field blur", 130, CONFIG_SIZE);
                  compositeConfig = new MappableRingBuffer(() -> "Flashback Essentials depth of field", 130, CONFIG_SIZE);
               }

               Matrix4f inverse = new Matrix4f(projection).invert();
               float kPx = p.kFrac() * h;
               float aspect = (float)w / h;
               CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
               GpuSampler linear = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
               GpuSampler nearest = RenderSystem.getSamplerCache().get(FilterMode.NEAREST);
               write(encoder, blurConfig.getBlocking(), inverse, kPx / scale, p, maxPx / scale, p.blades(), 0.2F, STEP[q], aspect, 0.0F, w, h, lw, lh);
               draw(
                  encoder,
                  BLUR,
                  low.getColorAttachmentView(),
                  blurConfig.getBlocking(),
                  main.getColorAttachmentView(),
                  linear,
                  main.getDepthAttachmentView(),
                  nearest,
                  null,
                  null
               );
               blurConfig.rotate();
               write(encoder, compositeConfig.getBlocking(), inverse, kPx, p, maxPx, p.blades(), 0.2F, scale, aspect, p.showFocus() ? 1.0F : 0.0F, w, h, w, h);
               draw(
                  encoder,
                  COMPOSITE,
                  out.getColorAttachmentView(),
                  compositeConfig.getBlocking(),
                  main.getColorAttachmentView(),
                  nearest,
                  main.getDepthAttachmentView(),
                  nearest,
                  low.getColorAttachmentView(),
                  linear
               );
               compositeConfig.rotate();
               encoder.copyTextureToTexture(out.getColorAttachment(), main.getColorAttachment(), 0, 0, 0, 0, 0, w, h);
            } catch (Throwable var16) {
               failed = true;
               FlashbackEssentials.LOGGER.error("Depth of Field couldn't draw, so it has turned itself off", var16);
            }
         }
      }
   }

   private static void write(
      CommandEncoder encoder,
      GpuBuffer buffer,
      Matrix4f inverse,
      float kPx,
      DepthOfField.Params p,
      float maxPx,
      float blades,
      float tiltFade,
      float miscY,
      float aspect,
      float miscW,
      int inW,
      int inH,
      int outW,
      int outH
   ) {
      try (MappedView view = encoder.mapBuffer(buffer, false, true)) {
         Std140Builder.intoBuffer(view.data())
            .putMat4f(inverse)
            .putVec4(kPx, p.invFocus(), maxPx, p.foreground() ? 1.0F : 0.0F)
            .putVec4(blades, 0.3F, p.squeeze(), p.glow())
            .putVec4(p.tilt(), p.tiltCenter(), p.tiltWidth(), p.tiltAngle())
            .putVec4(tiltFade, miscY, aspect, miscW)
            .putVec2(inW, inH)
            .putVec2(outW, outH)
            .putVec2(2.0F, -1.0F);
      }
   }

   private static void draw(
      CommandEncoder encoder,
      RenderPipeline pipeline,
      GpuTextureView target,
      GpuBuffer config,
      GpuTextureView color,
      GpuSampler colorSampler,
      GpuTextureView depth,
      GpuSampler depthSampler,
      GpuTextureView blur,
      GpuSampler blurSampler
   ) {
      try (RenderPass pass = encoder.createRenderPass(() -> "Flashback Essentials depth of field", target, OptionalInt.empty())) {
         pass.setPipeline(pipeline);
         RenderSystem.bindDefaultUniforms(pass);
         pass.setUniform("DofConfig", config);
         pass.bindTexture("DiffuseSampler", color, colorSampler);
         pass.bindTexture("DepthSampler", depth, depthSampler);
         if (blur != null) {
            pass.bindTexture("BlurSampler", blur, blurSampler);
         }

         pass.draw(0, 3);
      }
   }

   private static SimpleFramebuffer sized(SimpleFramebuffer target, String name, int w, int h) {
      if (target == null) {
         return new SimpleFramebuffer(name, w, h, false);
      } else {
         if (target.textureWidth != w || target.textureHeight != h) {
            target.resize(w, h);
         }

         return target;
      }
   }
}
