package com.flashbackessentials.pov;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;

public final class PovMore {
   static final int VERSION = 1;
   private static final int PAGE_OPEN = 1;
   private static final int PAGE_STATE = 2;
   private static final int PAGE_CLOSE = 4;
   private static final int CREATIVE = 8;
   private static final int CREATIVE_TABS = 16;
   private static final int CREATIVE_GRID = 32;
   public UUID player;
   public PovPage page;
   public boolean pageClose;
   public boolean pageState;
   public int current;
   public int cursor;
   public int selection;
   public int textCount;
   public boolean signing;
   public String title = "";
   public final IntArrayList textIndexes = new IntArrayList();
   public final List<String> texts = new ArrayList<>();
   public boolean creative;
   public String tab = "";
   public float scroll;
   public boolean canScroll;
   public String search;
   public List<String> tabs;
   public final IntArrayList gridSlots = new IntArrayList();
   public final List<ItemStack> gridStacks = new ArrayList<>();

   public boolean isEmpty() {
      return this.page == null && !this.pageClose && !this.pageState && !this.creative && this.tabs == null && this.gridSlots.isEmpty();
   }

   public void write(RegistryByteBuf buf) {
      buf.writeVarInt(1);
      buf.writeUuid(this.player);
      int flags = (this.page != null ? 1 : 0)
         | (this.pageState ? 2 : 0)
         | (this.pageClose ? 4 : 0)
         | (this.creative ? 8 : 0)
         | (this.tabs != null ? 16 : 0)
         | (!this.gridSlots.isEmpty() ? 32 : 0);
      buf.writeVarInt(flags);
      if ((flags & 1) != 0) {
         this.page.write(buf);
      }

      if ((flags & 2) != 0) {
         buf.writeVarInt(this.current);
         buf.writeVarInt(this.cursor);
         buf.writeVarInt(this.selection);
         buf.writeBoolean(this.signing);
         buf.writeString(this.title);
         buf.writeVarInt(this.textCount);
         buf.writeVarInt(this.textIndexes.size());

         for (int i = 0; i < this.textIndexes.size(); i++) {
            buf.writeVarInt(this.textIndexes.getInt(i));
            buf.writeString(this.texts.get(i), 4096);
         }
      }

      if ((flags & 8) != 0) {
         buf.writeString(this.tab);
         buf.writeFloat(this.scroll);
         buf.writeBoolean(this.canScroll);
         buf.writeBoolean(this.search != null);
         if (this.search != null) {
            buf.writeString(this.search);
         }
      }

      if ((flags & 16) != 0) {
         buf.writeVarInt(this.tabs.size());
         this.tabs.forEach(buf::writeString);
      }

      if ((flags & 32) != 0) {
         buf.writeVarInt(this.gridSlots.size());

         for (int i = 0; i < this.gridSlots.size(); i++) {
            buf.writeVarInt(this.gridSlots.getInt(i));
            ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, this.gridStacks.get(i));
         }
      }
   }

   public static PovMore read(RegistryByteBuf buf) {
      int version = buf.readVarInt();
      if (version > 1) {
         buf.skipBytes(buf.readableBytes());
         return null;
      } else {
         PovMore m = new PovMore();
         m.player = buf.readUuid();
         int flags = buf.readVarInt();
         if ((flags & 1) != 0) {
            m.page = PovPage.read(buf);
         }

         if ((flags & 2) != 0) {
            m.pageState = true;
            m.current = buf.readVarInt();
            m.cursor = buf.readVarInt();
            m.selection = buf.readVarInt();
            m.signing = buf.readBoolean();
            m.title = buf.readString();
            m.textCount = Math.min(buf.readVarInt(), 1024);
            int n = Math.min(buf.readVarInt(), 1024);

            for (int i = 0; i < n; i++) {
               m.textIndexes.add(buf.readVarInt());
               m.texts.add(buf.readString(4096));
            }
         }

         m.pageClose = (flags & 4) != 0;
         if ((flags & 8) != 0) {
            m.creative = true;
            m.tab = buf.readString();
            m.scroll = buf.readFloat();
            m.canScroll = buf.readBoolean();
            m.search = buf.readBoolean() ? buf.readString() : null;
         }

         if ((flags & 16) != 0) {
            int n = Math.min(buf.readVarInt(), 256);
            m.tabs = new ArrayList<>(n);

            for (int i = 0; i < n; i++) {
               m.tabs.add(buf.readString());
            }
         }

         if ((flags & 32) != 0) {
            int n = Math.min(buf.readVarInt(), 45);

            for (int i = 0; i < n; i++) {
               m.gridSlots.add(buf.readVarInt());
               m.gridStacks.add(ItemStack.OPTIONAL_PACKET_CODEC.decode(buf));
            }
         }

         return m;
      }
   }

   public void applyTo(PovState state) {
      if (this.pageClose) {
         state.page = null;
      }

      if (this.page != null) {
         if (state.page == null || state.page.serial != this.page.serial) {
            state.prevTime = Float.NaN;
         }

         state.page = this.page.copy();
      } else if (this.pageState && state.page != null) {
         PovPage p = state.page;
         p.current = this.current;
         p.cursor = this.cursor;
         p.selection = this.selection;
         p.signing = this.signing;
         p.title = this.title;

         while (p.texts.size() < this.textCount) {
            p.texts.add("");
         }

         while (p.texts.size() > this.textCount) {
            p.texts.remove(p.texts.size() - 1);
         }

         for (int i = 0; i < this.textIndexes.size(); i++) {
            int index = this.textIndexes.getInt(i);
            if (index >= 0 && index < p.texts.size()) {
               p.texts.set(index, this.texts.get(i));
            }
         }
      }

      PovState.Screen screen = state.screen;
      if (screen != null && "creative".equals(screen.kind) && (this.creative || this.tabs != null || !this.gridSlots.isEmpty())) {
         if (screen.creative == null || this.tabs != null) {
            screen.creative = new PovCreative();
         }

         PovCreative c = screen.creative;
         if (this.creative) {
            c.tab = this.tab;
            c.scroll = this.scroll;
            c.canScroll = this.canScroll;
            c.search = this.search;
         }

         if (this.tabs != null) {
            c.tabs.addAll(this.tabs);
         }

         for (int ix = 0; ix < this.gridSlots.size(); ix++) {
            int slot = this.gridSlots.getInt(ix);
            if (slot >= 0 && slot < 45) {
               c.grid[slot] = this.gridStacks.get(ix);
            }
         }
      }
   }
}
