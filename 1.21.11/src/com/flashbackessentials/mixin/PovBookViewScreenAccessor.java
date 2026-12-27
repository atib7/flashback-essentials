package com.flashbackessentials.mixin;

import net.minecraft.client.gui.screen.ingame.BookScreen;
import net.minecraft.client.gui.screen.ingame.BookScreen.Contents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({BookScreen.class})
public interface PovBookViewScreenAccessor {
   @Accessor("contents")
   Contents flashbackessentials$book();

   @Accessor("pageIndex")
   int flashbackessentials$page();
}
