package com.flashbackessentials.mixin;

import com.flashbackessentials.mount.MountHeadState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin({LivingEntityRenderState.class})
public class MountHeadStateMixin implements MountHeadState {
   @Unique
   private boolean flashbacktext$hideHead;

   @Override
   public boolean flashbacktext$hideHead() {
      return this.flashbacktext$hideHead;
   }

   @Override
   public void flashbacktext$setHideHead(boolean hide) {
      this.flashbacktext$hideHead = hide;
   }
}
