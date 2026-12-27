package com.flashbackessentials.mixin;

import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemGroup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({CreativeInventoryScreen.class})
public interface PovCreativeScreenAccessor {
   @Accessor("selectedTab")
   static ItemGroup flashbackessentials$tab() {
      throw new AssertionError();
   }

   @Accessor("scrollPosition")
   float flashbackessentials$scroll();

   @Accessor("searchBox")
   TextFieldWidget flashbackessentials$searchBox();
}
