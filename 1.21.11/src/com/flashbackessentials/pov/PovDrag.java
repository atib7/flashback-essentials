package com.flashbackessentials.pov;

import it.unimi.dsi.fastutil.ints.IntArrayList;

public final class PovDrag {
   public static final float END = -100.0F;

   private PovDrag() {
   }

   public static float start(int type) {
      return -1 - type;
   }

   public static int apply(int type, IntArrayList slots, float code) {
      if (code == -100.0F) {
         slots.clear();
         return -1;
      } else if (code < 0.0F) {
         slots.clear();
         return Math.max(0, Math.min(2, Math.round(-1.0F - code)));
      } else {
         int slot = Math.round(code);
         if (type >= 0 && !slots.contains(slot)) {
            slots.add(slot);
         }

         return type;
      }
   }

   public static int applyAll(int type, IntArrayList slots, float[] events) {
      for (int i = 0; i + 1 < events.length; i += 2) {
         type = apply(type, slots, events[i + 1]);
      }

      return type;
   }
}
