package com.flashbackessentials.mixin;

import com.flashbackessentials.workflow.Hotkeys;
import com.moulberry.flashback.Flashback;
import net.minecraft.client.Keyboard;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Keyboard.class})
public class HotkeyKeyboardMixin {
   @Inject(
      method = {"onKey"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flashbackessentials$hotkeys(long window, int action, KeyInput input, CallbackInfo ci) {
      int key = input.key();
      int modifiers = input.modifiers();
      if (action == 1 && Flashback.isInReplay() && MinecraftClient.getInstance().currentScreen == null) {
         if (!Hotkeys.typingInEditor()) {
            if (window == MinecraftClient.getInstance().getWindow().getHandle() && Hotkeys.onGameKey(key, modifiers)) {
               ci.cancel();
            }
         }
      }
   }
}
