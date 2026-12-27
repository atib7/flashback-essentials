package com.flashbackessentials.mixin;

import com.moulberry.flashback.configuration.FlashbackConfigV1;
import com.moulberry.flashback.editor.ui.windows.StartExportWindow;
import com.moulberry.flashback.exporting.ExportSettings;
import imgui.moulberry90.type.ImString;
import java.util.concurrent.CompletableFuture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(
   value = {StartExportWindow.class},
   remap = false
)
public interface ExportWindowAccessor {
   @Accessor(
      value = "bitrate",
      remap = false
   )
   static ImString flashbackessentials$bitrate() {
      throw new AssertionError();
   }

   @Accessor(
      value = "pngSequenceFormat",
      remap = false
   )
   static ImString flashbackessentials$pngSequenceFormat() {
      throw new AssertionError();
   }

   @Accessor(
      value = "startEndTick",
      remap = false
   )
   static int[] flashbackessentials$startEndTick() {
      throw new AssertionError();
   }

   @Invoker(
      value = "createExportSettings",
      remap = false
   )
   static CompletableFuture<ExportSettings> flashbackessentials$createExportSettings(String name, FlashbackConfigV1 config) {
      throw new AssertionError();
   }
}
