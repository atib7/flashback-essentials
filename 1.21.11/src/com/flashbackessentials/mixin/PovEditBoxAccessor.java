package com.flashbackessentials.mixin;

import net.minecraft.client.gui.widget.TextFieldWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({TextFieldWidget.class})
public interface PovEditBoxAccessor {
   @Accessor("selectionEnd")
   int flashbackessentials$highlightPos();

   @Accessor("lastSwitchFocusTime")
   void flashbackessentials$setFocusedTime(long var1);
}
