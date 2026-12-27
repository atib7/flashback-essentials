package com.flashbackessentials.mixin;

import java.util.List;
import net.minecraft.client.gui.screen.ingame.BookEditScreen;
import net.minecraft.client.gui.widget.EditBoxWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({BookEditScreen.class})
public interface PovBookEditScreenAccessor {
   @Accessor("pages")
   List<String> flashbackessentials$pages();

   @Accessor("currentPage")
   int flashbackessentials$page();

   @Accessor("currentPage")
   void flashbackessentials$setPage(int var1);

   @Accessor("editBox")
   EditBoxWidget flashbackessentials$pageBox();

   @Invoker("updatePage")
   void flashbackessentials$updatePage();

   @Invoker("updatePreviousPageButtonVisibility")
   void flashbackessentials$updateButtons();
}
