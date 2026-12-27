package com.flashbackessentials.pov;

import com.flashbackessentials.Features;
import com.moulberry.flashback.Flashback;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;

public final class InventorySync {
   private static final Map<UUID, InventorySync.Track> TRACKS = new HashMap<>();

   private InventorySync() {
   }

   public static void apply() {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.world != null && Flashback.isInReplay()) {
         for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
            if (player != client.player) {
               UUID uuid = player.getUuid();
               boolean pov = Features.POV.on();
               PovState state = pov ? PovClient.state(uuid) : null;
               FakeInventory fake = pov ? Fakes.active(uuid) : null;
               InventorySync.Track track = TRACKS.get(uuid);
               if (state == null && fake == null) {
                  if (track != null) {
                     restore(track);
                     TRACKS.remove(uuid);
                  }
               } else {
                  if (track == null || track.entity != player) {
                     track = new InventorySync.Track(player);
                     TRACKS.put(uuid, track);
                  }

                  sync(player, track, state, fake);
               }
            }
         }

         Iterator<Entry<UUID, InventorySync.Track>> it = TRACKS.entrySet().iterator();

         while (it.hasNext()) {
            InventorySync.Track track = it.next().getValue();
            if (track.entity.isRemoved() || track.entity.getEntityWorld() != client.world) {
               it.remove();
            }
         }
      } else {
         TRACKS.clear();
      }
   }

   private static void sync(PlayerEntity player, InventorySync.Track track, PovState state, FakeInventory fake) {
      PlayerInventory inventory = player.getInventory();

      for (int slot = 0; slot < 41; slot++) {
         ItemStack current = inventory.getStack(slot);
         if (current != track.written[slot]) {
            track.base[slot] = current;
         }

         ItemStack want = state != null ? state.inventory[slot] : track.base[slot];
         if (fake != null) {
            want = fake.apply(slot, want);
         }

         if (want != current) {
            inventory.setStack(slot, want);
         }

         track.written[slot] = want;
      }

      int selected = inventory.getSelectedSlot();
      if (selected != track.writtenSelected) {
         track.baseSelected = selected;
      }

      int wantSelected = state != null ? state.selected : track.baseSelected;
      if (fake != null && fake.heldSlot >= 0) {
         wantSelected = fake.heldSlot;
      }

      if (wantSelected >= 0 && wantSelected < 9) {
         inventory.setSelectedSlot(wantSelected);
      }

      track.writtenSelected = inventory.getSelectedSlot();
      if (state != null && state.hasStats) {
         player.experienceProgress = state.xpProgress;
         player.experienceLevel = state.xpLevel;
         player.totalExperience = state.xpTotal;
         player.getHungerManager().setFoodLevel(state.food);
         player.getHungerManager().setSaturationLevel(state.saturation);
      }
   }

   private static void restore(InventorySync.Track track) {
      PlayerInventory inventory = track.entity.getInventory();

      for (int slot = 0; slot < 41; slot++) {
         if (track.base[slot] != null && inventory.getStack(slot) == track.written[slot]) {
            inventory.setStack(slot, track.base[slot]);
         }
      }

      if (inventory.getSelectedSlot() == track.writtenSelected) {
         inventory.setSelectedSlot(track.baseSelected);
      }
   }

   public static ItemStack recorded(PlayerEntity player, int slot) {
      PovState state = PovClient.state(player.getUuid());
      if (state != null) {
         return state.inventory[slot];
      } else {
         InventorySync.Track track = TRACKS.get(player.getUuid());
         return track != null && track.entity == player && track.base[slot] != null ? track.base[slot] : player.getInventory().getStack(slot);
      }
   }

   private static final class Track {
      final PlayerEntity entity;
      final ItemStack[] written = new ItemStack[41];
      final ItemStack[] base = new ItemStack[41];
      int writtenSelected = -1;
      int baseSelected;

      Track(PlayerEntity entity) {
         this.entity = entity;
      }
   }
}
