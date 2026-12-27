package com.flashbackessentials.mixin;

import java.util.List;
import net.minecraft.screen.Property;
import net.minecraft.screen.ScreenHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({ScreenHandler.class})
public interface PovScreenHandlerAccessor {
   @Accessor("properties")
   List<Property> flashbacktext$pov_properties();
}
