package com.flashbackessentials.pov;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;
import net.minecraft.village.TradeOfferList;

public final class PovUpdate {
   static final int VERSION = 1;
   private static final int RESET = 1;
   private static final int INVENTORY = 2;
   private static final int SELECTED = 4;
   private static final int STATS = 8;
   private static final int SCREEN_OPEN = 16;
   private static final int SCREEN_CLOSE = 32;
   private static final int SCREEN_SLOTS = 64;
   private static final int CARRIED = 128;
   private static final int PROPERTIES = 256;
   private static final int MERCHANT = 512;
   private static final int TICK = 1024;
   private static final int CHAT_SET = 2048;
   private static final int CHAT_CLOSE = 4096;
   public UUID player;
   public boolean reset;
   public final IntArrayList inventorySlots = new IntArrayList();
   public final List<ItemStack> inventoryStacks = new ArrayList<>();
   public int selected = -1;
   public boolean hasStats;
   public float xpProgress;
   public float saturation;
   public int xpLevel;
   public int xpTotal;
   public int food;
   public boolean screenClose;
   public boolean screenOpen;
   public int screenSerial;
   public String screenKind;
   public Text screenTitle;
   public int screenSlotCount;
   public final IntArrayList screenSlots = new IntArrayList();
   public final List<ItemStack> screenStacks = new ArrayList<>();
   public ItemStack carried;
   public final IntArrayList propertyIndexes = new IntArrayList();
   public final IntArrayList propertyValues = new IntArrayList();
   public TradeOfferList offers;
   public int merchantLevel;
   public int merchantXp;
   public boolean leveled;
   public boolean canRefresh;
   public float[] mouse;
   public float[] clicks = PovState.NONE;
   public String chatText;
   public boolean chatClose;
   public PovExtra extra;
   public PovMore more;

   public boolean isEmpty() {
      return !this.reset
         && this.inventorySlots.isEmpty()
         && this.selected < 0
         && !this.hasStats
         && !this.screenClose
         && !this.screenOpen
         && this.screenSlots.isEmpty()
         && this.carried == null
         && this.propertyIndexes.isEmpty()
         && this.offers == null
         && this.mouse == null
         && this.chatText == null
         && !this.chatClose;
   }

   public void write(RegistryByteBuf buf) {
      buf.writeVarInt(1);
      buf.writeUuid(this.player);
      int flags = (this.reset ? 1 : 0)
         | (!this.inventorySlots.isEmpty() ? 2 : 0)
         | (this.selected >= 0 ? 4 : 0)
         | (this.hasStats ? 8 : 0)
         | (this.screenOpen ? 16 : 0)
         | (this.screenClose ? 32 : 0)
         | (!this.screenSlots.isEmpty() ? 64 : 0)
         | (this.carried != null ? 128 : 0)
         | (!this.propertyIndexes.isEmpty() ? 256 : 0)
         | (this.offers != null ? 512 : 0)
         | (this.mouse != null ? 1024 : 0)
         | (this.chatText != null ? 2048 : 0)
         | (this.chatClose ? 4096 : 0);
      buf.writeVarInt(flags);
      if ((flags & 2) != 0) {
         buf.writeVarInt(this.inventorySlots.size());

         for (int i = 0; i < this.inventorySlots.size(); i++) {
            buf.writeVarInt(this.inventorySlots.getInt(i));
            ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, this.inventoryStacks.get(i));
         }
      }

      if ((flags & 4) != 0) {
         buf.writeVarInt(this.selected);
      }

      if ((flags & 8) != 0) {
         buf.writeFloat(this.xpProgress);
         buf.writeVarInt(this.xpLevel);
         buf.writeVarInt(this.xpTotal);
         buf.writeVarInt(this.food);
         buf.writeFloat(this.saturation);
      }

      if ((flags & 16) != 0) {
         buf.writeVarInt(this.screenSerial);
         buf.writeString(this.screenKind);
         TextCodecs.UNLIMITED_REGISTRY_PACKET_CODEC.encode(buf, this.screenTitle);
         buf.writeVarInt(this.screenSlotCount);
      }

      if ((flags & 64) != 0) {
         buf.writeVarInt(this.screenSlots.size());

         for (int i = 0; i < this.screenSlots.size(); i++) {
            buf.writeVarInt(this.screenSlots.getInt(i));
            ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, this.screenStacks.get(i));
         }
      }

      if ((flags & 128) != 0) {
         ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, this.carried);
      }

      if ((flags & 256) != 0) {
         buf.writeVarInt(this.propertyIndexes.size());

         for (int i = 0; i < this.propertyIndexes.size(); i++) {
            buf.writeVarInt(this.propertyIndexes.getInt(i));
            buf.writeVarInt(this.propertyValues.getInt(i));
         }
      }

      if ((flags & 512) != 0) {
         TradeOfferList.PACKET_CODEC.encode(buf, this.offers);
         buf.writeVarInt(this.merchantLevel);
         buf.writeVarInt(this.merchantXp);
         buf.writeBoolean(this.leveled);
         buf.writeBoolean(this.canRefresh);
      }

      if ((flags & 1024) != 0) {
         Wire.writeFloats(buf, this.mouse);
         Wire.writeFloats(buf, this.clicks);
      }

      if ((flags & 2048) != 0) {
         buf.writeString(this.chatText);
      }
   }

   public static PovUpdate read(RegistryByteBuf buf) {
      int version = buf.readVarInt();
      if (version > 1) {
         buf.skipBytes(buf.readableBytes());
         return null;
      } else {
         PovUpdate u = new PovUpdate();
         u.player = buf.readUuid();
         int flags = buf.readVarInt();
         u.reset = (flags & 1) != 0;
         if ((flags & 2) != 0) {
            int n = buf.readVarInt();

            for (int i = 0; i < n; i++) {
               u.inventorySlots.add(buf.readVarInt());
               u.inventoryStacks.add(ItemStack.OPTIONAL_PACKET_CODEC.decode(buf));
            }
         }

         if ((flags & 4) != 0) {
            u.selected = buf.readVarInt();
         }

         if ((flags & 8) != 0) {
            u.hasStats = true;
            u.xpProgress = buf.readFloat();
            u.xpLevel = buf.readVarInt();
            u.xpTotal = buf.readVarInt();
            u.food = buf.readVarInt();
            u.saturation = buf.readFloat();
         }

         u.screenClose = (flags & 32) != 0;
         if ((flags & 16) != 0) {
            u.screenOpen = true;
            u.screenSerial = buf.readVarInt();
            u.screenKind = buf.readString();
            u.screenTitle = TextCodecs.UNLIMITED_REGISTRY_PACKET_CODEC.decode(buf);
            u.screenSlotCount = buf.readVarInt();
         }

         if ((flags & 64) != 0) {
            int n = buf.readVarInt();

            for (int i = 0; i < n; i++) {
               u.screenSlots.add(buf.readVarInt());
               u.screenStacks.add(ItemStack.OPTIONAL_PACKET_CODEC.decode(buf));
            }
         }

         if ((flags & 128) != 0) {
            u.carried = ItemStack.OPTIONAL_PACKET_CODEC.decode(buf);
         }

         if ((flags & 256) != 0) {
            int n = buf.readVarInt();

            for (int i = 0; i < n; i++) {
               u.propertyIndexes.add(buf.readVarInt());
               u.propertyValues.add(buf.readVarInt());
            }
         }

         if ((flags & 512) != 0) {
            u.offers = TradeOfferList.PACKET_CODEC.decode(buf);
            u.merchantLevel = buf.readVarInt();
            u.merchantXp = buf.readVarInt();
            u.leveled = buf.readBoolean();
            u.canRefresh = buf.readBoolean();
         }

         if ((flags & 1024) != 0) {
            u.mouse = Wire.readFloats(buf);
            u.clicks = Wire.readFloats(buf);
         }

         if ((flags & 2048) != 0) {
            u.chatText = buf.readString();
         }

         u.chatClose = (flags & 4096) != 0;
         return u;
      }
   }

   public PovState applyTo(PovState state) {
      if (state == null || this.reset) {
         PovState fresh = new PovState(this.player);
         if (state != null) {
            fresh.mouse = state.mouse;
            fresh.prevTime = state.prevTime;
            fresh.prevX = state.prevX;
            fresh.prevY = state.prevY;
            fresh.tickSerial = state.tickSerial;
         }

         state = fresh;
      }

      for (int i = 0; i < this.inventorySlots.size(); i++) {
         int slot = this.inventorySlots.getInt(i);
         if (slot >= 0 && slot < 41) {
            state.inventory[slot] = this.inventoryStacks.get(i);
         }
      }

      if (this.selected >= 0) {
         state.selected = this.selected;
      }

      if (this.hasStats) {
         state.hasStats = true;
         state.xpProgress = this.xpProgress;
         state.xpLevel = this.xpLevel;
         state.xpTotal = this.xpTotal;
         state.food = this.food;
         state.saturation = this.saturation;
      }

      if (this.mouse != null && state.drag.length > 0) {
         IntArrayList slots = new IntArrayList(state.dragSlots);
         state.dragType = PovDrag.applyAll(state.dragType, slots, state.drag);
         state.dragSlots = slots.toIntArray();
         state.drag = PovState.NONE;
      }

      if (this.screenClose || this.screenOpen) {
         state.dragType = -1;
         state.dragSlots = new int[0];
         state.drag = PovState.NONE;
      }

      boolean freshScreen = false;
      if (this.screenClose) {
         state.screen = null;
      }

      if (this.screenOpen) {
         PovState.Screen screen = new PovState.Screen();
         screen.serial = this.screenSerial;
         screen.kind = this.screenKind;
         screen.title = this.screenTitle;
         screen.slots = PovState.filled(Math.max(0, Math.min(4096, this.screenSlotCount)));
         state.screen = screen;
         freshScreen = true;
      }

      PovState.Screen screen = state.screen;
      if (screen != null) {
         for (int ix = 0; ix < this.screenSlots.size(); ix++) {
            int slot = this.screenSlots.getInt(ix);
            if (slot >= 0 && slot < screen.slots.length) {
               screen.slots[slot] = this.screenStacks.get(ix);
            }
         }

         if (this.carried != null) {
            screen.carried = this.carried;
         }

         for (int ixx = 0; ixx < this.propertyIndexes.size(); ixx++) {
            int index = this.propertyIndexes.getInt(ixx);
            if (index >= 0 && index < 256) {
               if (index >= screen.properties.length) {
                  screen.properties = Arrays.copyOf(screen.properties, index + 1);
               }

               screen.properties[index] = this.propertyValues.getInt(ixx);
            }
         }

         if (this.offers != null) {
            screen.offers = this.offers;
            screen.merchantLevel = this.merchantLevel;
            screen.merchantXp = this.merchantXp;
            screen.leveled = this.leveled;
            screen.canRefresh = this.canRefresh;
         }
      }

      if (this.chatClose) {
         state.chat = null;
      }

      if (this.chatText != null) {
         state.chat = this.chatText;
      }

      if (this.mouse != null) {
         int n = state.mouse.length;
         if (freshScreen) {
            state.prevTime = Float.NaN;
         } else if (n >= 3) {
            state.prevTime = state.mouse[n - 3] - 1.0F;
            state.prevX = state.mouse[n - 2];
            state.prevY = state.mouse[n - 1];
         } else if (!Float.isNaN(state.prevTime)) {
            state.prevTime--;
         }

         state.mouse = this.mouse;
         state.clicks = this.clicks;
         state.tickSerial++;
      }

      return state;
   }
}
