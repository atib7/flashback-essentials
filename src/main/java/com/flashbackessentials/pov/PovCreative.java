package com.flashbackessentials.pov;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;

public final class PovCreative {
   public static final int GRID = 45;
   public String tab = "";
   public final List<String> tabs = new ArrayList<>();
   public float scroll;
   public boolean canScroll;
   public String search;
   public ItemStack[] grid = PovState.filled(45);

   public PovCreative copy() {
      PovCreative c = new PovCreative();
      c.tab = this.tab;
      c.tabs.addAll(this.tabs);
      c.scroll = this.scroll;
      c.canScroll = this.canScroll;
      c.search = this.search;
      c.grid = (ItemStack[])this.grid.clone();
      return c;
   }

   public void write(RegistryByteBuf buf) {
      buf.writeString(this.tab);
      buf.writeVarInt(this.tabs.size());
      this.tabs.forEach(buf::writeString);
      buf.writeFloat(this.scroll);
      buf.writeBoolean(this.canScroll);
      buf.writeBoolean(this.search != null);
      if (this.search != null) {
         buf.writeString(this.search);
      }

      Wire.writeStacks(buf, this.grid);
   }

   public static PovCreative read(RegistryByteBuf buf) {
      PovCreative c = new PovCreative();
      c.tab = buf.readString();
      int tabs = Math.min(buf.readVarInt(), 256);

      for (int i = 0; i < tabs; i++) {
         c.tabs.add(buf.readString());
      }

      c.scroll = buf.readFloat();
      c.canScroll = buf.readBoolean();
      c.search = buf.readBoolean() ? buf.readString() : null;
      ItemStack[] grid = Wire.readStacks(buf);
      c.grid = grid.length == 45 ? grid : Arrays.copyOf(grid, 45);

      for (int i = 0; i < 45; i++) {
         if (c.grid[i] == null) {
            c.grid[i] = ItemStack.EMPTY;
         }
      }

      return c;
   }
}
