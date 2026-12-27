package com.flashbackessentials.mixin;

import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity.AnimationStage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({ShulkerBoxBlockEntity.class})
public interface ShulkerLidAccessor {
   @Accessor("viewerCount")
   void flashbackessentials$setViewerCount(int var1);

   @Accessor("animationStage")
   void flashbackessentials$setStage(AnimationStage var1);

   @Accessor("animationProgress")
   void flashbackessentials$setProgress(float var1);

   @Accessor("lastAnimationProgress")
   void flashbackessentials$setPrevProgress(float var1);
}
