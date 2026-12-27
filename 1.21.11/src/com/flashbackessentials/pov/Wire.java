package com.flashbackessentials.pov;

import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;

final class Wire {
   private Wire() {
   }

   static void writeStacks(RegistryByteBuf buf, ItemStack[] stacks) {
      buf.writeVarInt(stacks.length);

      for (ItemStack stack : stacks) {
         ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, stack);
      }
   }

   static ItemStack[] readStacks(RegistryByteBuf buf) {
      int n = buf.readVarInt();
      if (n >= 0 && n <= 4096) {
         ItemStack[] stacks = new ItemStack[n];

         for (int i = 0; i < n; i++) {
            stacks[i] = ItemStack.OPTIONAL_PACKET_CODEC.decode(buf);
         }

         return stacks;
      } else {
         throw new IllegalStateException("Bad slot count " + n);
      }
   }

   static void writeFloats(RegistryByteBuf buf, float[] values) {
      buf.writeVarInt(values.length);

      for (float v : values) {
         buf.writeFloat(v);
      }
   }

   static float[] readFloats(RegistryByteBuf buf) {
      int n = buf.readVarInt();
      if (n < 0 || n > 65536) {
         throw new IllegalStateException("Bad float count " + n);
      } else if (n == 0) {
         return PovState.NONE;
      } else {
         float[] values = new float[n];

         for (int i = 0; i < n; i++) {
            values[i] = buf.readFloat();
         }

         return values;
      }
   }
}
