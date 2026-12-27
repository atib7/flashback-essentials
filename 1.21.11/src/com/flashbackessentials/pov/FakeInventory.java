package com.flashbackessentials.pov;

import net.minecraft.item.ItemStack;

public final class FakeInventory {
   public boolean enabled = true;
   public final ItemStack[] slots = new ItemStack[41];
   public final ItemStack[] real = new ItemStack[41];
   public int heldSlot = -1;
   public boolean hideRecorded;
   public int start = -1;
   public int end = -1;

   public int fakeCount() {
      int n = 0;

      for (ItemStack slot : this.slots) {
         if (slot != null) {
            n++;
         }
      }

      return n;
   }

   public boolean doesAnything() {
      return this.fakeCount() > 0 || this.heldSlot >= 0 || this.hideRecorded;
   }

   public boolean activeAt(int tick) {
      return this.enabled && this.doesAnything() && (this.start < 0 || tick >= this.start) && (this.end < 0 || tick <= this.end);
   }

   public ItemStack apply(int slot, ItemStack recorded) {
      ItemStack follow = this.follow(recorded, slot);
      if (follow != null) {
         return follow;
      } else {
         ItemStack fake = this.slots[slot];
         if (fake != null && isEmpty(this.real[slot])) {
            return fake;
         } else {
            return this.hideRecorded ? ItemStack.EMPTY : recorded;
         }
      }
   }

   public ItemStack applyLoose(ItemStack recorded) {
      ItemStack follow = this.follow(recorded, -1);
      return follow != null ? follow : recorded;
   }

   private ItemStack follow(ItemStack recorded, int preferSlot) {
      if (recorded != null && !recorded.isEmpty()) {
         if (preferSlot >= 0
            && this.slots[preferSlot] != null
            && !isEmpty(this.real[preferSlot])
            && ItemStack.areItemsAndComponentsEqual(this.real[preferSlot], recorded)) {
            return this.slots[preferSlot];
         } else {
            for (int i = 0; i < this.slots.length; i++) {
               if (this.slots[i] != null && !isEmpty(this.real[i]) && ItemStack.areEqual(this.real[i], recorded)) {
                  return this.slots[i];
               }
            }

            for (int ix = 0; ix < this.slots.length; ix++) {
               if (this.slots[ix] != null && !isEmpty(this.real[ix]) && ItemStack.areItemsAndComponentsEqual(this.real[ix], recorded)) {
                  return this.slots[ix];
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   private static boolean isEmpty(ItemStack stack) {
      return stack == null || stack.isEmpty();
   }

   public FakeInventory copyItems() {
      FakeInventory copy = new FakeInventory();

      for (int i = 0; i < this.slots.length; i++) {
         copy.slots[i] = this.slots[i] == null ? null : this.slots[i].copy();
      }

      copy.heldSlot = this.heldSlot;
      copy.hideRecorded = this.hideRecorded;
      return copy;
   }
}
