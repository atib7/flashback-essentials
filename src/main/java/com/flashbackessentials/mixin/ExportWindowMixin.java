package com.flashbackessentials.mixin;

import com.flashbackessentials.EssentialsSettings;
import com.flashbackessentials.FlashbackEssentials;
import com.flashbackessentials.export.ExportNaming;
import com.flashbackessentials.export.ExportPresets;
import com.flashbackessentials.export.ExportTools;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.moulberry.flashback.configuration.FlashbackConfigV1;
import com.moulberry.flashback.editor.ui.windows.StartExportWindow;
import com.moulberry.flashback.exporting.ExportSettings;
import imgui.moulberry90.type.ImString;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {StartExportWindow.class},
   remap = false
)
public class ExportWindowMixin {
   @WrapOperation(
      method = {"render"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lcom/moulberry/flashback/editor/ui/ImGuiHelper;beginPopupModalCloseable(Ljava/lang/String;I)Z",
         remap = false
      )}
   )
   private static boolean flashbackessentials$rows(String name, int flags, Operation<Boolean> original) {
      boolean open = original.call(name, flags);
      if (open) {
         try {
            ExportTools.drawInExportWindow();
         } catch (Throwable var5) {
            FlashbackEssentials.LOGGER.error("Export window rows failed", var5);
         }
      }

      return open;
   }

   @Inject(
      method = {"render"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lcom/moulberry/flashback/configuration/ForceDefaultExportSettings;apply(Lcom/moulberry/flashback/configuration/FlashbackConfigV1$SubcategoryInternalExport;)V",
         shift = Shift.AFTER,
         remap = false
      )}
   )
   private static void flashbackessentials$defaultPreset(CallbackInfo ci) {
      ExportPresets.applyDefault();
   }

   @WrapOperation(
      method = {"render"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Limgui/moulberry90/type/ImString;set(Ljava/lang/String;)V",
         remap = false
      )}
   )
   private static void flashbackessentials$queueName(ImString string, String value, Operation<Void> original) {
      original.call(string, EssentialsSettings.get().autoNameExports ? ExportNaming.nextName() : value);
   }

   @WrapOperation(
      method = {"getDefaultFilename"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lcom/moulberry/flashback/Utils;resolveFilenameTemplate(Ljava/lang/String;)Ljava/lang/String;",
         remap = false
      )}
   )
   private static String flashbackessentials$fileName(String template, Operation<String> original) {
      return EssentialsSettings.get().autoNameExports ? ExportNaming.nextName() : original.call(template);
   }

   @Inject(
      method = {"createExportSettings"},
      remap = false,
      require = 0,
      at = {@At("HEAD")}
   )
   private static void flashbackessentials$folder(String name, FlashbackConfigV1 config, CallbackInfoReturnable<CompletableFuture<ExportSettings>> cir) {
      Path folder = ExportTools.defaultFolder();
      if (folder != null) {
         config.internalExport.defaultExportPath = folder.toString();
      }
   }

   @WrapOperation(
      method = {"createExportSettings"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lcom/moulberry/flashback/exporting/AsyncFileDialogs;saveFileDialog(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;[Ljava/lang/String;)Ljava/util/concurrent/CompletableFuture;",
         remap = false
      )}
   )
   private static CompletableFuture<String> flashbackessentials$skipSaveDialog(
      String defaultPath, String defaultName, String description, String[] filters, Operation<CompletableFuture<String>> original
   ) {
      return EssentialsSettings.get().skipSaveDialog && EssentialsSettings.get().useDefaultFolder && defaultName != null
         ? ExportTools.straightIntoFolder(ExportTools.skipTarget(defaultPath), defaultName)
         : original.call(defaultPath, defaultName, description, filters);
   }

   @WrapOperation(
      method = {"createExportSettings"},
      remap = false,
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lcom/moulberry/flashback/exporting/AsyncFileDialogs;openFolderDialog(Ljava/lang/String;)Ljava/util/concurrent/CompletableFuture;",
         remap = false
      )}
   )
   private static CompletableFuture<String> flashbackessentials$skipFolderDialog(
      String defaultPath, Operation<CompletableFuture<String>> original, @Local(argsOnly = true) String name
   ) {
      if (EssentialsSettings.get().skipSaveDialog && EssentialsSettings.get().useDefaultFolder) {
         Path folder = ExportTools.skipTarget(defaultPath);
         String job = name != null ? ExportNaming.safe(name) : (EssentialsSettings.get().autoNameExports ? ExportNaming.nextName() : "PNG sequence");
         return ExportTools.newFolderIn(folder, job);
      } else {
         return original.call(defaultPath);
      }
   }

   @ModifyReturnValue(
      method = {"createExportSettings"},
      remap = false,
      require = 0,
      at = {@At("RETURN")}
   )
   private static CompletableFuture<ExportSettings> flashbackessentials$countJob(CompletableFuture<ExportSettings> future, @Local(argsOnly = true) String name) {
      if (future == null) {
         return null;
      } else {
         String used = name != null ? name : (EssentialsSettings.get().autoNameExports ? ExportNaming.nextName() : null);
         return future.thenApply(settings -> {
            if (settings != null) {
               ExportNaming.commit(used);
            }

            return (ExportSettings)settings;
         });
      }
   }
}
