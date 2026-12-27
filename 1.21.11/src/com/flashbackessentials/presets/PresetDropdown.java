package com.flashbackessentials.presets;

import com.flashbackessentials.Features;
import com.flashbackessentials.FlashbackEssentials;
import com.flashbackessentials.ui.EssentialsUi;
import com.google.gson.JsonObject;
import com.moulberry.flashback.editor.ui.ImGuiHelper;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.type.ImString;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

public final class PresetDropdown {
   public static final char ICON_STAR = '\ue838';
   public static final char ICON_STAR_EMPTY = '\ue83a';
   public static final char ICON_PIN = '\uf10d';
   public static final char ICON_TUNE = '\ue429';
   public static final char ICON_SAVE = '\ue161';
   public static final char ICON_EDIT = '\ue3c9';
   public static final char ICON_DELETE = '\ue872';
   public static final char ICON_CLOSE = '\ue5cd';
   public static final char ICON_UNDO = '\ue166';
   public static final char ICON_LENS = '\ue3af';
   public static final char ICON_SHAKE = '\ue62d';
   public static final char ICON_MOVIE = '\ue02c';
   public static final char ICON_FOLDER = '\ue2c7';
   public static final char ICON_KEYBOARD = '\ue312';
   public static final char ICON_FLAG = '\ue153';
   public static final char ICON_SEARCH = '\ue8b6';
   public static final char ICON_PLAY = '\ue037';
   public static final char ICON_TARGET = '\ue1b3';
   public static final char ICON_PALETTE = '\ue40a';
   public static final char ICON_REFRESH = '\ue5d5';
   public static final char ICON_CHECK = '\ue5ca';
   public static final char ICON_LABEL = '\ue892';
   public static final char ICON_HISTORY = '\ue889';
   public static final char ICON_UP = '\ue5d8';
   public static final char ICON_ADD = '\ue145';
   public static final char ICON_DRAG = '\ue945';
   public static final char[] ICONS = new char[]{
      '\ue838',
      '\ue83a',
      '\uf10d',
      '\ue429',
      '\ue161',
      '\ue3c9',
      '\ue872',
      '\ue5cd',
      '\ue166',
      '\ue3af',
      '\ue62d',
      '\ue02c',
      '\ue2c7',
      '\ue312',
      '\ue153',
      '\ue8b6',
      '\ue037',
      '\ue1b3',
      '\ue40a',
      '\ue5d5',
      '\ue5ca',
      '\ue892',
      '\ue889',
      '\ue5d8',
      '\ue145',
      '\ue945'
   };
   public static final int STAR_YELLOW = -16721921;
   public static final int FAINT = -8753298;
   public static final int MUTED = -5858406;
   public static final int RED = -11513616;
   private final String id;
   private final String emptyTitle;
   private final char icon;
   private final PresetStore store;
   private final Supplier<List<PresetDropdown.BuiltIn>> builtIns;
   private final PresetDropdown.Handler handler;
   private final boolean previews;
   private final String pinMeaning;
   private final String saveHint;
   private final float popupWidth;
   private final ImString newName = ImGuiHelper.createResizableImString("");
   private final ImString renameBuffer = ImGuiHelper.createResizableImString("");
   private String lastApplied;
   private PresetStore.Preset undoPreset;
   private boolean undoWasDefault;
   private Object previewing;
   private boolean wasOpen;
   private long lastDrawn;
   private static final List<PresetDropdown> ALL = new CopyOnWriteArrayList<>();

   public PresetDropdown(
      String id,
      String emptyTitle,
      char icon,
      PresetStore store,
      Supplier<List<PresetDropdown.BuiltIn>> builtIns,
      PresetDropdown.Handler handler,
      boolean previews,
      String pinMeaning,
      String saveHint,
      float popupWidth
   ) {
      this.id = id;
      this.emptyTitle = emptyTitle;
      this.icon = icon;
      this.store = store;
      this.builtIns = builtIns;
      this.handler = handler;
      this.previews = previews;
      this.pinMeaning = pinMeaning;
      this.saveHint = saveHint;
      this.popupWidth = popupWidth;
      ALL.add(this);
   }

   public static void tickAll() {
      long now = System.currentTimeMillis();

      for (PresetDropdown d : ALL) {
         if (d.previewing != null && now - d.lastDrawn > 250L) {
            d.stopPreview();
         }
      }
   }

   public PresetStore store() {
      return this.store;
   }

   public String lastApplied() {
      return this.lastApplied;
   }

   public void setLastApplied(String name) {
      this.lastApplied = name;
   }

   public void row(float labelWidth, String tooltip) {
      this.row(labelWidth, -1.0F, tooltip);
   }

   public void row(float labelWidth, float width, String tooltip) {
      if (Features.PRESETS.on()) {
         EssentialsUi.label("Presets", labelWidth);
         this.draw(width, tooltip);
      }
   }

   public void draw(float width, String tooltip) {
      if (Features.PRESETS.on()) {
         this.lastDrawn = System.currentTimeMillis();
         List<PresetStore.Preset> presets = this.store.sorted();
         List<PresetDropdown.BuiltIn> builtInList = this.builtIns == null ? List.of() : this.builtIns.get();
         if (this.lastApplied != null && this.store.find(this.lastApplied) == null && builtInList.stream().noneMatch(b -> b.name.equals(this.lastApplied))) {
            this.lastApplied = null;
         }

         String current = this.currentName(presets, builtInList);
         String preview = this.icon + "  " + (current != null ? current : this.emptyTitle);
         ImGui.setNextItemWidth(width);
         float popupWidth = EssentialsUi.px(this.popupWidth);
         ImGui.setNextWindowSizeConstraints(popupWidth, 0.0F, popupWidth, EssentialsUi.px(460.0F));
         if (!ImGui.beginCombo("##" + this.id, preview, 8)) {
            if (this.wasOpen) {
               this.wasOpen = false;
               this.stopPreview();
               this.undoPreset = null;
            }

            if (tooltip != null) {
               ImGui.setItemTooltip(EssentialsUi.esc(tooltip));
            }
         } else {
            this.wasOpen = true;
            Object hovered = null;
            float h = ImGui.getTextLineHeight();
            float rowRight = Math.min(
                  ImGui.getContentRegionAvailX(), popupWidth - ImGui.getStyle().getWindowPaddingX() * 2.0F - ImGui.getStyle().getScrollbarSize()
               )
               - EssentialsUi.px(2.0F);
            float rowStart = ImGui.getCursorPosX();
            String defaultName = this.pinMeaning == null ? "" : this.store.defaultName();
            if (presets.isEmpty() && builtInList.isEmpty()) {
               ImGui.textDisabled(EssentialsUi.esc("No presets yet: name one below and save."));
            }

            PresetStore.Preset toDelete = null;

            for (int i = 0; i < presets.size(); i++) {
               PresetStore.Preset p = presets.get(i);
               ImGui.pushID("p" + i);
               ImDrawList list = ImGui.getWindowDrawList();
               float x = ImGui.getCursorScreenPosX();
               float y = ImGui.getCursorScreenPosY();
               if (ImGui.invisibleButton("##star", h, h)) {
                  this.store.toggleFavourite(p);
               }

               boolean starHovered = ImGui.isItemHovered();
               list.addText(x, y, p.favourite ? -16721921 : (starHovered ? -5858406 : -8753298), String.valueOf((char)(p.favourite ? '\ue838' : '\ue83a')));
               ImGui.setItemTooltip(EssentialsUi.esc(p.favourite ? "Unfavourite" : "Favourite: keep at the top"));
               ImGui.sameLine();
               boolean isDefault = !defaultName.isEmpty() && p.name.equals(defaultName);
               String detail = this.safeDetail(p.data);
               float detailWidth = detail.isEmpty() ? 0.0F : ImGuiHelper.calcTextWidth(detail) + EssentialsUi.px(8.0F);
               float selectableWidth = Math.max(EssentialsUi.px(40.0F), rowRight - h - EssentialsUi.px(8.0F) - detailWidth - h - EssentialsUi.px(6.0F));
               if (ImGui.selectable(p.name + (isDefault ? "  \uf10d" : ""), p.name.equals(current), 16, selectableWidth, 0.0F)) {
                  this.previewing = null;
                  safe(() -> this.handler.apply(p.data));
                  this.lastApplied = p.name;
               }

               if (ImGui.isItemHovered()) {
                  hovered = p;
                  if (this.previews) {
                     this.startPreview(p, p.data);
                  }

                  if (isDefault) {
                     ImGui.setTooltip(EssentialsUi.esc(this.pinMeaning));
                  }
               }

               if (ImGui.beginPopupContextItem("##presetMenu")) {
                  this.stopPreview();
                  this.menu(p, isDefault);
                  ImGui.endPopup();
               }

               if (!detail.isEmpty()) {
                  ImGui.sameLine();
                  ImGui.textDisabled(EssentialsUi.esc(detail));
               }

               ImGui.sameLine(rowStart + rowRight - h);
               float xx = ImGui.getCursorScreenPosX();
               float xy = ImGui.getCursorScreenPosY();
               ImGui.dummy(h, h);
               boolean xHovered = ImGui.isWindowHovered() && ImGui.isMouseHoveringRect(xx - 2.0F, xy - 1.0F, xx + h + 2.0F, xy + h + 1.0F);
               if (xHovered && ImGui.isMouseClicked(0)) {
                  toDelete = p;
               }

               if (xHovered) {
                  ImGui.setTooltip(EssentialsUi.esc("Delete \"" + p.name + "\""));
               }

               list.addText(xx, xy, xHovered ? -11513616 : -8753298, String.valueOf('\ue5cd'));
               ImGui.popID();
            }

            if (toDelete != null) {
               this.undoWasDefault = toDelete.name.equals(this.store.defaultName());
               this.undoPreset = toDelete;
               if (toDelete.name.equals(this.lastApplied)) {
                  this.lastApplied = null;
               }

               this.stopPreview();
               this.store.delete(toDelete);
            }

            if (this.undoPreset != null) {
               ImGui.pushStyleColor(0, -5858406);
               if (ImGui.selectable("\ue166  Undo delete \"" + this.undoPreset.name + "\"", false, 1, 0.0F, 0.0F)) {
                  this.store.restore(this.undoPreset, this.undoWasDefault);
                  this.undoPreset = null;
               }

               ImGui.popStyleColor();
            }

            if (!builtInList.isEmpty()) {
               ImGuiHelper.separatorWithText("Built-in");

               for (int i = 0; i < builtInList.size(); i++) {
                  PresetDropdown.BuiltIn b = builtInList.get(i);
                  ImGui.pushID("b" + i);
                  ImGui.dummy(h, h);
                  ImGui.sameLine();
                  float detailWidthx = b.detail.isEmpty() ? 0.0F : ImGuiHelper.calcTextWidth(b.detail) + EssentialsUi.px(8.0F);
                  if (ImGui.selectable(
                     b.name, b.name.equals(current), 0, Math.max(EssentialsUi.px(40.0F), rowRight - h - EssentialsUi.px(8.0F) - detailWidthx), 0.0F
                  )) {
                     this.previewing = null;
                     safe(() -> this.handler.apply(b.data));
                     this.lastApplied = b.name;
                  }

                  if (ImGui.isItemHovered()) {
                     hovered = b;
                     if (this.previews) {
                        this.startPreview(b, b.data);
                     }
                  }

                  if (!b.detail.isEmpty()) {
                     ImGui.sameLine();
                     ImGui.textDisabled(EssentialsUi.esc(b.detail));
                  }

                  ImGui.popID();
               }
            }

            if (hovered == null) {
               this.stopPreview();
            }

            ImGui.separator();
            ImGui.setNextItemWidth(Math.max(EssentialsUi.px(80.0F), rowRight - ImGuiHelper.calcTextWidth("\ue161 Save") - EssentialsUi.px(24.0F)));
            ImGui.inputTextWithHint("##newPreset", "New preset name", this.newName);
            boolean enter = enterPressed();
            ImGui.sameLine();
            String typed = ImGuiHelper.getString(this.newName).trim();
            ImGui.beginDisabled(typed.isEmpty());
            if ((ImGui.button("\ue161 Save") || enter) && !typed.isEmpty()) {
               this.stopPreview();
               JsonObject captured = this.safeCapture();
               if (captured != null) {
                  this.store.put(typed, captured);
               }

               this.lastApplied = typed;
               this.newName.set("");
            }

            ImGui.endDisabled();
            if (this.store.find(typed) != null) {
               ImGui.setItemTooltip(EssentialsUi.esc("Replaces \"" + this.store.find(typed).name + "\""));
            } else if (this.saveHint != null) {
               ImGui.setItemTooltip(EssentialsUi.esc(this.saveHint));
            }

            ImGui.pushStyleColor(0, -8753298);
            ImGui.pushTextWrapPos(ImGui.getCursorPosX() + rowRight);
            ImGui.textWrapped(EssentialsUi.esc(this.previews ? "Hover: preview, click: apply, right click: more" : "Click to apply, right-click for more."));
            if (this.pinMeaning != null) {
               ImGui.textWrapped(EssentialsUi.esc("\uf10d = " + this.pinMeaning));
            }

            ImGui.popTextWrapPos();
            ImGui.popStyleColor();
            ImGui.endCombo();
         }
      }
   }

   private static void safe(Runnable r) {
      try {
         r.run();
      } catch (Throwable var2) {
         FlashbackEssentials.LOGGER.warn("Preset failed", var2);
      }
   }

   private String currentName(List<PresetStore.Preset> presets, List<PresetDropdown.BuiltIn> builtIns) {
      if (this.previewing != null) {
         return this.lastApplied;
      } else {
         boolean canTell = false;

         for (PresetStore.Preset p : presets) {
            Boolean m = this.safeMatches(p.data);
            if (m == null) {
               return this.lastApplied;
            }

            canTell = true;
            if (m) {
               return p.name;
            }
         }

         for (PresetDropdown.BuiltIn b : builtIns) {
            Boolean mx = this.safeMatches(b.data);
            if (mx == null) {
               return this.lastApplied;
            }

            canTell = true;
            if (mx) {
               return b.name;
            }
         }

         return canTell ? null : this.lastApplied;
      }
   }

   private Boolean safeMatches(JsonObject data) {
      try {
         return this.handler.matches(data);
      } catch (Throwable var3) {
         return false;
      }
   }

   private String safeDetail(JsonObject data) {
      try {
         String d = this.handler.detail(data);
         return d == null ? "" : d;
      } catch (Throwable var3) {
         return "";
      }
   }

   private JsonObject safeCapture() {
      try {
         return this.handler.capture();
      } catch (Throwable var2) {
         FlashbackEssentials.LOGGER.warn("Couldn't read the current settings", var2);
         return null;
      }
   }

   private static boolean enterPressed() {
      return (ImGui.isItemActive() || ImGui.isItemDeactivated()) && (ImGui.isKeyPressed(525, false) || ImGui.isKeyPressed(627, false));
   }

   private void startPreview(Object key, JsonObject data) {
      if (this.previewing != key) {
         if (this.previewing != null) {
            safe(this.handler::endPreview);
         }

         this.previewing = key;
         safe(() -> this.handler.preview(data));
      }
   }

   private void stopPreview() {
      if (this.previewing != null) {
         this.previewing = null;
         safe(this.handler::endPreview);
      }
   }

   private void menu(PresetStore.Preset p, boolean isDefault) {
      ImGui.textDisabled(EssentialsUi.esc(p.name));
      if (ImGui.menuItem("\ue161  Update with current settings")) {
         JsonObject captured = this.safeCapture();
         if (captured != null) {
            this.store.put(p.name, captured);
         }

         this.lastApplied = p.name;
      }

      if (this.pinMeaning != null && ImGui.menuItem("\uf10d" + (isDefault ? "  Unpin" : "  Pin"))) {
         this.store.setDefault(isDefault ? "" : p.name);
      }

      if (this.pinMeaning != null && ImGui.isItemHovered()) {
         ImGui.setTooltip(EssentialsUi.esc(this.pinMeaning));
      }

      if (ImGui.menuItem((p.favourite ? 59450 : 59448) + (p.favourite ? "  Unfavourite" : "  Favourite"))) {
         this.store.toggleFavourite(p);
      }

      ImGui.separator();
      if (ImGui.isWindowAppearing()) {
         this.renameBuffer.set(p.name);
      }

      ImGui.textDisabled(EssentialsUi.esc("\ue3c9  Rename (Enter to confirm)"));
      ImGui.setNextItemWidth(EssentialsUi.px(200.0F));
      ImGui.inputText("##rename", this.renameBuffer);
      if (enterPressed()) {
         String old = p.name;
         if (this.store.rename(p, ImGuiHelper.getString(this.renameBuffer).trim()) && old.equals(this.lastApplied)) {
            this.lastApplied = p.name;
         }

         ImGui.closeCurrentPopup();
      }

      ImGui.separator();
      if (ImGui.menuItem("\ue872  Delete")) {
         this.undoWasDefault = isDefault;
         this.undoPreset = p;
         if (p.name.equals(this.lastApplied)) {
            this.lastApplied = null;
         }

         this.store.delete(p);
      }
   }

   public record BuiltIn(String name, String detail, JsonObject data) {
   }

   public interface Handler {
      JsonObject capture();

      void apply(JsonObject var1);

      default void preview(JsonObject data) {
      }

      default void endPreview() {
      }

      default Boolean matches(JsonObject data) {
         return null;
      }

      default String detail(JsonObject data) {
         return "";
      }
   }
}
