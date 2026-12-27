package com.flashbackessentials.pov;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;

public final class PovClient {
   private static final Map<UUID, PovClient.Entry> ENTRIES = new HashMap<>();
   private static ClientWorld world;

   private PovClient() {
   }

   public static void accept(PovState state) {
      checkWorld();
      PovClient.Entry entry = ENTRIES.computeIfAbsent(state.player, u -> new PovClient.Entry());
      boolean newTick = entry.state == null || entry.state.tickSerial != state.tickSerial;
      entry.state = state;
      int screen = state.screen != null ? state.screen.serial : (state.page != null ? state.page.serial : -1);
      boolean restart = screen != entry.lastScreen || state.tick < entry.lastTick || state.tick > entry.lastTick + 20;
      if (restart) {
         entry.trail.clear();
         entry.dragTrail.clear();
         entry.dragBaseType = state.dragType;
         entry.dragBaseSlots.clear();
         entry.dragBaseSlots.addElements(0, state.dragSlots);
      }

      entry.lastScreen = screen;
      if (restart || newTick) {
         for (int i = 0; i + 1 < state.drag.length; i += 2) {
            entry.dragTrail.add(state.tick + state.drag[i]);
            entry.dragTrail.add(state.drag[i + 1]);
         }

         int drop;
         for (drop = 0; drop + 1 < entry.dragTrail.size() && entry.dragTrail.getFloat(drop) < state.tick - 4; drop += 2) {
            entry.dragBaseType = PovDrag.apply(entry.dragBaseType, entry.dragBaseSlots, entry.dragTrail.getFloat(drop + 1));
         }

         if (drop > 0) {
            entry.dragTrail.removeElements(0, drop);
         }
      }

      if (newTick) {
         for (int i = 0; i + 2 < state.mouse.length; i += 3) {
            entry.trail.add(state.tick + state.mouse[i]);
            entry.trail.add(state.mouse[i + 1]);
            entry.trail.add(state.mouse[i + 2]);
         }

         int dropx = 0;

         while (dropx + 5 < entry.trail.size() && entry.trail.getFloat(dropx + 3) < state.tick - 4) {
            dropx += 3;
         }

         if (dropx > 0) {
            entry.trail.removeElements(0, dropx);
         }
      }

      entry.lastTick = state.tick;
   }

   public static int dragAt(PovClient.Entry entry, double time, IntArrayList slots) {
      slots.clear();
      slots.addAll(entry.dragBaseSlots);
      int type = entry.dragBaseType;

      for (int i = 0; i + 1 < entry.dragTrail.size() && !(entry.dragTrail.getFloat(i) > time); i += 2) {
         type = PovDrag.apply(type, slots, entry.dragTrail.getFloat(i + 1));
      }

      return type;
   }

   public static PovClient.Entry get(UUID player) {
      checkWorld();
      return ENTRIES.get(player);
   }

   public static PovState state(UUID player) {
      PovClient.Entry entry = get(player);
      return entry == null ? null : entry.state;
   }

   public static boolean hasAny() {
      checkWorld();
      return !ENTRIES.isEmpty();
   }

   private static void checkWorld() {
      ClientWorld current = MinecraftClient.getInstance().world;
      if (current != world) {
         world = current;
         ENTRIES.clear();
      }
   }

   public static final class Entry {
      public PovState state;
      public final FloatArrayList trail = new FloatArrayList();
      public final FloatArrayList dragTrail = new FloatArrayList();
      int dragBaseType = -1;
      final IntArrayList dragBaseSlots = new IntArrayList();
      int lastTick = Integer.MIN_VALUE;
      int lastScreen = Integer.MIN_VALUE;
   }
}
