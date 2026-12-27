package com.flashbackessentials.pov;

import com.flashbackessentials.FlashbackEssentials;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImFont;
import imgui.moulberry90.ImGui;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.ProjectionMatrix2;
import net.minecraft.client.render.DiffuseLighting.Type;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.render.command.OrderedRenderCommandQueueImpl;
import net.minecraft.client.render.command.RenderDispatcher;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.texture.GlTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

public final class ItemIcons {
   private static final int CELL = 32;
   private static final int COLUMNS = 32;
   private static final int SIZE = 1024;
   private static final int KEEP_FRAMES = 120;
   private static final int FULL_BRIGHT = 15728880;
   private static GpuTexture texture;
   private static GpuTexture depth;
   private static GpuTextureView textureView;
   private static GpuTextureView depthView;
   private static final ProjectionMatrix2 PROJECTION = new ProjectionMatrix2("flashback essentials items", -1000.0F, 1000.0F, true);
   private static final ItemRenderState STATE = new ItemRenderState();
   private static final Map<String, ItemIcons.Cell> CELLS = new HashMap<>();
   private static final List<Integer> FREE = new ArrayList<>();
   private static int nextIndex;
   private static int frame;
   private static boolean anyRequested;
   private static boolean failed;

   private ItemIcons() {
   }

   private static String key(ItemStack stack) {
      return Registries.ITEM.getId(stack.getItem()) + "#" + stack.getCount() + "#" + stack.getComponentChanges();
   }

   public static void draw(ImDrawList list, ItemStack stack, float x, float y, float size) {
      if (stack != null && !stack.isEmpty() && !failed) {
         anyRequested = true;
         String key = key(stack);
         ItemIcons.Cell cell = CELLS.get(key);
         if (cell == null) {
            int index;
            if (!FREE.isEmpty()) {
               index = FREE.remove(FREE.size() - 1);
            } else {
               if (nextIndex >= 1024) {
                  return;
               }

               index = nextIndex++;
            }

            cell = new ItemIcons.Cell(index, stack.copy());
            cell.lastUsed = frame;
            CELLS.put(key, cell);
         } else {
            cell.lastUsed = frame;
            if (texture != null && cell.drawn) {
               int col = cell.index % 32;
               int row = cell.index / 32;
               float u0 = col * 32 / 1024.0F;
               float u1 = (col + 1) * 32 / 1024.0F;
               float v0 = 1.0F - row * 32 / 1024.0F;
               float v1 = 1.0F - (row + 1) * 32 / 1024.0F;
               list.addImage(((GlTexture)texture).getGlId(), x, y, x + size, y + size, u0, v0, u1, v1);
               drawOverlay(list, stack, x, y, size);
            }
         }
      }
   }

   private static void drawOverlay(ImDrawList list, ItemStack stack, float x, float y, float size) {
      float px = size / 16.0F;
      if (stack.isItemBarVisible()) {
         float barX = x + 2.0F * px;
         float barY = y + 13.0F * px;
         list.addRectFilled(barX, barY, barX + 13.0F * px, barY + 2.0F * px, -16777216);
         int rgb = stack.getItemBarColor();
         int abgr = 0xFF000000 | (rgb & 0xFF) << 16 | rgb & 0xFF00 | rgb >> 16 & 0xFF;
         list.addRectFilled(barX, barY, barX + stack.getItemBarStep() * px, barY + px, abgr);
      }

      if (stack.getCount() != 1) {
         String count = String.valueOf(stack.getCount());
         float fontSize = Math.max(8.0F, 9.0F * px);
         float textW = ImGui.calcTextSizeX(count) * fontSize / ImGui.getFontSize();
         float tx = x + size - textW - px;
         float ty = y + size - fontSize;
         ImFont font = ImGui.getFont();
         list.addText(font, Math.round(fontSize), tx + px, ty + px, -12632257, count);
         list.addText(font, Math.round(fontSize), tx, ty, -1, count);
      }
   }

   public static void renderPending() {
      frame++;
      if (anyRequested && !failed && !CELLS.isEmpty()) {
         anyRequested = false;
         Iterator<Entry<String, ItemIcons.Cell>> it = CELLS.entrySet().iterator();

         while (it.hasNext()) {
            ItemIcons.Cell cell = it.next().getValue();
            if (frame - cell.lastUsed > 120) {
               FREE.add(cell.index);
               it.remove();
            }
         }

         boolean work = false;

         for (ItemIcons.Cell cell : CELLS.values()) {
            work |= !cell.drawn || cell.animated;
         }

         if (work) {
            MinecraftClient client = MinecraftClient.getInstance();
            RenderSystem.backupProjectionMatrix();
            GpuTextureView previousColor = RenderSystem.outputColorTextureOverride;
            GpuTextureView previousDepth = RenderSystem.outputDepthTextureOverride;

            try {
               GpuDevice device = RenderSystem.getDevice();
               if (texture == null) {
                  texture = device.createTexture("Flashback Essentials item icons", 12, TextureFormat.RGBA8, 1024, 1024, 1, 1);
                  textureView = device.createTextureView(texture);
                  depth = device.createTexture("Flashback Essentials item icons depth", 8, TextureFormat.DEPTH32, 1024, 1024, 1, 1);
                  depthView = device.createTextureView(depth);
                  device.createCommandEncoder().clearColorAndDepthTextures(texture, 0, depth, 1.0);
               }

               RenderSystem.outputColorTextureOverride = textureView;
               RenderSystem.outputDepthTextureOverride = depthView;
               RenderSystem.setProjectionMatrix(PROJECTION.set(1024.0F, 1024.0F), ProjectionType.ORTHOGRAPHIC);
               DiffuseLighting lighting = client.gameRenderer.getDiffuseLighting();
               OrderedRenderCommandQueueImpl queue = client.gameRenderer.getEntityRenderCommandQueue();
               RenderDispatcher dispatcher = client.gameRenderer.getEntityRenderDispatcher();
               Immediate consumers = client.getBufferBuilders().getEntityVertexConsumers();
               MatrixStack matrices = new MatrixStack();

               for (ItemIcons.Cell cell : CELLS.values()) {
                  if (!cell.drawn || cell.animated) {
                     int x = cell.index % 32 * 32;
                     int y = cell.index / 32 * 32;
                     device.createCommandEncoder().clearColorAndDepthTextures(texture, 0, depth, 1.0, x, 1024 - y - 32, 32, 32);
                     client.getItemModelManager().clearAndUpdate(STATE, cell.stack, ItemDisplayContext.GUI, client.world, client.player, 0);
                     cell.animated = STATE.isAnimated();
                     lighting.setShaderLights(STATE.isSideLit() ? Type.ITEMS_3D : Type.ITEMS_FLAT);
                     matrices.push();
                     matrices.translate(x + 16.0F, y + 16.0F, 0.0F);
                     matrices.scale(32.0F, -32.0F, 32.0F);
                     RenderSystem.enableScissorForRenderTypeDraws(x, 1024 - y - 32, 32, 32);
                     STATE.render(matrices, queue, 15728880, OverlayTexture.DEFAULT_UV, 0);
                     dispatcher.render();
                     consumers.draw();
                     RenderSystem.disableScissorForRenderTypeDraws();
                     matrices.pop();
                     cell.drawn = true;
                  }
               }
            } catch (Throwable var17) {
               failed = true;
               FlashbackEssentials.LOGGER.error("Couldn't draw item icons for the panel", var17);
            } finally {
               RenderSystem.outputColorTextureOverride = previousColor;
               RenderSystem.outputDepthTextureOverride = previousDepth;
               RenderSystem.restoreProjectionMatrix();
            }
         }
      }
   }

   private static final class Cell {
      final int index;
      final ItemStack stack;
      int lastUsed;
      boolean drawn;
      boolean animated;

      Cell(int index, ItemStack stack) {
         this.index = index;
         this.stack = stack;
      }
   }
}
