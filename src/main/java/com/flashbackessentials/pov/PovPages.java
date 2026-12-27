package com.flashbackessentials.pov;

import com.flashbackessentials.mixin.PovBookEditScreenAccessor;
import com.flashbackessentials.mixin.PovBookSignScreenAccessor;
import com.flashbackessentials.mixin.PovBookViewScreenAccessor;
import com.flashbackessentials.mixin.PovCreativeScreenAccessor;
import com.flashbackessentials.mixin.PovEditBoxAccessor;
import com.flashbackessentials.mixin.PovMultiLineEditBoxAccessor;
import com.flashbackessentials.mixin.PovMultilineTextFieldAccessor;
import com.flashbackessentials.mixin.PovSignEditScreenAccessor;
import java.util.List;
import net.fabricmc.fabric.api.client.itemgroup.v1.FabricCreativeInventoryScreen;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.client.gui.EditBox;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.AbstractSignEditScreen;
import net.minecraft.client.gui.screen.ingame.BookEditScreen;
import net.minecraft.client.gui.screen.ingame.BookScreen;
import net.minecraft.client.gui.screen.ingame.BookSigningScreen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.BookScreen.Contents;
import net.minecraft.client.gui.widget.EditBoxWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.SelectionManager;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemGroup.Type;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

final class PovPages {
   private PovPages() {
   }

   static boolean isPage(Screen screen) {
      return screen instanceof AbstractSignEditScreen
         || screen instanceof BookEditScreen
         || screen instanceof BookSigningScreen
         || screen instanceof BookScreen;
   }

   static PovPage capture(Screen screen) {
      if (screen instanceof AbstractSignEditScreen sign) {
         PovSignEditScreenAccessor a = (PovSignEditScreenAccessor)sign;
         PovPage p = new PovPage();
         p.kind = 0;
         SignBlockEntity entity = a.flashbackessentials$sign();
         p.pos = entity.getPos();
         Identifier block = Registries.BLOCK.getId(entity.getCachedState().getBlock());
         p.block = block == null ? "" : block.toString();
         p.front = a.flashbackessentials$front();

         for (String line : a.flashbackessentials$messages()) {
            p.texts.add(line == null ? "" : line);
         }

         p.current = a.flashbackessentials$line();
         p.height = sign.height;
         cursor(p, a.flashbackessentials$field());
         return p;
      } else if (screen instanceof BookEditScreen book) {
         PovBookEditScreenAccessor a = (PovBookEditScreenAccessor)book;
         PovPage p = new PovPage();
         p.kind = 1;
         p.texts.addAll(a.flashbackessentials$pages());
         p.current = a.flashbackessentials$page();
         EditBoxWidget box = a.flashbackessentials$pageBox();
         if (box != null) {
            EditBox field = ((PovMultiLineEditBoxAccessor)box).flashbackessentials$field();
            p.cursor = field.getCursor();
            p.selection = ((PovMultilineTextFieldAccessor)field).flashbackessentials$selectCursor();
         }

         return p;
      } else if (screen instanceof BookSigningScreen signing) {
         PovBookSignScreenAccessor a = (PovBookSignScreenAccessor)signing;
         PovPage p = new PovPage();
         p.kind = 1;
         p.texts.addAll(a.flashbackessentials$pages());
         p.current = a.flashbackessentials$book() == null ? 0 : ((PovBookEditScreenAccessor)a.flashbackessentials$book()).flashbackessentials$page();
         p.signing = true;
         TextFieldWidget title = a.flashbackessentials$titleBox();
         if (title != null) {
            p.title = title.getText();
            p.cursor = title.getCursor();
            p.selection = ((PovEditBoxAccessor)title).flashbackessentials$highlightPos();
         }

         return p;
      } else if (screen instanceof BookScreen view) {
         PovBookViewScreenAccessor a = (PovBookViewScreenAccessor)view;
         PovPage p = new PovPage();
         p.kind = 2;
         Contents book = a.flashbackessentials$book();
         if (book != null) {
            p.bookPages.addAll(book.pages());
         }

         p.current = a.flashbackessentials$page();
         return p;
      } else {
         return null;
      }
   }

   private static void cursor(PovPage p, SelectionManager field) {
      if (field != null) {
         p.cursor = field.getSelectionStart();
         p.selection = field.getSelectionEnd();
      }
   }

   static void diff(PovMore more, PovPage last, PovPage now) {
      boolean changed = last.current != now.current
         || last.cursor != now.cursor
         || last.selection != now.selection
         || last.signing != now.signing
         || !last.title.equals(now.title)
         || last.texts.size() != now.texts.size();

      for (int i = 0; i < now.texts.size(); i++) {
         if (i >= last.texts.size() || !last.texts.get(i).equals(now.texts.get(i))) {
            more.textIndexes.add(i);
            more.texts.add(now.texts.get(i));
            changed = true;
         }
      }

      if (changed) {
         more.pageState = true;
         more.current = now.current;
         more.cursor = now.cursor;
         more.selection = now.selection;
         more.signing = now.signing;
         more.title = now.title;
         more.textCount = now.texts.size();
      }
   }

   static PovCreative creative(CreativeInventoryScreen screen) {
      PovCreative c = new PovCreative();
      ItemGroup tab = PovCreativeScreenAccessor.flashbackessentials$tab();
      c.tab = key(tab);

      for (ItemGroup shown : shownTabs(screen)) {
         c.tabs.add(key(shown));
      }

      PovCreativeScreenAccessor a = (PovCreativeScreenAccessor)screen;
      c.scroll = a.flashbackessentials$scroll();
      c.canScroll = screen.getScreenHandler().shouldShowScrollbar();
      if (tab.getType() == Type.SEARCH && a.flashbackessentials$searchBox() != null) {
         c.search = a.flashbackessentials$searchBox().getText();
      }

      if (tab.getType() != Type.INVENTORY) {
         for (int i = 0; i < 45 && i < screen.getScreenHandler().slots.size(); i++) {
            c.grid[i] = screen.getScreenHandler().slots.get(i).getStack().copy();
         }
      }

      return c;
   }

   private static List<ItemGroup> shownTabs(CreativeInventoryScreen screen) {
      try {
         if (screen instanceof FabricCreativeInventoryScreen pages && pages.hasAdditionalPages()) {
            return pages.getItemGroupsOnPage(pages.getCurrentPage());
         }
      } catch (Throwable var3) {
      }

      return ItemGroups.getGroupsToDisplay();
   }

   static String key(ItemGroup tab) {
      Identifier id = Registries.ITEM_GROUP.getId(tab);
      return id == null ? "" : id.toString();
   }

   static ItemGroup tab(String key) {
      Identifier id = Identifier.tryParse(key);
      return id == null ? null : Registries.ITEM_GROUP.get(id);
   }
}
