package com.flashbackessentials.mixin;

import java.util.List;
import net.minecraft.client.gui.screen.ingame.BookEditScreen;
import net.minecraft.client.gui.screen.ingame.BookSigningScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({BookSigningScreen.class})
public interface PovBookSignScreenAccessor {
   @Accessor("pages")
   List<String> flashbackessentials$pages();

   @Accessor("editScreen")
   BookEditScreen flashbackessentials$book();

   @Accessor("bookTitleTextField")
   TextFieldWidget flashbackessentials$titleBox();
}
