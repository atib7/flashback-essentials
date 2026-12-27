package com.flashbackessentials.pov;

import com.google.common.collect.Lists;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Item.TooltipContext;
import net.minecraft.item.ItemGroup.Row;
import net.minecraft.item.ItemGroup.Type;
import net.minecraft.item.tooltip.TooltipType.Default;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

final class PovCreativeScreen extends HandledScreen<PovCreativeScreen.Menu> {
   private static final Identifier SCROLLER = Identifier.ofVanilla("container/creative_inventory/scroller");
   private static final Identifier SCROLLER_DISABLED = Identifier.ofVanilla("container/creative_inventory/scroller_disabled");
   private static final Identifier[] TOP = tabs("tab_top_unselected_");
   private static final Identifier[] TOP_SELECTED = tabs("tab_top_selected_");
   private static final Identifier[] BOTTOM = tabs("tab_bottom_unselected_");
   private static final Identifier[] BOTTOM_SELECTED = tabs("tab_bottom_selected_");
   private static final Text TRASH = Text.translatable("inventory.binSlot");
   private final PlayerEntity owner;
   private ItemGroup tab;
   private final List<ItemGroup> tabs = new ArrayList<>();
   private float scroll;
   private boolean canScroll;
   private String search;
   private int tick;

   PovCreativeScreen(PlayerEntity owner) {
      super(new PovCreativeScreen.Menu(owner), owner.getInventory(), ScreenTexts.EMPTY);
      this.owner = owner;
      buildTabs();
      this.backgroundWidth = 195;
      this.backgroundHeight = 136;
   }

   private static void buildTabs() {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.world != null) {
         try {
            DynamicRegistryManager lookup = client.world.getRegistryManager();
            if (ItemGroups.updateDisplayContext(client.world.getEnabledFeatures(), true, lookup) && client.getNetworkHandler() != null) {
               List<ItemStack> items = List.copyOf(ItemGroups.getSearchGroup().getDisplayStacks());
               client.getNetworkHandler().getSearchManager().addItemTooltipReloader(lookup, items);
               client.getNetworkHandler().getSearchManager().addItemTagReloader(items);
            }
         } catch (RuntimeException var3) {
         }
      }
   }

   private static Identifier[] tabs(String prefix) {
      Identifier[] ids = new Identifier[7];

      for (int i = 0; i < 7; i++) {
         ids[i] = Identifier.ofVanilla("container/creative_inventory/" + prefix + (i + 1));
      }

      return ids;
   }

   void show(PovCreative recorded, int tick) {
      this.tick = tick;
      this.tabs.clear();

      for (String key : recorded.tabs) {
         ItemGroup shown = PovPages.tab(key);
         if (shown != null) {
            this.tabs.add(shown);
         }
      }

      ItemGroup now = PovPages.tab(recorded.tab);
      this.tab = now != null ? now : (this.tabs.isEmpty() ? null : this.tabs.get(0));
      this.scroll = recorded.scroll;
      this.canScroll = recorded.canScroll;
      this.search = recorded.search;
      this.handler.useInventoryLayout(this.isInventoryTab());
   }

   private boolean isInventoryTab() {
      return this.tab != null && this.tab.getType() == Type.INVENTORY;
   }

   boolean isGridSlot(Slot slot) {
      return slot.inventory == this.handler.grid;
   }

   @Override
   protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
      if (this.tab != null && this.tab.shouldRenderName()) {
         context.drawText(this.textRenderer, this.tab.getDisplayName(), 8, 6, -12566464, false);
      }
   }

   @Override
   public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
      super.render(context, mouseX, mouseY, deltaTicks);

      for (ItemGroup shown : this.tabs) {
         int x = this.tabX(shown);
         int y = this.tabY(shown);
         if (this.isPointWithinBounds(x + 3, y + 3, 21, 27, mouseX, mouseY)) {
            context.drawTooltip(this.textRenderer, shown.getDisplayName(), mouseX, mouseY);
            break;
         }
      }

      if (this.isInventoryTab()
         && this.handler.destroy != null
         && this.isPointWithinBounds(this.handler.destroy.x, this.handler.destroy.y, 16, 16, mouseX, mouseY)) {
         context.drawTooltip(this.textRenderer, TRASH, mouseX, mouseY);
      }

      this.drawMouseoverTooltip(context, mouseX, mouseY);
   }

   @Override
   protected void drawBackground(DrawContext context, float deltaTicks, int mouseX, int mouseY) {
      if (this.tab != null) {
         for (ItemGroup shown : this.tabs) {
            if (shown != this.tab) {
               this.drawTab(context, shown);
            }
         }

         context.drawTexture(
            RenderPipelines.GUI_TEXTURED, this.tab.getTexture(), this.x, this.y, 0.0F, 0.0F, this.backgroundWidth, this.backgroundHeight, 256, 256
         );
         if (this.tab.getType() == Type.SEARCH && this.search != null) {
            this.drawSearch(context);
         }

         if (this.tab.hasScrollbar()) {
            int top = this.y + 18;
            int bottom = top + 112;
            context.drawGuiTexture(
               RenderPipelines.GUI_TEXTURED,
               this.canScroll ? SCROLLER : SCROLLER_DISABLED,
               this.x + 175,
               top + (int)((bottom - top - 17) * this.scroll),
               12,
               15
            );
         }

         this.drawTab(context, this.tab);
         if (this.isInventoryTab()) {
            PlayerEntity shownx = PovOverlay.rendering && PovOverlay.renderTarget != null ? PovOverlay.renderTarget : this.owner;
            InventoryScreen.drawEntity(context, this.x + 73, this.y + 6, this.x + 105, this.y + 49, 20, 0.0625F, mouseX, mouseY, shownx);
         }
      }
   }

   private void drawSearch(DrawContext context) {
      String shown = this.search;

      while (this.textRenderer.getWidth(shown) > 80 && !shown.isEmpty()) {
         shown = shown.substring(1);
      }

      int x = this.x + 82;
      int y = this.y + 6;
      context.drawTextWithShadow(this.textRenderer, shown, x, y, -1);
      if (this.tick / 6 % 2 == 0) {
         context.drawTextWithShadow(this.textRenderer, "_", x + this.textRenderer.getWidth(shown), y, -1);
      }
   }

   private int tabX(ItemGroup shown) {
      int column = shown.getColumn();
      return shown.isSpecial() ? this.backgroundWidth - 27 * (7 - column) + 1 : 27 * column;
   }

   private int tabY(ItemGroup shown) {
      return shown.getRow() == Row.TOP ? -32 : this.backgroundHeight;
   }

   private void drawTab(DrawContext context, ItemGroup shown) {
      boolean selected = shown == this.tab;
      boolean top = shown.getRow() == Row.TOP;
      int column = Math.max(0, Math.min(6, shown.getColumn()));
      int x = this.x + this.tabX(shown);
      int y = this.y - (top ? 28 : -(this.backgroundHeight - 4));
      Identifier[] sprites = top ? (selected ? TOP_SELECTED : TOP) : (selected ? BOTTOM_SELECTED : BOTTOM);
      context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, sprites[column], x, y, 26, 32);
      context.drawItem(shown.getIcon(), x + 5, y + 8 + (top ? 1 : -1));
   }

   @Override
   public List<Text> getTooltipFromItem(ItemStack stack) {
      boolean grid = this.focusedSlot != null && this.isGridSlot(this.focusedSlot);
      Default normal = this.client.options.advancedItemTooltips ? Default.ADVANCED : Default.BASIC;
      List<Text> lines = stack.getTooltip(TooltipContext.create(this.client.world), this.client.player, grid ? normal.withCreative() : normal);
      if (!lines.isEmpty() && (!grid || this.tab == null || this.tab.getType() != Type.CATEGORY)) {
         List<Text> withTabs = Lists.newArrayList(lines);
         int at = 1;

         for (ItemGroup shown : this.tabs) {
            if (shown.getType() != Type.SEARCH && shown.contains(stack)) {
               withTabs.add(Math.min(at++, withTabs.size()), shown.getDisplayName().copy().formatted(Formatting.BLUE));
            }
         }

         return withTabs;
      } else {
         return lines;
      }
   }

   @Override
   public boolean shouldPause() {
      return false;
   }

   static final class Menu extends ScreenHandler {
      final SimpleInventory grid = new SimpleInventory(45);
      private final List<Slot> gridLayout = new ArrayList<>();
      private final List<Slot> inventoryLayout = new ArrayList<>();
      Slot destroy;
      private boolean inventory;

      Menu(PlayerEntity owner) {
         super(null, 0);
         PlayerInventory inv = owner.getInventory();

         for (int row = 0; row < 5; row++) {
            for (int col = 0; col < 9; col++) {
               this.addSlot(new Slot(this.grid, row * 9 + col, 9 + col * 18, 18 + row * 18));
            }
         }

         for (int i = 0; i < 9; i++) {
            this.addSlot(new Slot(inv, i, 9 + i * 18, 112));
         }

         this.gridLayout.addAll(this.slots);
         List<Slot> source = owner.playerScreenHandler.slots;

         for (int i = 0; i < source.size(); i++) {
            int x;
            int y;
            if (i >= 5 && i < 9) {
               int k = i - 5;
               x = 54 + k / 2 * 54;
               y = 6 + k % 2 * 27;
            } else if (i < 5) {
               x = -2000;
               y = -2000;
            } else if (i == 45) {
               x = 35;
               y = 20;
            } else {
               int k = i - 9;
               x = 9 + k % 9 * 18;
               y = i >= 36 ? 112 : 54 + k / 9 * 18;
            }

            PovCreativeScreen.Wrapper wrapper = new PovCreativeScreen.Wrapper(source.get(i), x, y);
            wrapper.id = i;
            this.inventoryLayout.add(wrapper);
         }

         this.destroy = new Slot(new SimpleInventory(1), 0, 173, 112);
         this.destroy.id = this.inventoryLayout.size();
         this.inventoryLayout.add(this.destroy);
      }

      void useInventoryLayout(boolean on) {
         if (on != this.inventory) {
            this.inventory = on;
            this.slots.clear();
            this.slots.addAll(on ? this.inventoryLayout : this.gridLayout);
         }
      }

      @Override
      public ItemStack quickMove(PlayerEntity player, int slot) {
         return ItemStack.EMPTY;
      }

      @Override
      public boolean canUse(PlayerEntity player) {
         return true;
      }
   }

   private static final class Wrapper extends Slot {
      private final Slot target;

      Wrapper(Slot target, int x, int y) {
         super(target.inventory, target.getIndex(), x, y);
         this.target = target;
      }

      @Override
      public ItemStack getStack() {
         return this.target.getStack();
      }

      @Override
      public boolean hasStack() {
         return this.target.hasStack();
      }

      @Override
      public void setStackNoCallbacks(ItemStack stack) {
         this.target.setStackNoCallbacks(stack);
      }

      @Override
      public void setStack(ItemStack stack) {
         this.target.setStack(stack);
      }

      @Override
      public int getMaxItemCount() {
         return this.target.getMaxItemCount();
      }

      @Override
      public int getMaxItemCount(ItemStack stack) {
         return this.target.getMaxItemCount(stack);
      }

      @Override
      public Identifier getBackgroundSprite() {
         return this.target.getBackgroundSprite();
      }

      @Override
      public boolean isEnabled() {
         return this.target.isEnabled();
      }

      @Override
      public boolean canInsert(ItemStack stack) {
         return this.target.canInsert(stack);
      }

      @Override
      public boolean canBeHighlighted() {
         return this.target.canBeHighlighted();
      }
   }
}
