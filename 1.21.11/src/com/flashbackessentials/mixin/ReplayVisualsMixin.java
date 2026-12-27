package com.flashbackessentials.mixin;

import com.flashbackessentials.GuideSettings;
import com.moulberry.flashback.visuals.ReplayVisuals;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(
   value = {ReplayVisuals.class},
   remap = false
)
public class ReplayVisualsMixin implements GuideSettings {
   @Unique
   private String flashbacktextGuide = "";
   @Unique
   private int flashbacktextGuideFlip = 0;
   @Unique
   private boolean flashbacktextSmoothJoinsOff = false;
   @Unique
   private boolean flashbackessentialsNametagsBehindBlocks = false;

   @Override
   public boolean flashbackessentials$nametagsBehindBlocks() {
      return this.flashbackessentialsNametagsBehindBlocks;
   }

   @Override
   public void flashbackessentials$setNametagsBehindBlocks(boolean on) {
      this.flashbackessentialsNametagsBehindBlocks = on;
   }

   @Override
   public boolean flashbacktext$smoothJoins() {
      return !this.flashbacktextSmoothJoinsOff;
   }

   @Override
   public void flashbacktext$setSmoothJoins(boolean on) {
      this.flashbacktextSmoothJoinsOff = !on;
   }

   @Override
   public String flashbacktext$guide() {
      return this.flashbacktextGuide == null ? "" : this.flashbacktextGuide;
   }

   @Override
   public void flashbacktext$setGuide(String guide) {
      this.flashbacktextGuide = guide;
   }

   @Override
   public int flashbacktext$guideFlip() {
      return this.flashbacktextGuideFlip;
   }

   @Override
   public void flashbacktext$setGuideFlip(int flip) {
      this.flashbacktextGuideFlip = flip;
   }
}
