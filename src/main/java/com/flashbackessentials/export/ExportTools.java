package com.flashbackessentials.export;

import com.flashbackessentials.EssentialsSettings;
import com.flashbackessentials.Features;
import com.flashbackessentials.FlashbackEssentials;
import com.flashbackessentials.mixin.ExportWindowAccessor;
import com.flashbackessentials.ui.EssentialsUi;
import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.Utils;
import com.moulberry.flashback.configuration.FlashbackConfigV1;
import com.moulberry.flashback.editor.ui.ImGuiHelper;
import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.editor.ui.windows.StartExportWindow;
import com.moulberry.flashback.exporting.AsyncFileDialogs;
import com.moulberry.flashback.exporting.ExportJobQueue;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import com.moulberry.flashback.state.EditorState.StartAndEnd;
import imgui.moulberry90.ImGui;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;

public final class ExportTools {
   private static final Set<String> handedOut = ConcurrentHashMap.newKeySet();
   private static final float LABEL_WIDTH = 76.0F;

   private ExportTools() {
   }

   public static Path defaultFolder() {
      EssentialsSettings s = EssentialsSettings.get();
      if (s.useDefaultFolder && !s.defaultFolder.isBlank()) {
         try {
            Path p = Path.of(s.defaultFolder);
            Files.createDirectories(p);
            return Files.isDirectory(p) ? p : null;
         } catch (Exception var2) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static void chooseDefaultFolder() {
      chooseDefaultFolder(false);
   }

   public static void chooseDefaultFolder(boolean thenSkipDialog) {
      EssentialsSettings s = EssentialsSettings.get();
      String start = !s.defaultFolder.isBlank() ? s.defaultFolder : Flashback.getConfig().internalExport.defaultExportPath;
      AsyncFileDialogs.openFolderDialog(start).thenAccept(path -> {
         if (path != null && !path.isBlank()) {
            s.defaultFolder = path;
            s.useDefaultFolder = true;
            if (thenSkipDialog) {
               s.skipSaveDialog = true;
            }

            EssentialsSettings.changed();
         }
      });
   }

   public static void stopAsking() {
      EssentialsSettings s = EssentialsSettings.get();
      if (existingDir(s.defaultFolder) == null) {
         String last = Flashback.getConfig().internalExport.defaultExportPath;
         if (existingDir(last) == null) {
            chooseDefaultFolder(true);
            return;
         }

         s.defaultFolder = last;
      }

      s.useDefaultFolder = true;
      s.skipSaveDialog = true;
      EssentialsSettings.changed();
   }

   public static void askAgain() {
      EssentialsSettings s = EssentialsSettings.get();
      s.useDefaultFolder = false;
      s.skipSaveDialog = false;
      EssentialsSettings.changed();
   }

   public static Path existingDir(String path) {
      try {
         if (path != null && !path.isBlank()) {
            Path p = Path.of(path);
            return Files.isDirectory(p) ? p : null;
         } else {
            return null;
         }
      } catch (Exception var2) {
         return null;
      }
   }

   public static CompletableFuture<String> straightIntoFolder(Path folder, String fileName) {
      return CompletableFuture.supplyAsync(() -> {
         int dot = fileName.lastIndexOf(46);
         String base = dot > 0 ? fileName.substring(0, dot) : fileName;
         String ext = dot > 0 ? fileName.substring(dot) : "";
         synchronized (handedOut) {
            String unique = fileName;

            for (int i = 2; Files.exists(folder.resolve(unique)) || handedOut.contains(folder.resolve(unique).toString()); i++) {
               unique = base + " (" + i + ")" + ext;
            }

            String path = folder.resolve(unique).toString();
            handedOut.add(path);
            return path;
         }
      });
   }

   public static CompletableFuture<String> newFolderIn(Path folder, String name) {
      return CompletableFuture.supplyAsync(() -> {
         synchronized (handedOut) {
            Path dir = folder.resolve(name);

            for (int i = 2; Files.exists(dir) || handedOut.contains(dir.toString()); i++) {
               dir = folder.resolve(name + " (" + i + ")");
            }

            handedOut.add(dir.toString());

            try {
               Files.createDirectories(dir);
            } catch (Exception var6) {
               FlashbackEssentials.LOGGER.warn("Couldn't make {}", dir, var6);
            }

            return dir.toString();
         }
      });
   }

   public static void drawInExportWindow() {
      EssentialsSettings s = EssentialsSettings.get();
      float width = EssentialsUi.px(320.0F);
      float LABEL = EssentialsUi.px(76.0F);
      String preset = ExportPresets.DROPDOWN.lastApplied();
      String summary = (preset != null ? preset + "  ·  " : "") + saveModeName(s);
      if (EssentialsUi.section("exportOutput", Features.PRESETS.on() ? "Presets and output" : "Output", true, true, summary)) {
         ExportPresets.DROPDOWN.row(LABEL, width, "Save or load export settings");
         outputRows(s, "export", LABEL, width);
         ImGui.spacing();
      }
   }

   private static String saveModeName(EssentialsSettings s) {
      return !s.useDefaultFolder ? "Ask" : (s.skipSaveDialog ? "Default folder, not asking" : "Default folder");
   }

   public static Path skipTarget(String dialogPath) {
      Path folder = defaultFolder();
      if (folder != null) {
         return folder;
      } else {
         Path dialog = existingDir(dialogPath);
         return dialog != null ? dialog : FabricLoader.getInstance().getGameDir();
      }
   }

   public static void outputRows(EssentialsSettings s, String id, float label, float width) {
      EssentialsUi.label("File name", label);
      int naming = EssentialsUi.choice(
         id + "Naming",
         new String[]{"Scene - Job #", "Name template"},
         new String[]{"Scene name plus a job number", "Flashback's own filename template"},
         s.autoNameExports ? 0 : 1,
         width
      );
      if (naming >= 0 && naming == 0 != s.autoNameExports) {
         s.autoNameExports = naming == 0;
         EssentialsSettings.changed();
      }

      String next;
      try {
         FlashbackConfigV1 config = Flashback.getConfig();
         String ext = config.internalExport.container == null ? "" : config.internalExport.container.extension();
         next = (s.autoNameExports ? ExportNaming.nextName() : Utils.resolveFilenameTemplate(config.exporting.defaultExportFilename))
            + (ext.isEmpty() ? "" : "." + ext);
      } catch (Throwable var12) {
         next = s.autoNameExports ? ExportNaming.nextName() : "";
      }

      if (!next.isEmpty()) {
         String shown = EssentialsUi.fitEnd("Next: " + next, width);
         EssentialsUi.hint(shown, label);
         if (!shown.endsWith(next)) {
            ImGuiHelper.tooltip(EssentialsUi.esc(next));
         }
      }

      EssentialsUi.label("Save to", label);
      int mode = s.useDefaultFolder ? 1 : 0;
      int picked = EssentialsUi.choice(
         id + "SaveMode",
         new String[]{"Ask", "Default folder"},
         new String[]{"Save dialog every time", s.skipSaveDialog ? "Straight into the default folder" : "The save dialog opens in your default folder"},
         mode,
         width
      );
      if (picked == 0 && mode != 0) {
         askAgain();
      } else if (picked == 1 && mode != 1) {
         if (s.defaultFolder.isBlank()) {
            chooseDefaultFolder();
         } else {
            s.useDefaultFolder = true;
            EssentialsSettings.changed();
         }
      }

      EssentialsUi.label("Folder", label);
      float buttons = EssentialsUi.iconSize() * 2.0F + EssentialsUi.px(4.0F);
      folderText(s, width - buttons - EssentialsUi.px(8.0F));
      ImGui.sameLine(label + width - buttons);
      if (EssentialsUi.iconButton('\ue2c7', id + "ChangeFolder", "Choose the default folder")) {
         chooseDefaultFolder();
      }

      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      String last = Flashback.getConfig().internalExport.defaultExportPath;
      boolean canUseLast = existingDir(last) != null && !last.equals(s.defaultFolder);
      ImGui.beginDisabled(!canUseLast);
      if (EssentialsUi.iconButton('\ue889', id + "UseLast", null)) {
         s.defaultFolder = last;
         if (!s.useDefaultFolder) {
            s.useDefaultFolder = true;
            s.skipSaveDialog = false;
         }

         EssentialsSettings.changed();
      }

      ImGui.endDisabled();
      if (ImGui.isItemHovered(1024)) {
         ImGui.setTooltip(EssentialsUi.esc(canUseLast ? "Use last export folder:\n" + last : "Already the last export folder"));
      }

      ImGui.setCursorPosX(label);
      boolean skipping = s.skipSaveDialog && s.useDefaultFolder;
      if (ImGui.checkbox("Don't show the save dialog again##" + id + "SkipDialog", skipping)) {
         if (skipping) {
            s.skipSaveDialog = false;
            EssentialsSettings.changed();
         } else {
            stopAsking();
         }
      }

      ImGuiHelper.tooltip(EssentialsUi.esc(skipping ? "Straight into the default folder" : "Skip the dialog, save into the last folder"));
      if (skipping) {
         EssentialsUi.hint("Saves straight into the folder above", label);
      }
   }

   public static void folderText(EssentialsSettings s, float maxWidth) {
      String folder = s.defaultFolder.isBlank() ? "No folder chosen" : s.defaultFolder;
      String shown = EssentialsUi.fitStart(folder, Math.max(60.0F, maxWidth));
      ImGui.alignTextToFramePadding();
      ImGui.pushStyleColor(0, s.useDefaultFolder && !s.defaultFolder.isBlank() ? -2039584 : -8753298);
      ImGui.textUnformatted(shown);
      ImGui.popStyleColor();
      if (!s.defaultFolder.isBlank()) {
         ImGuiHelper.tooltip(EssentialsUi.esc(folder + (s.useDefaultFolder ? "" : "\n(not used, Save to is Ask)")));
      }
   }

   public static void openExportWindow() {
      if (Flashback.EXPORT_JOB == null && EditorStateManager.getCurrent() != null) {
         StartExportWindow.open();
      }
   }

   public static void queueCurrentScene() {
      EditorState state = EditorStateManager.getCurrent();
      if (state != null && Flashback.getReplayServer() != null && Flashback.EXPORT_JOB == null) {
         FlashbackConfigV1 config = Flashback.getConfig();
         ExportPresets.applyDefault();
         if (config.internalExport.resolution != null
            && config.internalExport.framerate != null
            && config.internalExport.container != null
            && config.internalExport.videoCodec != null) {
            StartAndEnd startEnd = state.getExportStartAndEnd();
            int[] ticks = ExportWindowAccessor.flashbackessentials$startEndTick();
            ticks[0] = startEnd.start();
            ticks[1] = startEnd.end();
            String name = EssentialsSettings.get().autoNameExports ? ExportNaming.nextName() : ExportNaming.sceneName();
            ExportWindowAccessor.flashbackessentials$createExportSettings(name, config).thenAccept(settings -> {
               if (settings != null) {
                  Utils.exportSequenceCount++;
                  ExportJobQueue.queuedJobs.add(settings);
                  ReplayUI.setInfoOverlay("Queued \"" + name + "\" (" + ExportJobQueue.count() + " in the queue)");
               }
            });
         } else {
            openExportWindow();
         }
      }
   }
}
