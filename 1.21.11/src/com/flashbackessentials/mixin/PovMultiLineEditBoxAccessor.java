package com.flashbackessentials.mixin;

import net.minecraft.client.gui.EditBox;
import net.minecraft.client.gui.widget.EditBoxWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({EditBoxWidget.class})
public interface PovMultiLineEditBoxAccessor {
   @Accessor("editBox")
   EditBox flashbackessentials$field();

   @Accessor("lastSwitchFocusTime")
   void flashbackessentials$setFocusedTime(long var1);
}
