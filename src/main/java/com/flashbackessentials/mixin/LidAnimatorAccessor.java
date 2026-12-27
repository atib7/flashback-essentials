package com.flashbackessentials.mixin;

import net.minecraft.block.entity.ChestLidAnimator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({ChestLidAnimator.class})
public interface LidAnimatorAccessor {
   @Accessor("open")
   void flashbackessentials$setOpen(boolean var1);

   @Accessor("progress")
   void flashbackessentials$setProgress(float var1);

   @Accessor("lastProgress")
   void flashbackessentials$setLastProgress(float var1);
}
