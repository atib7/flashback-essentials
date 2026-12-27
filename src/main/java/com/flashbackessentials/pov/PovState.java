package com.flashbackessentials.pov;

import java.util.Arrays;
import java.util.UUID;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;
import net.minecraft.village.TradeOfferList;

public final class PovState {
   public static final int INVENTORY_SIZE = 41;
   static final float[] NONE = new float[0];
   public final UUID player;
   public final ItemStack[] inventory = filled(41);
   public int selected;
   public boolean hasStats;
   public float xpProgress;
   public float saturation;
   public int xpLevel;
   public int xpTotal;
   public int food;
   public PovState.Screen screen;
   public String chat;
   public PovPage page;
   public float[] mouse = NONE;
   public float prevTime = Float.NaN;
   public float prevX;
   public float prevY;
   public float[] clicks = NONE;
   public int dragType = -1;
   public int[] dragSlots = new int[0];
   public float[] drag = NONE;
   public int tickSerial;
   public int tick = -1;

   public PovState(UUID player) {
      this.player = player;
   }

   public PovState copy() {
      PovState s = new PovState(this.player);
      System.arraycopy(this.inventory, 0, s.inventory, 0, 41);
      s.selected = this.selected;
      s.hasStats = this.hasStats;
      s.xpProgress = this.xpProgress;
      s.saturation = this.saturation;
      s.xpLevel = this.xpLevel;
      s.xpTotal = this.xpTotal;
      s.food = this.food;
      s.screen = this.screen == null ? null : this.screen.copy();
      s.chat = this.chat;
      s.page = this.page == null ? null : this.page.copy();
      s.mouse = (float[])this.mouse.clone();
      s.prevTime = this.prevTime;
      s.prevX = this.prevX;
      s.prevY = this.prevY;
      s.clicks = (float[])this.clicks.clone();
      s.dragType = this.dragType;
      s.dragSlots = (int[])this.dragSlots.clone();
      s.drag = (float[])this.drag.clone();
      s.tickSerial = this.tickSerial;
      s.tick = this.tick;
      return s;
   }

   static ItemStack[] filled(int size) {
      ItemStack[] stacks = new ItemStack[size];
      Arrays.fill(stacks, ItemStack.EMPTY);
      return stacks;
   }

   public void write(RegistryByteBuf buf) {
      buf.writeUuid(this.player);

      for (ItemStack stack : this.inventory) {
         ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, stack);
      }

      buf.writeVarInt(this.selected);
      buf.writeBoolean(this.hasStats);
      buf.writeFloat(this.xpProgress);
      buf.writeFloat(this.saturation);
      buf.writeVarInt(this.xpLevel);
      buf.writeVarInt(this.xpTotal);
      buf.writeVarInt(this.food);
      buf.writeBoolean(this.screen != null);
      if (this.screen != null) {
         buf.writeVarInt(this.screen.serial);
         buf.writeString(this.screen.kind);
         TextCodecs.UNLIMITED_REGISTRY_PACKET_CODEC.encode(buf, this.screen.title);
         Wire.writeStacks(buf, this.screen.slots);
         ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, this.screen.carried);
         buf.writeIntArray(this.screen.properties);
         buf.writeBoolean(this.screen.offers != null);
         if (this.screen.offers != null) {
            TradeOfferList.PACKET_CODEC.encode(buf, this.screen.offers);
            buf.writeVarInt(this.screen.merchantLevel);
            buf.writeVarInt(this.screen.merchantXp);
            buf.writeBoolean(this.screen.leveled);
            buf.writeBoolean(this.screen.canRefresh);
         }

         buf.writeBoolean(this.screen.text != null);
         if (this.screen.text != null) {
            buf.writeString(this.screen.text);
         }

         buf.writeBoolean(this.screen.creative != null);
         if (this.screen.creative != null) {
            this.screen.creative.write(buf);
         }
      }

      buf.writeBoolean(this.page != null);
      if (this.page != null) {
         this.page.write(buf);
      }

      buf.writeBoolean(this.chat != null);
      if (this.chat != null) {
         buf.writeString(this.chat);
      }

      Wire.writeFloats(buf, this.mouse);
      buf.writeFloat(this.prevTime);
      buf.writeFloat(this.prevX);
      buf.writeFloat(this.prevY);
      Wire.writeFloats(buf, this.clicks);
      buf.writeVarInt(this.dragType + 1);
      buf.writeIntArray(this.dragSlots);
      Wire.writeFloats(buf, this.drag);
      buf.writeVarInt(this.tickSerial);
      buf.writeVarInt(this.tick + 1);
   }

   public static PovState read(RegistryByteBuf buf) {
      PovState s = new PovState(buf.readUuid());

      for (int i = 0; i < 41; i++) {
         s.inventory[i] = ItemStack.OPTIONAL_PACKET_CODEC.decode(buf);
      }

      s.selected = buf.readVarInt();
      s.hasStats = buf.readBoolean();
      s.xpProgress = buf.readFloat();
      s.saturation = buf.readFloat();
      s.xpLevel = buf.readVarInt();
      s.xpTotal = buf.readVarInt();
      s.food = buf.readVarInt();
      if (buf.readBoolean()) {
         PovState.Screen screen = new PovState.Screen();
         screen.serial = buf.readVarInt();
         screen.kind = buf.readString();
         screen.title = TextCodecs.UNLIMITED_REGISTRY_PACKET_CODEC.decode(buf);
         screen.slots = Wire.readStacks(buf);
         screen.carried = ItemStack.OPTIONAL_PACKET_CODEC.decode(buf);
         screen.properties = buf.readIntArray();
         if (buf.readBoolean()) {
            screen.offers = TradeOfferList.PACKET_CODEC.decode(buf);
            screen.merchantLevel = buf.readVarInt();
            screen.merchantXp = buf.readVarInt();
            screen.leveled = buf.readBoolean();
            screen.canRefresh = buf.readBoolean();
         }

         if (buf.readBoolean()) {
            screen.text = buf.readString();
         }

         if (buf.readBoolean()) {
            screen.creative = PovCreative.read(buf);
         }

         s.screen = screen;
      }

      if (buf.readBoolean()) {
         s.page = PovPage.read(buf);
      }

      if (buf.readBoolean()) {
         s.chat = buf.readString();
      }

      s.mouse = Wire.readFloats(buf);
      s.prevTime = buf.readFloat();
      s.prevX = buf.readFloat();
      s.prevY = buf.readFloat();
      s.clicks = Wire.readFloats(buf);
      s.dragType = buf.readVarInt() - 1;
      s.dragSlots = buf.readIntArray(4096);
      s.drag = Wire.readFloats(buf);
      s.tickSerial = buf.readVarInt();
      s.tick = buf.readVarInt() - 1;
      return s;
   }

   public static final class Screen {
      public int serial;
      public String kind = "unknown";
      public Text title = Text.empty();
      public ItemStack[] slots = new ItemStack[0];
      public ItemStack carried = ItemStack.EMPTY;
      public int[] properties = new int[0];
      public TradeOfferList offers;
      public int merchantLevel;
      public int merchantXp;
      public boolean leveled;
      public boolean canRefresh;
      public String text;
      public PovCreative creative;

      PovState.Screen copy() {
         PovState.Screen s = new PovState.Screen();
         s.serial = this.serial;
         s.kind = this.kind;
         s.title = this.title;
         s.text = this.text;
         s.slots = (ItemStack[])this.slots.clone();
         s.carried = this.carried;
         s.properties = (int[])this.properties.clone();
         s.offers = this.offers == null ? null : this.offers.copy();
         s.merchantLevel = this.merchantLevel;
         s.merchantXp = this.merchantXp;
         s.leveled = this.leveled;
         s.canRefresh = this.canRefresh;
         s.creative = this.creative == null ? null : this.creative.copy();
         return s;
      }

      public boolean isMerchant() {
         return this.offers != null;
      }
   }
}
