package com.flashbackessentials.workflow;

import com.flashbackessentials.EssentialsSettings;
import com.flashbackessentials.export.ExportTools;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.ImGuiIO;

public final class Hotkeys {
   public static EssentialsSettings.Hotkey capturing;
   public static volatile long capturingDrawn;
   private static long lastFired;
   private static volatile boolean wantTextInput;
   private static volatile long lastEditorFrame;

   private Hotkeys() {
   }

   public static String describe(EssentialsSettings.Hotkey k) {
      if (k != null && k.key != 0) {
         String name = ImGui.getKeyName(k.key);
         return (k.ctrl ? "Ctrl+" : "") + (k.shift ? "Shift+" : "") + (k.alt ? "Alt+" : "") + (name != null && !name.isEmpty() ? name : "?");
      } else {
         return "None";
      }
   }

   private static boolean isModifier(int key) {
      return key >= 527 && key <= 534;
   }

   private static boolean pressed(EssentialsSettings.Hotkey k, ImGuiIO io) {
      return k != null && k.key != 0 && k.ctrl == io.getKeyCtrl() && k.shift == io.getKeyShift() && k.alt == io.getKeyAlt() && ImGui.isKeyPressed(k.key, false);
   }

   public static boolean typingInEditor() {
      return wantTextInput && System.currentTimeMillis() - lastEditorFrame < 500L;
   }

   public static int toGlfw(int key) {
      if (key >= 546 && key <= 571) {
         return 65 + key - 546;
      } else if (key >= 536 && key <= 545) {
         return 48 + key - 536;
      } else if (key >= 572 && key <= 583) {
         return 290 + key - 572;
      } else {
         return switch (key) {
            case 512 -> 258;
            case 513 -> 263;
            case 514 -> 262;
            case 515 -> 265;
            case 516 -> 264;
            case 517 -> 266;
            case 518 -> 267;
            case 519 -> 268;
            case 520 -> 269;
            case 521 -> 260;
            case 522 -> 261;
            default -> 0;
            case 524 -> 32;
            case 525 -> 257;
         };
      }
   }

   private static boolean matches(EssentialsSettings.Hotkey k, int glfwKey, int mods) {
      return k != null && k.key != 0 && toGlfw(k.key) == glfwKey && k.ctrl == ((mods & 2) != 0) && k.shift == ((mods & 1) != 0) && k.alt == ((mods & 4) != 0);
   }

   public static boolean onGameKey(int glfwKey, int mods) {
      if (capturing != null) {
         return false;
      } else {
         EssentialsSettings s = EssentialsSettings.get();
         if (matches(s.queueHotkey, glfwKey, mods)) {
            fire(true);
            return true;
         } else if (matches(s.exportHotkey, glfwKey, mods)) {
            fire(false);
            return true;
         } else {
            return false;
         }
      }
   }

   private static void fire(boolean queue) {
      long now = System.currentTimeMillis();
      if (now - lastFired >= 200L) {
         lastFired = now;
         if (queue) {
            ExportTools.queueCurrentScene();
         } else {
            ExportTools.openExportWindow();
         }
      }
   }

   public static void tick() {
      ImGuiIO io = ImGui.getIO();
      wantTextInput = io.getWantTextInput();
      lastEditorFrame = System.currentTimeMillis();
      if (capturing != null && System.currentTimeMillis() - capturingDrawn > 300L) {
         capturing = null;
      }

      if (capturing != null) {
         for (int key = 512; key < 631; key++) {
            if (!isModifier(key) && ImGui.isKeyPressed(key, false)) {
               if (key == 526) {
                  capturing = null;
                  return;
               }

               capturing.key = key;
               capturing.ctrl = io.getKeyCtrl();
               capturing.shift = io.getKeyShift();
               capturing.alt = io.getKeyAlt();
               capturing = null;
               EssentialsSettings.changed();
               return;
            }
         }
      } else if (!io.getWantTextInput()) {
         EssentialsSettings s = EssentialsSettings.get();
         if (pressed(s.queueHotkey, io)) {
            fire(true);
         } else if (pressed(s.exportHotkey, io)) {
            fire(false);
         }
      }
   }
}
