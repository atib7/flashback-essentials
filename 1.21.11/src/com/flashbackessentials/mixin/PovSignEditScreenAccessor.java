package com.flashbackessentials.mixin;

import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.client.gui.screen.ingame.AbstractSignEditScreen;
import net.minecraft.client.util.SelectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({AbstractSignEditScreen.class})
public interface PovSignEditScreenAccessor {
   @Accessor("blockEntity")
   SignBlockEntity flashbackessentials$sign();

   @Accessor("messages")
   String[] flashbackessentials$messages();

   @Accessor("front")
   boolean flashbackessentials$front();

   @Accessor("currentRow")
   int flashbackessentials$line();

   @Accessor("currentRow")
   void flashbackessentials$setLine(int var1);

   @Accessor("ticksSinceOpened")
   void flashbackessentials$setFrame(int var1);

   @Accessor("selectionManager")
   SelectionManager flashbackessentials$field();
}
