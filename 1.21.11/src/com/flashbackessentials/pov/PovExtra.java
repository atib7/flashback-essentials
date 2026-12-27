package com.flashbackessentials.pov;

import java.util.UUID;
import net.minecraft.network.RegistryByteBuf;

public final class PovExtra {
   static final int VERSION = 1;
   private static final int TEXT = 1;
   private static final int DRAG_BASE = 2;
   private static final int DRAG_EVENTS = 4;
   public UUID player;
   public String text;
   public boolean hasDragBase;
   public int dragType = -1;
   public int[] dragSlots = new int[0];
   public float[] dragEvents;

   public boolean isEmpty() {
      return this.text == null && !this.hasDragBase && this.dragEvents == null;
   }

   public void write(RegistryByteBuf buf) {
      buf.writeVarInt(1);
      buf.writeUuid(this.player);
      int flags = (this.text != null ? 1 : 0) | (this.hasDragBase ? 2 : 0) | (this.dragEvents != null ? 4 : 0);
      buf.writeVarInt(flags);
      if ((flags & 1) != 0) {
         buf.writeString(this.text);
      }

      if ((flags & 2) != 0) {
         buf.writeVarInt(this.dragType + 1);
         buf.writeIntArray(this.dragSlots);
      }

      if ((flags & 4) != 0) {
         Wire.writeFloats(buf, this.dragEvents);
      }
   }

   public static PovExtra read(RegistryByteBuf buf) {
      int version = buf.readVarInt();
      if (version > 1) {
         buf.skipBytes(buf.readableBytes());
         return null;
      } else {
         PovExtra e = new PovExtra();
         e.player = buf.readUuid();
         int flags = buf.readVarInt();
         if ((flags & 1) != 0) {
            e.text = buf.readString();
         }

         if ((flags & 2) != 0) {
            e.hasDragBase = true;
            e.dragType = buf.readVarInt() - 1;
            e.dragSlots = buf.readIntArray(4096);
         }

         if ((flags & 4) != 0) {
            e.dragEvents = Wire.readFloats(buf);
         }

         return e;
      }
   }

   public void applyTo(PovState state) {
      if (this.text != null && state.screen != null) {
         state.screen.text = this.text;
      }

      if (this.hasDragBase) {
         state.dragType = this.dragType;
         state.dragSlots = (int[])this.dragSlots.clone();
      }

      if (this.dragEvents != null) {
         state.drag = this.dragEvents;
      }
   }
}
