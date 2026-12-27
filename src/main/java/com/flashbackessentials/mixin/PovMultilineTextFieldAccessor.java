package com.flashbackessentials.mixin;

import net.minecraft.client.gui.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({EditBox.class})
public interface PovMultilineTextFieldAccessor {
   @Accessor("cursor")
   void flashbackessentials$setCursor(int var1);

   @Accessor("selectionEnd")
   int flashbackessentials$selectCursor();

   @Accessor("selectionEnd")
   void flashbackessentials$setSelectCursor(int var1);
}
