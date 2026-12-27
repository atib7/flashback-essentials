package com.flashbackessentials.mixin;

import java.util.Set;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({HandledScreen.class})
public interface PovHandledScreenAccessor {
   @Accessor("x")
   int flashbacktext$pov_x();

   @Accessor("y")
   int flashbacktext$pov_y();

   @Invoker("handledScreenTick")
   void flashbacktext$pov_handledScreenTick();

   @Accessor("cursorDragging")
   boolean flashbackessentials$dragging();

   @Accessor("cursorDragging")
   void flashbackessentials$setDragging(boolean var1);

   @Accessor("heldButtonType")
   int flashbackessentials$dragType();

   @Accessor("heldButtonType")
   void flashbackessentials$setDragType(int var1);

   @Accessor("cursorDragSlots")
   Set<Slot> flashbackessentials$dragSlots();

   @Invoker("calculateOffset")
   void flashbackessentials$recountDrag();
}
