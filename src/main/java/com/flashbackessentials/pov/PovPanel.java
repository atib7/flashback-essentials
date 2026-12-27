package com.flashbackessentials.pov;

import com.flashbackessentials.Features;
import com.flashbackessentials.FlashbackEssentials;
import com.flashbackessentials.ui.EssentialsPanel;
import com.flashbackessentials.ui.EssentialsUi;
import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.type.ImString;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntConsumer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.component.type.ItemEnchantmentsComponent.Builder;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.Item.TooltipContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

public final class PovPanel {
   private static float SLOT = 34.0F;
   private static float GAP = 3.0F;
   private static float GRID = 9.0F * SLOT + 8.0F * GAP;
   private static float LABEL = 96.0F;
   private static final int MUTED = -5858406;
   private static final int FAINT = -8753298;
   private static final int NEW_PURPLE = -560733;
   private static final int DANGER = -11578407;
   private static final int GREEN = -10835113;
   private static final int SLOT_BG = -13751768;
   private static final int SLOT_HOVER = -12041665;
   private static final int SLOT_EDGE = -12633802;
   public static final char ICON_BACKPACK = '\uf19c';
   public static final char ICON_RIGHT = '\ue5cc';
   public static final char ICON_LEFT = '\ue5cb';
   public static final char ICON_DELETE = '\ue872';
   public static final char ICON_COPY = '\ue14d';
   public static final char ICON_PASTE = '\ue14f';
   public static final char ICON_RESET = '\uf053';
   public static final char ICON_SEARCH = '\ue8b6';
   public static final char ICON_SAVE = '\ue161';
   public static final char ICON_CLOSE = '\ue5cd';
   public static final char ICON_BLOCK = '\ue14b';
   public static final char ICON_START = '\uea77';
   public static final char ICON_END = '\ue9ba';
   public static final char ICON_MOUSE = '\ue323';
   public static final char ICON_SPARKLE = '\ue65f';
   public static final char ICON_PERSON = '\ue7fd';
   public static final char[] ICONS = new char[]{
      '\uf19c',
      '\ue5cc',
      '\ue5cb',
      '\ue872',
      '\ue14d',
      '\ue14f',
      '\uf053',
      '\ue8b6',
      '\ue161',
      '\ue5cd',
      '\ue14b',
      '\uea77',
      '\ue9ba',
      '\ue323',
      '\ue65f',
      '\ue7fd'
   };
   private static final String SLOT_PAYLOAD = "flashbacktextPov_slot";
   private static final String ITEM_PAYLOAD = "flashbacktextPov_item";
   private static UUID chosen;
   private static int selectedSlot = -1;
   private static ItemStack clipboard;
   private static final ImString search = new ImString(64);
   private static final ImString nameBuffer = new ImString(256);
   private static Object nameBufferFor;
   private static final ImString presetName = new ImString(64);
   private static String chosenPreset;
   private static List<Item> allItems;
   private static List<Item> filtered;
   private static String filteredFor;
   private static boolean warned;
   private static boolean embedded;
   private static final String[] HELD = new String[]{"As recorded", "Slot 1", "Slot 2", "Slot 3", "Slot 4", "Slot 5", "Slot 6", "Slot 7", "Slot 8", "Slot 9"};

   private PovPanel() {
   }

   public static void drawEmbedded() {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.world != null && Flashback.isInReplay()) {
         float avail = ImGui.getContentRegionAvailX();
         GAP = EssentialsUi.px(3.0F);
         SLOT = Math.max(EssentialsUi.px(18.0F), Math.min(EssentialsUi.px(34.0F), (avail - 8.0F * GAP) / 9.0F));
         GRID = 9.0F * SLOT + 8.0F * GAP;
         LABEL = Math.min(EssentialsUi.px(96.0F), avail * 0.32F);
         embedded = true;

         try {
            body(PovSettings.get());
         } catch (Throwable var6) {
            if (!warned) {
               warned = true;
               FlashbackEssentials.LOGGER.error("Inventory and POV tab failed", var6);
            }
         } finally {
            embedded = false;
         }
      }
   }

   public static void recordingPreferences() {
      LABEL = EssentialsUi.px(96.0F);
      GRID = 9.0F * EssentialsUi.px(34.0F) + 8.0F * EssentialsUi.px(3.0F);
      recording(PovSettings.get());
   }

   public static void entityPopup(Entity entity) {
      if (entity instanceof PlayerEntity player && Features.POV.on()) {
         ImGui.separator();
         if (ImGui.button("\uf19c  Inventory and POV")) {
            chosen = player.getUuid();
            selectedSlot = -1;
            EssentialsPanel.show(EssentialsPanel.Tab.POV);
            ImGui.closeCurrentPopup();
         }
      }
   }

   private static void body(PovSettings settings) {
      MinecraftClient client = MinecraftClient.getInstance();
      PlayerEntity target = target(client);
      playerPicker(client, target);
      if (target == null) {
         hint("No players in this replay.");
      } else {
         PovState state = PovClient.state(target.getUuid());
         statusLine(state);
         ImGui.spacing();
         FakeInventory fake = Fakes.get(target.getUuid());
         int fakes = fake == null ? 0 : fake.fakeCount();
         String summary = fake != null && fake.doesAnything() ? (fake.enabled ? fakes + " fake · On" : fakes + " fake · Off") : "None";
         if (section("Fake items", true, true, summary)) {
            fakeItems(target, state);
         }

         if (section("Show in this replay", false, true, settings.showOverlay ? overlaySummary(settings) : "Off")) {
            overlay(settings, state);
         }
      }
   }

   private static PlayerEntity target(MinecraftClient client) {
      List<AbstractClientPlayerEntity> players = players(client);
      if (chosen != null) {
         for (AbstractClientPlayerEntity p : players) {
            if (p.getUuid().equals(chosen)) {
               return p;
            }
         }
      }

      AbstractClientPlayerEntity spectating = Flashback.getSpectatingPlayer();
      if (spectating != null) {
         return spectating;
      } else {
         for (AbstractClientPlayerEntity px : players) {
            if (PovClient.state(px.getUuid()) != null) {
               return px;
            }
         }

         return players.isEmpty() ? null : players.get(0);
      }
   }

   private static List<AbstractClientPlayerEntity> players(MinecraftClient client) {
      List<AbstractClientPlayerEntity> players = new ArrayList<>();

      for (AbstractClientPlayerEntity p : client.world.getPlayers()) {
         if (p != client.player) {
            players.add(p);
         }
      }

      return players;
   }

   private static String playerLabel(PlayerEntity p) {
      return p.getGameProfile().name() + (PovClient.state(p.getUuid()) != null ? "  ·  POV recorded" : "");
   }

   private static void playerPicker(MinecraftClient client, PlayerEntity target) {
      label("Player");
      ImGui.setNextItemWidth(-1.0F);
      boolean spectated = target != null && target == Flashback.getSpectatingPlayer();
      String preview = target == null ? "-" : playerLabel(target) + (spectated ? "  ·  spectated" : "");
      if (ImGui.beginCombo("##flashbacktextPovPlayer", preview)) {
         if (ImGui.selectable("Follow the camera (spectated player)", chosen == null)) {
            chosen = null;
            selectedSlot = -1;
         }

         for (AbstractClientPlayerEntity p : players(client)) {
            if (ImGui.selectable(playerLabel(p) + "##" + p.getUuid(), p.getUuid().equals(chosen))) {
               chosen = p.getUuid();
               selectedSlot = -1;
            }
         }

         ImGui.endCombo();
      }
   }

   private static void statusLine(PovState state) {
      ImDrawList list = ImGui.getWindowDrawList();
      float x = ImGui.getCursorScreenPosX();
      float y = ImGui.getCursorScreenPosY();
      float h = ImGui.getTextLineHeight();
      list.addCircleFilled(x + EssentialsUi.px(4.0F), y + h / 2.0F, EssentialsUi.px(3.5F), state != null ? -10835113 : -8753298);
      ImGui.setCursorScreenPos(x + EssentialsUi.px(14.0F), y);
      ImGui.pushStyleColor(0, -5858406);
      ImGui.textUnformatted(state != null ? "POV recorded" : "Held items and armour only");
      ImGui.popStyleColor();
      ImGui.setItemTooltip(
         EssentialsUi.esc(state != null ? "Inventory, screens and mouse were recorded" : "Only held items and armour are known for this player")
      );
   }

   private static ItemStack recorded(PlayerEntity target, int slot) {
      return InventorySync.recorded(target, slot);
   }

   private static ItemStack display(PlayerEntity target, FakeInventory fake, int slot) {
      ItemStack rec = recorded(target, slot);
      return fake == null ? rec : fake.apply(slot, rec);
   }

   private static void setFake(PlayerEntity target, int slot, ItemStack stack) {
      FakeInventory fake = Fakes.getOrCreate(target.getUuid());
      if (fake.slots[slot] == null) {
         fake.real[slot] = recorded(target, slot).copy();
      }

      fake.slots[slot] = stack;
      Fakes.changed();
   }

   private static void setFake(PlayerEntity target, int slot, ItemStack stack, ItemStack real) {
      FakeInventory fake = Fakes.getOrCreate(target.getUuid());
      fake.slots[slot] = stack;
      fake.real[slot] = real;
      Fakes.changed();
   }

   private static ItemStack realOf(PlayerEntity target, FakeInventory fake, int slot) {
      return fake != null && fake.slots[slot] != null ? fake.real[slot] : recorded(target, slot).copy();
   }

   private static void clearFake(FakeInventory fake, int slot) {
      fake.slots[slot] = null;
      fake.real[slot] = null;
      Fakes.changed();
   }

   private static ItemStack editable(PlayerEntity target, int slot) {
      return display(target, Fakes.get(target.getUuid()), slot).copy();
   }

   private static void fakeItems(PlayerEntity target, PovState state) {
      FakeInventory fake = Fakes.get(target.getUuid());
      boolean enabled = fake == null || fake.enabled;
      if (ImGui.checkbox("Show fake items##enabled", enabled)) {
         Fakes.getOrCreate(target.getUuid()).enabled = !enabled;
         Fakes.changed();
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Hotbar, hands, armour and inventory"));
      float hideWidth = ImGui.calcTextSizeX("Hide real items")
         + ImGui.getFrameHeight()
         + ImGui.getStyle().getItemInnerSpacingX()
         + ImGui.getStyle().getItemSpacingX();
      if (ImGui.getContentRegionAvailX() - ImGui.getItemRectSizeX() > hideWidth) {
         ImGui.sameLine();
      }

      boolean hide = fake != null && fake.hideRecorded;
      if (ImGui.checkbox("Hide real items##hide", hide)) {
         Fakes.getOrCreate(target.getUuid()).hideRecorded = !hide;
         Fakes.changed();
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Other slots look empty"));
      ImGui.spacing();
      grid(target, fake, state);
      hint("Click: edit, drag: move, right click: more");
      ImGui.spacing();
      if (selectedSlot >= 0) {
         slotEditor(target);
      }

      fakeOptions(target);
   }

   private static void grid(PlayerEntity target, FakeInventory fake, PovState state) {
      float ox = ImGui.getCursorScreenPosX();
      float oy = ImGui.getCursorScreenPosY();
      float step = SLOT + GAP;
      int[] armour = new int[]{39, 38, 37, 36};
      String[] armourHints = new String[]{"Head", "Chest", "Legs", "Feet"};

      for (int i = 0; i < 4; i++) {
         slot(target, fake, armour[i], ox, oy + i * step, armourHints[i]);
      }

      slot(target, fake, 40, ox + step + EssentialsUi.px(6.0F), oy + 3.0F * step, "Offhand");
      int held = target.getInventory().getSelectedSlot();
      float bx = ox + step + EssentialsUi.px(6.0F);
      ImDrawList list = ImGui.getWindowDrawList();
      ItemStack heldStack = target.getInventory().getStack(held);
      list.addRectFilled(bx, oy, bx + 3.0F * step - GAP, oy + 3.0F * step - GAP, -13751768, EssentialsUi.px(6.0F));
      ItemIcons.draw(list, heldStack.copyWithCount(1), bx + EssentialsUi.px(12.0F), oy + EssentialsUi.px(8.0F), 3.0F * step - GAP - EssentialsUi.px(24.0F));
      ImGui.setCursorScreenPos(bx + 3.0F * step + EssentialsUi.px(6.0F), oy + EssentialsUi.px(2.0F));
      ImGui.textUnformatted(target.getGameProfile().name());
      ImGui.setCursorScreenPos(bx + 3.0F * step + EssentialsUi.px(6.0F), oy + EssentialsUi.px(2.0F) + ImGui.getTextLineHeightWithSpacing());
      ImGui.pushStyleColor(0, -5858406);
      ImGui.textUnformatted("Holding slot " + (held + 1));
      ImGui.setCursorScreenPos(bx + 3.0F * step + EssentialsUi.px(6.0F), oy + EssentialsUi.px(2.0F) + 2.0F * ImGui.getTextLineHeightWithSpacing());
      ImGui.textUnformatted(heldStack.isEmpty() ? "Empty hand" : clip((heldStack.getCount() > 1 ? heldStack.getCount() + " × " : "") + name(heldStack), 150.0F));
      ImGui.popStyleColor();
      if (state != null && state.hasStats) {
         ImGui.setCursorScreenPos(bx + 3.0F * step + EssentialsUi.px(6.0F), oy + EssentialsUi.px(2.0F) + 3.0F * ImGui.getTextLineHeightWithSpacing());
         ImGui.pushStyleColor(0, -8753298);
         ImGui.textUnformatted("Level " + state.xpLevel + "  ·  Food " + state.food);
         ImGui.popStyleColor();
      }

      float my = oy + 4.0F * step + EssentialsUi.px(8.0F);

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            slot(target, fake, 9 + row * 9 + col, ox + col * step, my + row * step, null);
         }
      }

      float hy = my + 3.0F * step + EssentialsUi.px(6.0F);

      for (int col = 0; col < 9; col++) {
         slot(target, fake, col, ox + col * step, hy, null);
      }

      ImGui.setCursorScreenPos(ox, hy + SLOT + EssentialsUi.px(6.0F));
      ImGui.dummy(GRID, 0.0F);
   }

   private static void slot(PlayerEntity target, FakeInventory fake, int slot, float x, float y, String emptyHint) {
      ImGui.setCursorScreenPos(x, y);
      ImGui.pushID(slot);
      ImGui.invisibleButton("##slot", SLOT, SLOT);
      boolean hovered = ImGui.isItemHovered();
      if (ImGui.isItemClicked(0)) {
         selectedSlot = selectedSlot == slot ? -1 : slot;
      }

      ItemStack shown = display(target, fake, slot);
      if (ImGui.beginDragDropSource()) {
         ImGui.setDragDropPayload("flashbacktextPov_slot", slot, 2);
         ImGui.dummy(SLOT, SLOT);
         ItemIcons.draw(ImGui.getWindowDrawList(), shown, ImGui.getItemRectMinX(), ImGui.getItemRectMinY(), SLOT);
         ImGui.endDragDropSource();
      }

      if (ImGui.beginDragDropTarget()) {
         Integer from = ImGui.acceptDragDropPayload("flashbacktextPov_slot");
         if (from != null && from != slot) {
            ItemStack a = display(target, fake, from).copy();
            ItemStack b = shown.copy();
            ItemStack realA = realOf(target, fake, from);
            ItemStack realB = realOf(target, fake, slot);
            setFake(target, slot, a, realA);
            setFake(target, from, b, realB);
            selectedSlot = slot;
         }

         String itemId = ImGui.acceptDragDropPayload("flashbacktextPov_item");
         if (itemId != null) {
            Item item = Registries.ITEM.get(Identifier.of(itemId));
            setFake(target, slot, new ItemStack(item));
            selectedSlot = slot;
         }

         ImGui.endDragDropTarget();
      }

      if (ImGui.beginPopupContextItem("##slotMenu")) {
         slotMenu(target, slot, shown);
         ImGui.endPopup();
      }

      if (hovered) {
         if (ImGui.isKeyPressed(522) || ImGui.isKeyPressed(523)) {
            setFake(target, slot, ItemStack.EMPTY);
         }

         if (ImGui.getIO().getKeyCtrl() && ImGui.isKeyPressed(548)) {
            clipboard = shown.copy();
         }

         if (ImGui.getIO().getKeyCtrl() && ImGui.isKeyPressed(567) && clipboard != null) {
            setFake(target, slot, clipboard.copy());
         }

         if (!shown.isEmpty() || fake != null && fake.slots[slot] != null) {
            tooltip(shown, fake != null && fake.slots[slot] != null);
         }
      }

      ImDrawList list = ImGui.getWindowDrawList();
      list.addRectFilled(x, y, x + SLOT, y + SLOT, hovered ? -12041665 : -13751768, EssentialsUi.px(4.0F));
      list.addRect(x, y, x + SLOT, y + SLOT, -12633802, EssentialsUi.px(4.0F));
      if (shown.isEmpty() && emptyHint != null) {
         float tw = ImGui.calcTextSizeX(emptyHint.substring(0, 1));
         list.addText(x + (SLOT - tw) / 2.0F, y + (SLOT - ImGui.getTextLineHeight()) / 2.0F, -8753298, emptyHint.substring(0, 1));
      }

      ItemIcons.draw(list, shown, x + 1.0F, y + 1.0F, SLOT - 2.0F);
      if (slot < 9 && slot == target.getInventory().getSelectedSlot()) {
         list.addRect(x - 1.0F, y - 1.0F, x + SLOT + 1.0F, y + SLOT + 1.0F, -570425345, EssentialsUi.px(5.0F), 0, EssentialsUi.px(2.0F));
      }

      if (fake != null && fake.slots[slot] != null) {
         list.addCircleFilled(x + SLOT - EssentialsUi.px(5.0F), y + EssentialsUi.px(5.0F), EssentialsUi.px(3.5F), -560733);
      }

      if (slot == selectedSlot) {
         list.addRect(x - 1.0F, y - 1.0F, x + SLOT + 1.0F, y + SLOT + 1.0F, ImGui.getColorU32(18), EssentialsUi.px(5.0F), 0, EssentialsUi.px(2.5F));
      }

      ImGui.popID();
   }

   private static void slotMenu(PlayerEntity target, int slot, ItemStack shown) {
      ImGui.textDisabled(EssentialsUi.esc(slotName(slot)));
      if (ImGui.menuItem("\ue14b  Make empty")) {
         setFake(target, slot, ItemStack.EMPTY);
      }

      FakeInventory fake = Fakes.get(target.getUuid());
      boolean isFake = fake != null && fake.slots[slot] != null;
      if (ImGui.menuItem("\uf053  Back to real item", "", false, isFake)) {
         clearFake(fake, slot);
      }

      ImGui.separator();
      if (ImGui.menuItem("\ue14d  Copy", "Ctrl+C")) {
         clipboard = shown.copy();
      }

      if (ImGui.menuItem("\ue14f  Paste", "Ctrl+V", false, clipboard != null)) {
         setFake(target, slot, clipboard.copy());
      }

      if (slot < 9) {
         ImGui.separator();
         if (ImGui.menuItem("\ue7fd  Hold this slot")) {
            Fakes.getOrCreate(target.getUuid()).heldSlot = slot;
            Fakes.changed();
         }
      }
   }

   private static void tooltip(ItemStack stack, boolean isFake) {
      ImGui.beginTooltip();
      if (stack.isEmpty()) {
         ImGui.textDisabled(EssentialsUi.esc("Empty"));
      } else {
         MinecraftClient client = MinecraftClient.getInstance();
         List<Text> lines = stack.getTooltip(TooltipContext.create(client.world), client.player, TooltipType.BASIC);

         for (int i = 0; i < lines.size(); i++) {
            String line = Formatting.strip(lines.get(i).getString());
            if (i == 0) {
               ImGui.textUnformatted(line);
            } else {
               ImGui.pushStyleColor(0, -5858406);
               ImGui.textUnformatted(line);
               ImGui.popStyleColor();
            }
         }
      }

      if (isFake) {
         ImGui.pushStyleColor(0, -560733);
         ImGui.textUnformatted("Fake item");
         ImGui.popStyleColor();
      }

      ImGui.endTooltip();
   }

   static String slotName(int slot) {
      if (slot < 9) {
         return "Hotbar " + (slot + 1);
      } else if (slot < 36) {
         return "Inventory " + (slot - 8);
      } else {
         return switch (slot) {
            case 36 -> "Boots";
            case 37 -> "Leggings";
            case 38 -> "Chestplate";
            case 39 -> "Helmet";
            default -> "Offhand";
         };
      }
   }

   private static void slotEditor(PlayerEntity target) {
      int slot = selectedSlot;
      FakeInventory fake = Fakes.get(target.getUuid());
      boolean isFake = fake != null && fake.slots[slot] != null;
      ItemStack shown = display(target, fake, slot);
      ImGui.separator();
      ImGui.alignTextToFramePadding();
      ImGui.textUnformatted(slotName(slot));
      ImGui.sameLine();
      tag(isFake ? "FAKE" : "REAL", isFake ? -560733 : -9542305);
      float buttons = 3.0F * EssentialsUi.px(26.0F) + 2.0F * EssentialsUi.px(4.0F);
      ImGui.sameLine(ImGui.getContentRegionMaxX() - buttons);
      if (iconButton('\ue14b', "empty", "Make empty")) {
         setFake(target, slot, ItemStack.EMPTY);
      }

      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      ImGui.beginDisabled(!isFake);
      if (iconButton('\uf053', "real", "Back to the real item")) {
         clearFake(fake, slot);
      }

      ImGui.endDisabled();
      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      if (iconButton('\ue5cd', "deselect", "Close")) {
         selectedSlot = -1;
      } else {
         ImDrawList list = ImGui.getWindowDrawList();
         float x = ImGui.getCursorScreenPosX();
         float y = ImGui.getCursorScreenPosY();
         list.addRectFilled(x, y, x + EssentialsUi.px(44.0F), y + EssentialsUi.px(44.0F), -13751768, EssentialsUi.px(6.0F));
         ItemIcons.draw(list, shown, x + 4.0F, y + 4.0F, 36.0F);
         ImGui.setCursorScreenPos(x + 52.0F, y + 4.0F);
         ImGui.textUnformatted(shown.isEmpty() ? "Empty" : clip(name(shown), GRID - 60.0F));
         ImGui.setCursorScreenPos(x + 52.0F, y + 4.0F + ImGui.getTextLineHeightWithSpacing());
         ImGui.pushStyleColor(0, -8753298);
         ImGui.textUnformatted(shown.isEmpty() ? "Pick an item below" : Registries.ITEM.getId(shown.getItem()).toString());
         ImGui.popStyleColor();
         ImGui.setCursorScreenPos(x, y + 50.0F);
         ImGui.dummy(0.0F, 0.0F);
         itemPicker(target, slot);
         if (!shown.isEmpty()) {
            itemSettings(target, slot, shown);
         }

         ImGui.separator();
         ImGui.spacing();
      }
   }

   private static void itemPicker(PlayerEntity target, int slot) {
      ImGui.setNextItemWidth(GRID);
      ImGui.inputTextWithHint("##search", "\ue8b6  Search items", search);
      List<Item> items = filteredItems(search.get());
      int columns = 9;
      int rows = (items.size() + columns - 1) / columns;
      float step = SLOT + GAP;
      float height = Math.min(4.5F, (float)Math.max(1, rows)) * step + EssentialsUi.px(4.0F);
      ImGui.beginChild("##picker", GRID + ImGui.getStyle().getScrollbarSize() + EssentialsUi.px(2.0F), height, 0, 0);
      float scroll = ImGui.getScrollY();
      int first = Math.max(0, (int)(scroll / step) - 1);
      int last = Math.min(rows, first + (int)(height / step) + 3);
      ImGui.dummy(GRID, rows * step);
      float ox = ImGui.getWindowPosX() - scroll * 0.0F;
      float oy = ImGui.getWindowPosY() - scroll;
      ImDrawList list = ImGui.getWindowDrawList();

      for (int row = first; row < last; row++) {
         for (int col = 0; col < columns; col++) {
            int i = row * columns + col;
            if (i >= items.size()) {
               break;
            }

            Item item = items.get(i);
            float x = ox + col * step;
            float y = oy + row * step + EssentialsUi.px(2.0F);
            ImGui.setCursorScreenPos(x, y);
            ImGui.pushID(i);
            ImGui.invisibleButton("##pick", SLOT, SLOT);
            boolean hovered = ImGui.isItemHovered();
            ItemStack stack = item.getDefaultStack();
            if (ImGui.isItemClicked(0)) {
               ItemStack old = editable(target, slot);
               int count = old.isEmpty() ? 1 : Math.min(old.getCount(), Math.max(1, stack.getMaxCount()));
               setFake(target, slot, new ItemStack(item, Math.max(1, count)));
            }

            if (ImGui.beginDragDropSource()) {
               ImGui.setDragDropPayload("flashbacktextPov_item", Registries.ITEM.getId(item).toString(), 2);
               ImGui.dummy(SLOT, SLOT);
               ItemIcons.draw(ImGui.getWindowDrawList(), stack, ImGui.getItemRectMinX(), ImGui.getItemRectMinY(), SLOT);
               ImGui.endDragDropSource();
            }

            if (hovered) {
               ImGui.setTooltip(EssentialsUi.esc(Formatting.strip(stack.getName().getString())));
            }

            list.addRectFilled(x, y, x + SLOT, y + SLOT, hovered ? -12041665 : -13751768, EssentialsUi.px(4.0F));
            ItemIcons.draw(list, stack, x + 1.0F, y + 1.0F, SLOT - 2.0F);
            ImGui.popID();
         }
      }

      ImGui.endChild();
      if (items.isEmpty()) {
         hint("No items match.");
      }
   }

   private static List<Item> filteredItems(String query) {
      if (allItems == null) {
         allItems = new ArrayList<>();

         for (Item item : Registries.ITEM) {
            if (item != Items.AIR) {
               allItems.add(item);
            }
         }
      }

      String q = query.trim().toLowerCase(Locale.ROOT);
      if (!q.equals(filteredFor)) {
         filteredFor = q;
         if (q.isEmpty()) {
            filtered = allItems;
         } else {
            filtered = new ArrayList<>();

            for (Item itemx : allItems) {
               String id = Registries.ITEM.getId(itemx).getPath();
               if (id.contains(q.replace(' ', '_')) || itemx.getName().getString().toLowerCase(Locale.ROOT).contains(q)) {
                  filtered.add(itemx);
               }
            }
         }
      }

      return filtered;
   }

   private static void itemSettings(PlayerEntity target, int slot, ItemStack shown) {
      ImGui.spacing();
      label("Count");
      int[] count = new int[]{shown.getCount()};
      ImGui.setNextItemWidth(GRID - LABEL - 3.0F * EssentialsUi.px(34.0F) - EssentialsUi.px(4.0F));
      if (ImGui.sliderInt("##count", count, 1, 99)) {
         setCount(target, slot, count[0]);
      }

      for (int preset : new int[]{1, 16, 64}) {
         ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
         if (ImGui.button(preset + "##c" + preset, EssentialsUi.px(30.0F), 0.0F)) {
            setCount(target, slot, preset);
         }
      }

      label("Name");
      if (nameBufferFor != shown) {
         Text custom = shown.get(DataComponentTypes.CUSTOM_NAME);
         nameBuffer.set(custom == null ? "" : custom.getString().replace('§', '&'));
      }

      ImGui.setNextItemWidth(GRID - LABEL);
      if (ImGui.inputTextWithHint("##name", "Custom name (& colours)", nameBuffer)) {
         ItemStack copy = editable(target, slot);
         String value = nameBuffer.get();
         if (value.isBlank()) {
            copy.remove(DataComponentTypes.CUSTOM_NAME);
         } else {
            copy.set(DataComponentTypes.CUSTOM_NAME, Text.literal(value.replace('&', '§')));
         }

         setFake(target, slot, copy);
         nameBufferFor = Fakes.get(target.getUuid()).slots[slot];
      } else if (nameBufferFor != shown) {
         nameBufferFor = shown;
      }

      ImGui.setCursorPosX(LABEL);
      boolean glint = Boolean.TRUE.equals(shown.get(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE)) || shown.hasGlint();
      if (ImGui.checkbox("\ue65f Enchanted glint", glint)) {
         ItemStack copy = editable(target, slot);
         if (glint) {
            copy.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, false);
         } else {
            copy.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
         }

         setFake(target, slot, copy);
      }

      enchantments(target, slot, shown);
      if (shown.isDamageable()) {
         label("Durability");
         int max = shown.getMaxDamage();
         int[] left = new int[]{max - shown.getDamage()};
         ImGui.setNextItemWidth(GRID - LABEL);
         if (ImGui.sliderInt("##durability", left, 1, max, left[0] + " / " + max)) {
            ItemStack copy = editable(target, slot);
            copy.setDamage(max - left[0]);
            setFake(target, slot, copy);
         }
      }
   }

   private static void setCount(PlayerEntity target, int slot, int count) {
      ItemStack copy = editable(target, slot);
      copy.setCount(Math.max(1, Math.min(99, count)));
      setFake(target, slot, copy);
   }

   private static void enchantments(PlayerEntity target, int slot, ItemStack shown) {
      MinecraftClient client = MinecraftClient.getInstance();
      Registry<Enchantment> registry = client.world.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT);
      ComponentType<ItemEnchantmentsComponent> type = shown.isOf(Items.ENCHANTED_BOOK)
         ? DataComponentTypes.STORED_ENCHANTMENTS
         : DataComponentTypes.ENCHANTMENTS;
      ItemEnchantmentsComponent current = shown.getOrDefault(type, ItemEnchantmentsComponent.DEFAULT);
      label("Enchants");
      ImGui.setNextItemWidth(GRID - LABEL);
      if (ImGui.beginCombo("##addEnchant", current.isEmpty() ? "Add enchantment..." : "Add another...")) {
         List<RegistryEntry<Enchantment>> all = new ArrayList<>(registry.streamEntries().toList());
         all.sort(Comparator.comparing(e -> e.value().description().getString()));

         for (RegistryEntry<Enchantment> entry : all) {
            if (current.getLevel(entry) <= 0) {
               String name = entry.value().description().getString();
               if (ImGui.selectable(name + "##" + entry.getIdAsString())) {
                  ItemStack copy = editable(target, slot);
                  Builder builder = new Builder(copy.getOrDefault(type, ItemEnchantmentsComponent.DEFAULT));
                  builder.set(entry, entry.value().getMaxLevel());
                  copy.set(type, builder.build());
                  setFake(target, slot, copy);
               }
            }
         }

         ImGui.endCombo();
      }

      for (Entry<RegistryEntry<Enchantment>> e : new ArrayList<>(current.getEnchantmentEntries())) {
         RegistryEntry<Enchantment> entryx = e.getKey();
         ImGui.pushID(entryx.getIdAsString());
         ImGui.setCursorPosX(LABEL);
         ImGui.alignTextToFramePadding();
         ImGui.textUnformatted(clip(entryx.value().description().getString(), GRID - LABEL - 120.0F));
         ImGui.sameLine(GRID - EssentialsUi.px(112.0F));
         int[] level = new int[]{e.getIntValue()};
         ImGui.setNextItemWidth(EssentialsUi.px(80.0F));
         if (ImGui.sliderInt("##level", level, 1, Math.max(10, entryx.value().getMaxLevel()), "Level " + level[0])) {
            ItemStack copy = editable(target, slot);
            Builder builder = new Builder(copy.getOrDefault(type, ItemEnchantmentsComponent.DEFAULT));
            builder.set(entryx, level[0]);
            copy.set(type, builder.build());
            setFake(target, slot, copy);
         }

         ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
         if (iconButton('\ue5cd', "remove", "Remove")) {
            ItemStack copy = editable(target, slot);
            Builder builder = new Builder(copy.getOrDefault(type, ItemEnchantmentsComponent.DEFAULT));
            builder.remove(other -> other.equals(entryx));
            copy.set(type, builder.build());
            setFake(target, slot, copy);
         }

         ImGui.popID();
      }
   }

   private static void fakeOptions(PlayerEntity target) {
      FakeInventory fake = Fakes.get(target.getUuid());
      label("Held slot");
      ImGui.setNextItemWidth(GRID - LABEL);
      int held = fake == null ? -1 : fake.heldSlot;
      if (ImGui.beginCombo("##held", HELD[held + 1])) {
         for (int i = -1; i < 9; i++) {
            if (ImGui.selectable(HELD[i + 1], i == held)) {
               Fakes.getOrCreate(target.getUuid()).heldSlot = i;
               Fakes.changed();
            }
         }

         ImGui.endCombo();
      }

      label("Show");
      boolean whole = fake == null || fake.start < 0 && fake.end < 0;
      if (ImGui.radioButton("Whole replay", whole) && !whole) {
         fake.start = fake.end = -1;
         Fakes.changed();
      }

      ImGui.sameLine();
      if (ImGui.radioButton("From / to", !whole) && whole) {
         FakeInventory f = Fakes.getOrCreate(target.getUuid());
         f.start = Fakes.tick();
         f.end = -1;
         Fakes.changed();
      }

      if (!whole) {
         timeRow("From", fake.start, v -> fake.start = v, "From the playhead");
         timeRow("To", fake.end, v -> fake.end = v, "Until the playhead");
      }

      ImGui.setCursorPosX(LABEL);
      if (ImGui.button("\ue14d  Copy real")) {
         FakeInventory f = Fakes.getOrCreate(target.getUuid());

         for (int ix = 0; ix < 41; ix++) {
            f.slots[ix] = recorded(target, ix).copy();
            f.real[ix] = f.slots[ix].copy();
         }

         Fakes.changed();
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Fake every slot, from what's there now"));
      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      ImGui.pushStyleColor(21, 1431262169);
      ImGui.pushStyleColor(22, -11578407);
      if (ImGui.button("\ue872  Clear all") && fake != null) {
         Arrays.fill(fake.slots, null);
         Arrays.fill(fake.real, null);
         fake.heldSlot = -1;
         fake.hideRecorded = false;
         Fakes.changed();
      }

      ImGui.popStyleColor(2);
      label("Presets");
      Map<String, FakeInventory> presets = Fakes.presets();
      ImGui.setNextItemWidth(GRID - LABEL - 2.0F * EssentialsUi.px(30.0F));
      if (ImGui.beginCombo("##preset", chosenPreset == null ? (presets.isEmpty() ? "No presets yet" : "Choose...") : chosenPreset)) {
         for (String name : presets.keySet()) {
            if (ImGui.selectable(name, name.equals(chosenPreset))) {
               chosenPreset = name;
            }
         }

         ImGui.endCombo();
      }

      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      ImGui.beginDisabled(chosenPreset == null || !presets.containsKey(chosenPreset));
      if (iconButton('\ue14f', "loadPreset", "Load into " + target.getGameProfile().name())) {
         FakeInventory preset = presets.get(chosenPreset);
         FakeInventory f = Fakes.getOrCreate(target.getUuid());

         for (int ix = 0; ix < f.slots.length; ix++) {
            f.slots[ix] = preset.slots[ix] == null ? null : preset.slots[ix].copy();
            f.real[ix] = null;
         }

         f.heldSlot = preset.heldSlot;
         f.hideRecorded = preset.hideRecorded;
         Fakes.changed();
      }

      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      if (iconButton('\ue872', "deletePreset", "Delete preset")) {
         Fakes.deletePreset(chosenPreset);
         chosenPreset = null;
      }

      ImGui.endDisabled();
      ImGui.setCursorPosX(LABEL);
      ImGui.setNextItemWidth(GRID - LABEL - EssentialsUi.px(30.0F));
      ImGui.inputTextWithHint("##presetName", "New preset name", presetName);
      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      ImGui.beginDisabled(presetName.get().isBlank() || fake == null);
      if (iconButton('\ue161', "savePreset", "Save as preset")) {
         Fakes.savePreset(presetName.get().trim(), fake);
         chosenPreset = presetName.get().trim();
         presetName.set("");
      }

      ImGui.endDisabled();
      ImGui.spacing();
   }

   private static void timeRow(String name, int value, IntConsumer set, String tooltip) {
      label(name);
      ImGui.pushStyleColor(0, value < 0 ? -8753298 : -1);
      ImGui.textUnformatted(value < 0 ? (name.equals("From") ? "Start" : "End") : time(value));
      ImGui.popStyleColor();
      ImGui.sameLine(LABEL + EssentialsUi.px(90.0F));
      if (iconButton((char)(name.equals("From") ? '\uea77' : '\ue9ba'), "set" + name, tooltip)) {
         set.accept(Fakes.tick());
         Fakes.changed();
      }

      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      if (iconButton('\ue5cd', "clear" + name, "No limit")) {
         set.accept(-1);
         Fakes.changed();
      }
   }

   private static String overlaySummary(PovSettings s) {
      List<String> parts = new ArrayList<>();
      if (s.showScreens) {
         parts.add("Screens");
      }

      if (s.showCursor) {
         parts.add("Cursor");
      }

      if (s.showChat) {
         parts.add("Chat");
      }

      return parts.isEmpty() ? "On" : String.join(" · ", parts);
   }

   private static void overlay(PovSettings s, PovState state) {
      if (checkbox("Show it in this replay", s.showOverlay)) {
         s.showOverlay = !s.showOverlay;
      }

      hint("When spectating someone, exports too");
      ImGui.beginDisabled(!s.showOverlay);
      if (checkbox("Opened screens (chests, inventory, furnaces...)", s.showScreens)) {
         s.showScreens = !s.showScreens;
      }

      if (checkbox("Mouse cursor", s.showCursor)) {
         s.showCursor = !s.showCursor;
      }

      EditorState editor = EditorStateManager.getCurrent();
      if (editor != null && checkbox("Hotbar, health and hunger", editor.replayVisuals.showHotbar)) {
         editor.replayVisuals.showHotbar = !editor.replayVisuals.showHotbar;
      }

      if (checkbox("Chat typing", s.showChat)) {
         s.showChat = !s.showChat;
      }

      if (checkbox("Always show their inventory", s.alwaysInventory)) {
         s.alwaysInventory = !s.alwaysInventory;
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Even when they didn't open it"));
      ImGui.spacing();
      ImGui.beginDisabled(!s.showCursor);
      label("Cursor");

      for (int i = 0; i < PovSettings.CURSOR_STYLES.length; i++) {
         if (i > 0) {
            ImGui.sameLine(0.0F, EssentialsUi.px(2.0F));
         }

         if (segment(PovSettings.CURSOR_STYLES[i], s.cursorStyle == i, 78.0F)) {
            s.cursorStyle = i;
            PovSettings.changed();
         }
      }

      ImGui.endDisabled();
      ImGui.beginDisabled(!s.showCursor);
      label("Cursor size");
      float[] size = new float[]{s.cursorSize};
      ImGui.setNextItemWidth(GRID - LABEL);
      if (ImGui.sliderFloat("##cursorSize", size, 0.5F, 3.0F, "%.1fx")) {
         s.cursorSize = size[0];
         PovSettings.changed();
      }

      ImGui.setCursorPosX(LABEL);
      if (ImGui.checkbox("Smooth cursor", s.smoothCursor)) {
         s.smoothCursor = !s.smoothCursor;
         PovSettings.changed();
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Glide instead of jump"));
      ImGui.endDisabled();
      label("Dim behind");
      float[] dim = new float[]{s.backgroundDim * 100.0F};
      ImGui.setNextItemWidth(GRID - LABEL);
      if (ImGui.sliderFloat("##dim", dim, 0.0F, 100.0F, "%.0f%%")) {
         s.backgroundDim = dim[0] / 100.0F;
         PovSettings.changed();
      }

      label("Screen size");

      for (int i = 0; i < PovSettings.SIZES.length; i++) {
         if (i > 0) {
            ImGui.sameLine(0.0F, EssentialsUi.px(2.0F));
         }

         if (segment(PovSettings.SIZES[i], s.size == i, 46.0F)) {
            s.size = i;
            PovSettings.changed();
         }
      }

      ImGui.endDisabled();
      if (state == null) {
         ImGui.spacing();
         hint("Only recorded for the replay's recorder");
      }

      ImGui.spacing();
   }

   private static void recording(PovSettings s) {
      hint("For your next recordings only");
      ImGui.spacing();
      if (checkbox("Save inventory, chests and other screens", s.recordPov)) {
         s.recordPov = !s.recordPov;
      }

      ImGui.beginDisabled(!s.recordPov);
      if (checkbox("Save mouse movement", s.recordMouse)) {
         s.recordMouse = !s.recordMouse;
      }

      if (checkbox("Save chat typing", s.recordChat)) {
         s.recordChat = !s.recordChat;
      }

      ImGui.endDisabled();
      hint("Replays still open without this mod");
      ImGui.spacing();
   }

   private static boolean section(String title, boolean openByDefault, boolean isNew, String summary) {
      return EssentialsUi.section("pov" + title, title, openByDefault, isNew, summary);
   }

   private static void tag(String text, int colour) {
      ImDrawList list = ImGui.getWindowDrawList();
      float x = ImGui.getCursorScreenPosX();
      float y = ImGui.getCursorScreenPosY() + ImGui.getStyle().getFramePaddingY();
      float w = ImGui.calcTextSizeX(text) + EssentialsUi.px(8.0F);
      list.addRectFilled(x, y, x + w, y + ImGui.getTextLineHeight(), colour, EssentialsUi.px(3.0F));
      list.addText(x + EssentialsUi.px(4.0F), y, -1, text);
      ImGui.dummy(w, ImGui.getFrameHeight());
   }

   private static boolean checkbox(String text, boolean value) {
      boolean clicked = ImGui.checkbox(text, value);
      if (clicked) {
         PovSettings.changed();
      }

      return clicked;
   }

   private static boolean segment(String text, boolean on, float width) {
      if (!on) {
         ImGui.pushStyleColor(21, -12766157);
      }

      boolean clicked = ImGui.button(text + "##seg" + text, width, 0.0F);
      if (!on) {
         ImGui.popStyleColor();
      }

      return clicked;
   }

   private static void label(String text) {
      ImGui.alignTextToFramePadding();
      ImGui.pushStyleColor(0, -5858406);
      ImGui.textUnformatted(text);
      ImGui.popStyleColor();
      ImGui.sameLine(LABEL);
   }

   private static void hint(String text) {
      ImGui.pushStyleColor(0, -8753298);
      ImGui.pushTextWrapPos(0.0F);
      ImGui.textWrapped(EssentialsUi.esc(text));
      ImGui.popTextWrapPos();
      ImGui.popStyleColor();
   }

   private static boolean iconButton(char icon, String id, String tooltip) {
      boolean clicked = ImGui.button(icon + "##" + id, EssentialsUi.px(26.0F), 0.0F);
      ImGui.setItemTooltip(EssentialsUi.esc(tooltip));
      return clicked;
   }

   private static String name(ItemStack stack) {
      return Formatting.strip(stack.getName().getString());
   }

   private static String clip(String text, float width) {
      if (ImGui.calcTextSizeX(text) <= width) {
         return text;
      } else {
         String s = text;

         while (s.length() > 1 && ImGui.calcTextSizeX(s + "...") > width) {
            s = s.substring(0, s.length() - 1);
         }

         return s + "...";
      }
   }

   static String time(int ticks) {
      int seconds = ticks / 20;
      return String.format(Locale.ROOT, "%02d:%02d.%02d", seconds / 60, seconds % 60, ticks % 20 * 5);
   }
}
