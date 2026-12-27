package com.flashbackessentials.pov;

import com.flashbackessentials.FlashbackEssentials;
import com.flashbackessentials.mixin.PovAnvilScreenAccessor;
import com.flashbackessentials.mixin.PovHandledScreenAccessor;
import com.flashbackessentials.mixin.PovHandledScreensInvoker;
import com.mojang.authlib.GameProfile;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.AnvilScreen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreens.Provider;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.MerchantScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

final class ScreenView {
   final String kind;
   final int serial;
   final PlayerEntity target;
   final PlayerEntity owner;
   final HandledScreen<?> screen;
   final ScreenHandler handler;
   final boolean generic;
   final boolean hideCursor;
   int width = -1;
   int height = -1;
   Object filledFrom;
   int filledFake = -1;
   private static ClientWorld puppetWorld;
   private static OtherClientPlayerEntity puppet;

   private ScreenView(String kind, int serial, PlayerEntity target, HandledScreen<?> screen, boolean generic, boolean hideCursor) {
      this.kind = kind;
      this.serial = serial;
      this.target = target;
      this.screen = screen;
      this.handler = screen.getScreenHandler();
      this.owner = puppet;
      this.generic = generic;
      this.hideCursor = hideCursor;
   }

   static OtherClientPlayerEntity puppet(PlayerEntity target) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (puppet == null || puppetWorld != client.world || !puppet.getUuid().equals(target.getUuid())) {
         puppetWorld = client.world;
         GameProfile profile = target.getGameProfile();
         puppet = new OtherClientPlayerEntity(client.world, profile);
      }

      return puppet;
   }

   static ScreenView inventory(PlayerEntity target, int serial, boolean creative) {
      OtherClientPlayerEntity p = puppet(target);
      InventoryScreen screen = new InventoryScreen(p);
      return new ScreenView(creative ? "creative" : "inventory", serial, target, screen, false, creative);
   }

   static ScreenView create(PovState.Screen recorded, PlayerEntity target) {
      if (recorded.kind.equals("creative") && recorded.creative != null) {
         return new ScreenView("creative", recorded.serial, target, new PovCreativeScreen(puppet(target)), false, false);
      } else if (!recorded.kind.equals("inventory") && !recorded.kind.equals("creative")) {
         OtherClientPlayerEntity p = puppet(target);
         PlayerInventory inventory = p.getInventory();
         Identifier id = recorded.kind.startsWith("unknown:") ? null : Identifier.tryParse(recorded.kind);
         ScreenHandlerType<?> type = id == null ? null : Registries.SCREEN_HANDLER.get(id);
         if (type != null && Registries.SCREEN_HANDLER.containsId(id)) {
            try {
               ScreenHandler handler = type.create(0, inventory);
               Provider provider = PovHandledScreensInvoker.flashbacktext$pov_getProvider(type);
               if (provider != null && handler.slots.size() == recorded.slots.length) {
                  HandledScreen<?> screen = (HandledScreen<?>)provider.create(handler, inventory, recorded.title);
                  return new ScreenView(recorded.kind, recorded.serial, target, screen, false, false);
               }
            } catch (Throwable var11) {
               FlashbackEssentials.LOGGER.debug("Couldn't rebuild screen {}, showing a plain one", recorded.kind, var11);
            }
         }

         int containerSlots = Math.max(0, recorded.slots.length - 36);
         int rows = Math.max(1, Math.min(6, (containerSlots + 8) / 9));

         ScreenHandlerType<GenericContainerScreenHandler> chestType = switch (rows) {
            case 1 -> ScreenHandlerType.GENERIC_9X1;
            case 2 -> ScreenHandlerType.GENERIC_9X2;
            case 3 -> ScreenHandlerType.GENERIC_9X3;
            case 4 -> ScreenHandlerType.GENERIC_9X4;
            case 5 -> ScreenHandlerType.GENERIC_9X5;
            default -> ScreenHandlerType.GENERIC_9X6;
         };
         GenericContainerScreenHandler handler = new GenericContainerScreenHandler(chestType, 0, inventory, new SimpleInventory(rows * 9), rows);
         Text title = (Text)(recorded.title != null && !recorded.title.getString().isEmpty() ? recorded.title : Text.literal("Container"));
         return new ScreenView(recorded.kind, recorded.serial, target, new GenericContainerScreen(handler, inventory, title), true, true);
      } else {
         return inventory(target, recorded.serial, recorded.kind.equals("creative"));
      }
   }

   boolean isCreativeMenu() {
      return this.screen instanceof PovCreativeScreen;
   }

   void fill(PovState.Screen recorded, FakeInventory fake) {
      if (this.screen instanceof PovCreativeScreen creative && recorded != null && recorded.creative != null) {
         this.fillCreative(creative, recorded, fake);
      } else {
         List<ItemStack> stacks = new ArrayList<>(this.handler.slots.size());
         ItemStack[] rec = recorded == null ? null : recorded.slots;
         int containerSize = this.handler.slots.size() - 36;
         int recContainerSize = rec == null ? 0 : rec.length - 36;

         for (int i = 0; i < this.handler.slots.size(); i++) {
            Slot slot = this.handler.slots.get(i);
            ItemStack stack = ItemStack.EMPTY;
            if (!(slot.inventory instanceof PlayerInventory) || rec != null && fake == null && !this.kind.equals("creative")) {
               if (rec != null) {
                  if (!this.generic) {
                     stack = i < rec.length ? rec[i] : ItemStack.EMPTY;
                  } else if (i < containerSize) {
                     stack = i < recContainerSize ? rec[i] : ItemStack.EMPTY;
                  } else {
                     int j = recContainerSize + (i - containerSize);
                     stack = j >= 0 && j < rec.length ? rec[j] : ItemStack.EMPTY;
                  }

                  if (fake != null) {
                     stack = fake.applyLoose(stack);
                  }
               }
            } else {
               stack = this.target.getInventory().getStack(slot.getIndex());
            }

            stacks.add(stack);
         }

         ItemStack carried = recorded == null ? ItemStack.EMPTY : recorded.carried;
         if (fake != null) {
            carried = fake.applyLoose(carried);
         }

         this.handler.updateSlotStacks(0, stacks, carried);
         if (recorded != null && !this.generic) {
            for (int i = 0; i < recorded.properties.length; i++) {
               try {
                  this.handler.setProperty(i, recorded.properties[i]);
               } catch (IndexOutOfBoundsException var11) {
                  break;
               }
            }

            if (recorded.isMerchant() && this.handler instanceof MerchantScreenHandler merchant) {
               merchant.setOffers(recorded.offers);
               merchant.setLevelProgress(recorded.merchantLevel);
               merchant.setExperienceFromServer(recorded.merchantXp);
               merchant.setLeveled(recorded.leveled);
               merchant.setCanRefreshTrades(recorded.canRefresh);
            }
         }
      }
   }

   private void fillCreative(PovCreativeScreen creative, PovState.Screen recorded, FakeInventory fake) {
      creative.show(recorded.creative, PovOverlay.tickNow());
      List<ItemStack> stacks = new ArrayList<>(this.handler.slots.size());

      for (int i = 0; i < this.handler.slots.size(); i++) {
         Slot slot = this.handler.slots.get(i);
         ItemStack stack;
         if (slot.inventory instanceof PlayerInventory) {
            stack = this.target.getInventory().getStack(slot.getIndex());
         } else if (creative.isGridSlot(slot)) {
            int index = slot.getIndex();
            stack = index >= 0 && index < recorded.creative.grid.length ? recorded.creative.grid[index] : ItemStack.EMPTY;
         } else {
            stack = i < 5 && i < recorded.slots.length ? recorded.slots[i] : ItemStack.EMPTY;
         }

         stacks.add(stack);
      }

      ItemStack carried = recorded.carried;
      if (fake != null) {
         carried = fake.applyLoose(carried);
      }

      this.handler.updateSlotStacks(0, stacks, carried);
   }

   void showText(PovState.Screen recorded) {
      if (this.screen instanceof AnvilScreen anvil && recorded != null) {
         TextFieldWidget box = ((PovAnvilScreenAccessor)anvil).flashbackessentials$name();
         if (box != null) {
            String text = recorded.text;
            if (text == null) {
               ItemStack in = this.handler.getSlot(0).getStack();
               ItemStack out = this.handler.getSlot(2).getStack();
               text = !out.isEmpty() ? out.getName().getString() : (in.isEmpty() ? "" : in.getName().getString());
            }

            if (!text.equals(box.getText())) {
               box.setText(text);
            }
         }
      }
   }

   void showDrag(int type, IntArrayList slots, int recordedSlots) {
      PovHandledScreenAccessor a = (PovHandledScreenAccessor)this.screen;
      Set<Slot> shown = a.flashbackessentials$dragSlots();
      shown.clear();
      if (type >= 0 && !slots.isEmpty()) {
         for (int i = 0; i < slots.size(); i++) {
            Slot slot = this.slotFor(slots.getInt(i), recordedSlots);
            if (slot != null) {
               shown.add(slot);
            }
         }

         a.flashbackessentials$setDragging(!shown.isEmpty());
         a.flashbackessentials$setDragType(type);
         a.flashbackessentials$recountDrag();
      } else {
         a.flashbackessentials$setDragging(false);
      }
   }

   private Slot slotFor(int index, int recordedSlots) {
      int i = index;
      if (this.generic) {
         int containerSize = this.handler.slots.size() - 36;
         int recContainerSize = recordedSlots - 36;
         i = index < recContainerSize ? (index < containerSize ? index : -1) : containerSize + (index - recContainerSize);
      }

      return i >= 0 && i < this.handler.slots.size() ? this.handler.slots.get(i) : null;
   }

   void setStats(int level, boolean creative) {
      this.owner.experienceLevel = level;
      this.owner.getAbilities().creativeMode = creative;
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
      }
   }

   boolean owns(Screen other) {
      return other == this.screen;
   }

   int left() {
      return ((PovHandledScreenAccessor)this.screen).flashbacktext$pov_x();
   }

   int top() {
      return ((PovHandledScreenAccessor)this.screen).flashbacktext$pov_y();
   }
}
