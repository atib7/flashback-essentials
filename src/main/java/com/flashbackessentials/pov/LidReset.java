package com.flashbackessentials.pov;

import com.flashbackessentials.mixin.ChestLidAccessor;
import com.flashbackessentials.mixin.EnderChestLidAccessor;
import com.flashbackessentials.mixin.LidAnimatorAccessor;
import com.flashbackessentials.mixin.ShulkerLidAccessor;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.ChestLidAnimator;
import net.minecraft.block.entity.EnderChestBlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity.AnimationStage;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.WorldChunk;

public final class LidReset {
   private LidReset() {
   }

   public static void closeAll() {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.isOnThread()) {
         closeNow(client);
      } else {
         client.execute(() -> closeNow(client));
      }
   }

   private static void closeNow(MinecraftClient client) {
      ClientWorld world = client.world;
      if (world != null) {
         ChunkPos center = new ChunkPos(client.gameRenderer.getCamera().getBlockPos());
         int radius = client.options.getClampedViewDistance() + 2;

         for (int cx = center.x - radius; cx <= center.x + radius; cx++) {
            for (int cz = center.z - radius; cz <= center.z + radius; cz++) {
               WorldChunk chunk = world.getChunkManager().getWorldChunk(cx, cz);
               if (chunk != null) {
                  for (BlockEntity be : chunk.getBlockEntities().values()) {
                     close(be);
                  }
               }
            }
         }
      }
   }

   private static void close(BlockEntity be) {
      ChestLidAnimator lid = be instanceof ChestBlockEntity chest
         ? ((ChestLidAccessor)chest).flashbackessentials$lid()
         : (be instanceof EnderChestBlockEntity ender ? ((EnderChestLidAccessor)ender).flashbackessentials$lid() : null);
      if (lid != null) {
         LidAnimatorAccessor a = (LidAnimatorAccessor)lid;
         a.flashbackessentials$setOpen(false);
         a.flashbackessentials$setProgress(0.0F);
         a.flashbackessentials$setLastProgress(0.0F);
      } else if (be instanceof ShulkerBoxBlockEntity shulker) {
         ShulkerLidAccessor a = (ShulkerLidAccessor)shulker;
         a.flashbackessentials$setViewerCount(0);
         a.flashbackessentials$setStage(AnimationStage.CLOSED);
         a.flashbackessentials$setProgress(0.0F);
         a.flashbackessentials$setPrevProgress(0.0F);
      }
   }
}
