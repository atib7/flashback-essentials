package com.flashbackessentials.pov;

import com.flashbackessentials.mixin.PovBookEditScreenAccessor;
import com.flashbackessentials.mixin.PovBookSignScreenAccessor;
import com.flashbackessentials.mixin.PovEditBoxAccessor;
import com.flashbackessentials.mixin.PovMultiLineEditBoxAccessor;
import com.flashbackessentials.mixin.PovMultilineTextFieldAccessor;
import com.flashbackessentials.mixin.PovSignEditScreenAccessor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.AbstractSignBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.HangingSignBlock;
import net.minecraft.block.WallHangingSignBlock;
import net.minecraft.block.entity.HangingSignBlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.EditBox;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.AbstractSignEditScreen;
import net.minecraft.client.gui.screen.ingame.BookEditScreen;
import net.minecraft.client.gui.screen.ingame.BookScreen;
import net.minecraft.client.gui.screen.ingame.BookSigningScreen;
import net.minecraft.client.gui.screen.ingame.HangingSignEditScreen;
import net.minecraft.client.gui.screen.ingame.SignEditScreen;
import net.minecraft.client.gui.screen.ingame.BookScreen.Contents;
import net.minecraft.client.gui.widget.EditBoxWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.SelectionManager;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.component.type.WritableBookContentComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.storage.NbtReadView;
import net.minecraft.util.ErrorReporter;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

final class PageView {
   final int kind;
   final int serial;
   final PlayerEntity target;
   final Screen screen;
   int width = -1;
   int height = -1;
   private int shownPage = -1;
   private boolean shownOnce;

   private PageView(int kind, int serial, PlayerEntity target, Screen screen) {
      this.kind = kind;
      this.serial = serial;
      this.target = target;
      this.screen = screen;
   }

   static PageView create(PovPage page, PlayerEntity target, PlayerEntity puppet) {
      Screen screen = (Screen)(switch (page.kind) {
         case 0 -> sign(page);
         case 1 -> {
            BookEditScreen book = new BookEditScreen(puppet, new ItemStack(Items.WRITABLE_BOOK), Hand.MAIN_HAND, WritableBookContentComponent.DEFAULT);
            yield page.signing ? new BookSigningScreen(book, puppet, Hand.MAIN_HAND, new ArrayList<>(page.texts)) : book;
         }
         default -> new BookScreen(new Contents(List.copyOf(page.bookPages)));
      });
      return new PageView(page.kind, page.serial, target, screen);
   }

   private static Screen sign(PovPage page) {
      Identifier id = Identifier.tryParse(page.block);
      Block block = id == null ? Blocks.OAK_SIGN : Registries.BLOCK.get(id);
      if (!(block instanceof AbstractSignBlock)) {
         block = Blocks.OAK_SIGN;
      }

      BlockState state = block.getDefaultState();
      boolean hanging = block instanceof HangingSignBlock || block instanceof WallHangingSignBlock;
      SignBlockEntity copy = (SignBlockEntity)(hanging ? new HangingSignBlockEntity(page.pos, state) : new SignBlockEntity(page.pos, state));
      ClientWorld level = MinecraftClient.getInstance().world;
      if (level != null && level.getBlockEntity(page.pos) instanceof SignBlockEntity live) {
         try {
            copy.read(NbtReadView.create(ErrorReporter.EMPTY, level.getRegistryManager(), live.createNbt(level.getRegistryManager())));
         } catch (Throwable var9) {
         }
      }

      return (Screen)(hanging ? new HangingSignEditScreen(copy, page.front, false) : new SignEditScreen(copy, page.front, false));
   }

   void layout(int w, int h) {
      if (w != this.width || h != this.height) {
         MinecraftClient client = MinecraftClient.getInstance();
         PovOverlay.building = true;

         try {
            if (this.width < 0) {
               this.screen.init(w, h);
            } else {
               this.screen.resize(w, h);
            }
         } finally {
            PovOverlay.building = false;
         }

         this.width = w;
         this.height = h;
         this.shownPage = -1;
         this.shownOnce = false;
      }
   }

   void show(PovPage page, int tick) {
      if (this.screen instanceof AbstractSignEditScreen) {
         PovSignEditScreenAccessor a = (PovSignEditScreenAccessor)this.screen;
         String[] lines = a.flashbackessentials$messages();

         for (int i = 0; i < lines.length; i++) {
            lines[i] = i < page.texts.size() ? page.texts.get(i) : "";
         }

         a.flashbackessentials$setLine(Math.max(0, Math.min(lines.length - 1, page.current)));
         a.flashbackessentials$setFrame(tick);
         select(a.flashbackessentials$field(), page);
      } else if (this.screen instanceof BookEditScreen) {
         PovBookEditScreenAccessor a = (PovBookEditScreenAccessor)this.screen;
         List<String> pages = a.flashbackessentials$pages();
         int current = Math.max(0, Math.min(Math.max(1, page.texts.size()) - 1, page.current));
         if (!pages.equals(page.texts) || a.flashbackessentials$page() != current || !this.shownOnce) {
            pages.clear();
            pages.addAll(page.texts);
            if (pages.isEmpty()) {
               pages.add("");
            }

            a.flashbackessentials$setPage(current);
            a.flashbackessentials$updatePage();
            this.shownOnce = true;
         }

         EditBoxWidget box = a.flashbackessentials$pageBox();
         if (box != null) {
            EditBox field = ((PovMultiLineEditBoxAccessor)box).flashbackessentials$field();
            int length = field.getText().length();
            ((PovMultilineTextFieldAccessor)field).flashbackessentials$setCursor(Math.max(0, Math.min(length, page.cursor)));
            ((PovMultilineTextFieldAccessor)field).flashbackessentials$setSelectCursor(Math.max(0, Math.min(length, page.selection)));
            box.setFocused(true);
            ((PovMultiLineEditBoxAccessor)box).flashbackessentials$setFocusedTime(blinkFrom(tick));
         }

         a.flashbackessentials$updateButtons();
      } else if (this.screen instanceof BookSigningScreen signing) {
         TextFieldWidget title = ((PovBookSignScreenAccessor)signing).flashbackessentials$titleBox();
         if (title != null) {
            if (!title.getText().equals(page.title)) {
               title.setText(page.title);
            }

            title.setSelectionStart(page.cursor);
            title.setSelectionEnd(page.selection);
            title.setFocused(true);
            ((PovEditBoxAccessor)title).flashbackessentials$setFocusedTime(blinkFrom(tick));
         }
      } else if (this.screen instanceof BookScreen view && page.current != this.shownPage && this.width >= 0) {
         view.setPage(page.current);
         this.shownPage = page.current;
      }
   }

   private static long blinkFrom(int tick) {
      return Util.getMeasuringTimeMs() - tick * 50L;
   }

   boolean fits(PovPage page) {
      return this.kind == page.kind && (this.kind != 1 || this.screen instanceof BookSigningScreen == page.signing);
   }

   private static void select(SelectionManager field, PovPage page) {
      if (field != null) {
         field.setSelection(page.cursor, page.selection);
      }
   }

   boolean owns(Screen other) {
      return other == this.screen;
   }

   int left() {
      return this.width / 2;
   }

   int top() {
      return 0;
   }

   float mouseY(PovPage page, float y) {
      if (this.kind == 0 && page.height > 0 && page.height != this.height) {
         float shift = this.height / 4 - page.height / 4;
         float from = 160.0F;
         float to = page.height / 4 + 124;
         float k = to <= from ? (y >= to ? 1 : 0) : Math.max(0.0F, Math.min(1.0F, (y - from) / (to - from)));
         return y + k * shift;
      } else {
         return y;
      }
   }
}
