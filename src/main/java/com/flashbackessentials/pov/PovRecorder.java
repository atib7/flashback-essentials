package com.flashbackessentials.pov;

import com.flashbackessentials.Features;
import com.flashbackessentials.mixin.PovAnvilScreenAccessor;
import com.flashbackessentials.mixin.PovChatScreenAccessor;
import com.flashbackessentials.mixin.PovHandledScreenAccessor;
import com.flashbackessentials.mixin.PovScreenHandlerAccessor;
import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.record.Recorder;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.AnvilScreen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.HungerManager;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.MerchantScreenHandler;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.Property;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.Identifier;
import net.minecraft.village.TradeOfferList;

public final class PovRecorder {
   private static final int FULL_EVERY_TICKS = 200;
   private static final float MIN_SAMPLE_GAP = 0.1F;
   private static Recorder lastRecorder;
   private static int ticksSinceFull;
   private static final ItemStack[] lastInventory = new ItemStack[41];
   private static int lastSelected = -1;
   private static float lastXpProgress = -1.0F;
   private static float lastSaturation = -1.0F;
   private static int lastXpLevel = -1;
   private static int lastXpTotal = -1;
   private static int lastFood = -1;
   private static Screen lastScreen;
   private static int screenSerial;
   private static ItemStack[] lastSlots = new ItemStack[0];
   private static ItemStack lastCarried;
   private static int[] lastProperties = new int[0];
   private static Object lastOffers;
   private static int lastMerchantLevel = -1;
   private static int lastMerchantXp = -1;
   private static String lastChat;
   private static String lastText;
   private static Screen lastPageScreen;
   private static PovPage lastPage;
   private static PovCreative lastCreative;
   private static final FloatArrayList mouse = new FloatArrayList();
   private static final FloatArrayList clicks = new FloatArrayList();
   private static Screen dragScreen;
   private static int liveDragType = -1;
   private static int baseDragType = -1;
   private static final IntArrayList liveDragSlots = new IntArrayList();
   private static final IntArrayList baseDragSlots = new IntArrayList();
   private static final FloatArrayList dragEvents = new FloatArrayList();

   private PovRecorder() {
   }

   public static boolean keepBooksRunning() {
      return recording();
   }

   private static boolean recording() {
      Recorder recorder = Flashback.RECORDER;
      return recorder != null && !recorder.isPaused() && PovSettings.get().recordPov && Features.POV.on();
   }

   public static void onFrame(Screen screen) {
      if (recording() && (screen instanceof HandledScreen || PovPages.isPage(screen))) {
         MinecraftClient client = MinecraftClient.getInstance();
         float fraction = client.getRenderTickCounter().getTickProgress(true);
         if (screen instanceof HandledScreen<?> handled) {
            captureDrag(handled, fraction);
         }

         if (PovSettings.get().recordMouse) {
            float[] pos = mousePos(client, screen);
            int n = mouse.size();
            if (n >= 3 && Math.abs(fraction - mouse.getFloat(n - 3)) < 0.1F && fraction >= mouse.getFloat(n - 3)) {
               mouse.set(n - 2, pos[0]);
               mouse.set(n - 1, pos[1]);
            } else if (n < 3 || mouse.getFloat(n - 2) != pos[0] || mouse.getFloat(n - 1) != pos[1]) {
               mouse.add(fraction);
               mouse.add(pos[0]);
               mouse.add(pos[1]);
            }
         }
      }
   }

   private static void captureDrag(HandledScreen<?> screen, float fraction) {
      PovHandledScreenAccessor a = (PovHandledScreenAccessor)screen;
      if (screen != dragScreen) {
         dragScreen = screen;
         baseDragType = -1;
         liveDragType = -1;
         liveDragSlots.clear();
         baseDragSlots.clear();
         dragEvents.clear();
      }

      int type = a.flashbackessentials$dragging() ? a.flashbackessentials$dragType() : -1;
      IntArrayList now = new IntArrayList();
      if (type >= 0) {
         for (Slot slot : a.flashbackessentials$dragSlots()) {
            now.add(slot.id);
         }
      }

      if (type != liveDragType) {
         if (type < 0) {
            dragEvent(fraction, -100.0F);
         } else {
            dragEvent(fraction, PovDrag.start(type));
            now.forEach(slot -> dragEvent(fraction, slot));
         }
      } else if (type >= 0) {
         boolean removed = false;

         for (int i = 0; i < liveDragSlots.size(); i++) {
            if (!now.contains(liveDragSlots.getInt(i))) {
               removed = true;
               break;
            }
         }

         if (removed) {
            dragEvent(fraction, PovDrag.start(type));
            now.forEach(slot -> dragEvent(fraction, slot));
         } else {
            now.forEach(slot -> {
               if (!liveDragSlots.contains(slot)) {
                  dragEvent(fraction, slot);
               }
            });
         }
      }

      liveDragType = type;
      liveDragSlots.clear();
      liveDragSlots.addAll(now);
   }

   private static void dragEvent(float fraction, float code) {
      dragEvents.add(fraction);
      dragEvents.add(code);
   }

   public static void onClick(Screen screen, int button) {
      if (recording() && PovSettings.get().recordMouse && (screen instanceof HandledScreen || PovPages.isPage(screen))) {
         MinecraftClient client = MinecraftClient.getInstance();
         float[] pos = mousePos(client, screen);
         clicks.add(client.getRenderTickCounter().getTickProgress(true));
         clicks.add(button);
         clicks.add(pos[0]);
         clicks.add(pos[1]);
      }
   }

   private static float[] mousePos(MinecraftClient client, Screen screen) {
      double x = client.mouse.getX() * client.getWindow().getScaledWidth() / Math.max(1, client.getWindow().getWidth());
      double y = client.mouse.getY() * client.getWindow().getScaledHeight() / Math.max(1, client.getWindow().getHeight());
      if (!(screen instanceof HandledScreen)) {
         return new float[]{(float)(x - screen.width / 2), (float)y};
      } else {
         PovHandledScreenAccessor a = (PovHandledScreenAccessor)screen;
         return new float[]{(float)(x - a.flashbacktext$pov_x()), (float)(y - a.flashbacktext$pov_y())};
      }
   }

   public static void onTick(Recorder recorder) {
      if (PovSettings.get().recordPov && Features.POV.on()) {
         ClientPlayerEntity player = MinecraftClient.getInstance().player;
         if (player != null) {
            if (recorder != lastRecorder) {
               forget();
               lastRecorder = recorder;
            }

            boolean full = ++ticksSinceFull >= 200;
            PovUpdate update = capture(player, full);
            if (update.screenOpen || lastScreen != null || lastPageScreen != null) {
               update.mouse = mouse.toFloatArray();
               update.clicks = clicks.toFloatArray();
               if (lastScreen == dragScreen && !dragEvents.isEmpty()) {
                  update.extra.dragEvents = dragEvents.toFloatArray();
               }
            }

            mouse.clear();
            clicks.clear();
            if (lastScreen == dragScreen) {
               baseDragType = PovDrag.applyAll(baseDragType, baseDragSlots, dragEvents.toFloatArray());
            } else {
               baseDragType = -1;
               baseDragSlots.clear();
            }

            dragEvents.clear();
            if (!update.isEmpty() || !update.extra.isEmpty() || !update.more.isEmpty()) {
               write(recorder, update);
            }
         }
      } else {
         if (recorder == lastRecorder && (lastScreen != null || lastChat != null)) {
            PovUpdate close = new PovUpdate();
            close.player = MinecraftClient.getInstance().player == null ? null : MinecraftClient.getInstance().player.getUuid();
            if (close.player != null) {
               close.screenClose = lastScreen != null;
               close.chatClose = lastChat != null;
               close.mouse = PovState.NONE;
               write(recorder, close);
            }
         }

         lastRecorder = null;
         lastScreen = null;
         lastChat = null;
      }
   }

   public static void onSnapshot(Recorder recorder) {
      if (PovSettings.get().recordPov && Features.POV.on()) {
         ClientPlayerEntity player = MinecraftClient.getInstance().player;
         if (player != null) {
            if (recorder != lastRecorder) {
               forget();
               lastRecorder = recorder;
            }

            write(recorder, capture(player, true));
         }
      }
   }

   private static void write(Recorder recorder, PovUpdate update) {
      PovExtra extra = update.extra != null && !update.extra.isEmpty() ? update.extra : null;
      PovMore more = update.more != null && !update.more.isEmpty() ? update.more : null;
      recorder.submitCustomTask(writer -> {
         if (extra != null) {
            writer.startAction(PovExtraAction.INSTANCE);
            extra.write(writer.friendlyByteBuf());
            writer.finishAction(PovExtraAction.INSTANCE);
         }

         if (more != null) {
            writer.startAction(PovMoreAction.INSTANCE);
            more.write(writer.friendlyByteBuf());
            writer.finishAction(PovMoreAction.INSTANCE);
         }

         writer.startAction(PovAction.INSTANCE);
         update.write(writer.friendlyByteBuf());
         writer.finishAction(PovAction.INSTANCE);
      });
   }

   private static void forget() {
      Arrays.fill(lastInventory, null);
      lastFood = -1;
      lastXpTotal = -1;
      lastXpLevel = -1;
      lastSelected = -1;
      lastSaturation = -1.0F;
      lastXpProgress = -1.0F;
      lastScreen = null;
      lastSlots = new ItemStack[0];
      lastCarried = null;
      lastProperties = new int[0];
      lastOffers = null;
      lastMerchantXp = -1;
      lastMerchantLevel = -1;
      lastChat = null;
      lastText = null;
      lastPageScreen = null;
      lastPage = null;
      lastCreative = null;
      ticksSinceFull = 0;
      mouse.clear();
      clicks.clear();
      dragScreen = null;
      baseDragType = -1;
      liveDragType = -1;
      liveDragSlots.clear();
      baseDragSlots.clear();
      dragEvents.clear();
   }

   private static PovUpdate capture(ClientPlayerEntity player, boolean full) {
      PovUpdate u = new PovUpdate();
      u.player = player.getUuid();
      u.extra = new PovExtra();
      u.extra.player = u.player;
      u.more = new PovMore();
      u.more.player = u.player;
      if (full) {
         u.reset = true;
         ticksSinceFull = 0;
      }

      PlayerInventory inventory = player.getInventory();

      for (int i = 0; i < 41; i++) {
         ItemStack stack = inventory.getStack(i);
         if (full || lastInventory[i] == null || !ItemStack.areEqual(stack, lastInventory[i])) {
            ItemStack copy = stack.copy();
            lastInventory[i] = copy;
            if (!full || !copy.isEmpty()) {
               u.inventorySlots.add(i);
               u.inventoryStacks.add(copy);
            }
         }
      }

      if (full || inventory.getSelectedSlot() != lastSelected) {
         lastSelected = inventory.getSelectedSlot();
         u.selected = lastSelected;
      }

      HungerManager hunger = player.getHungerManager();
      if (full
         || player.experienceProgress != lastXpProgress
         || player.experienceLevel != lastXpLevel
         || player.totalExperience != lastXpTotal
         || hunger.getFoodLevel() != lastFood
         || hunger.getSaturationLevel() != lastSaturation) {
         u.hasStats = true;
         u.xpProgress = lastXpProgress = player.experienceProgress;
         u.xpLevel = lastXpLevel = player.experienceLevel;
         u.xpTotal = lastXpTotal = player.totalExperience;
         u.food = lastFood = hunger.getFoodLevel();
         u.saturation = lastSaturation = hunger.getSaturationLevel();
      }

      Screen screen = MinecraftClient.getInstance().currentScreen;
      HandledScreen<?> handled = screen instanceof HandledScreen<?> h ? h : null;
      if (handled == null) {
         if (lastScreen != null) {
            u.screenClose = true;
            lastScreen = null;
         }
      } else {
         boolean isNew = handled != lastScreen;
         if (isNew) {
            screenSerial++;
            lastScreen = handled;
         }

         captureScreen(u, player, handled, isNew || full);
         if (!(handled instanceof CreativeInventoryScreen creativeScreen)) {
            lastCreative = null;
         } else {
            captureCreative(u.more, creativeScreen, isNew || full);
         }

         if (full) {
            u.extra.hasDragBase = true;
            u.extra.dragType = handled == dragScreen ? baseDragType : -1;
            u.extra.dragSlots = handled == dragScreen ? baseDragSlots.toIntArray() : new int[0];
         }
      }

      PovPage page = PovPages.capture(screen);
      if (page == null) {
         if (lastPageScreen != null) {
            u.more.pageClose = true;
            lastPageScreen = null;
            lastPage = null;
         }
      } else {
         if (screen != lastPageScreen) {
            screenSerial++;
            lastPageScreen = screen;
            lastPage = null;
         }

         page.serial = screenSerial;
         if (lastPage != null && !full) {
            PovPages.diff(u.more, lastPage, page);
         } else {
            u.more.page = page;
         }

         lastPage = page;
      }

      String chat = null;
      if (PovSettings.get().recordChat && screen instanceof ChatScreen chatScreen) {
         chat = ((PovChatScreenAccessor)chatScreen).flashbacktext$pov_chatField().getText();
      }

      if (chat == null) {
         if (lastChat != null) {
            u.chatClose = true;
            lastChat = null;
         }
      } else if (full || !chat.equals(lastChat)) {
         u.chatText = chat;
         lastChat = chat;
      }

      return u;
   }

   private static void captureScreen(PovUpdate u, ClientPlayerEntity player, HandledScreen<?> screen, boolean whole) {
      ScreenHandler handler = screen.getScreenHandler();
      boolean creative = screen instanceof CreativeInventoryScreen;
      ScreenHandler slotsFrom = (ScreenHandler)(creative ? player.playerScreenHandler : handler);
      List<ItemStack> stacks = slotsFrom.getStacks();
      if (whole) {
         u.screenOpen = true;
         u.screenSerial = screenSerial;
         u.screenKind = kind(handler, creative);
         u.screenTitle = screen.getTitle();
         u.screenSlotCount = stacks.size();
         lastSlots = new ItemStack[stacks.size()];
         lastCarried = null;
         lastProperties = new int[0];
         lastOffers = null;
         lastMerchantXp = -1;
         lastMerchantLevel = -1;
         lastText = null;
      }

      String text = screen instanceof AnvilScreen anvil ? ((PovAnvilScreenAccessor)anvil).flashbackessentials$name().getText() : null;
      if (text != null && !text.equals(lastText)) {
         u.extra.text = text;
      }

      lastText = text;
      if (lastSlots.length != stacks.size()) {
         lastSlots = Arrays.copyOf(lastSlots, stacks.size());
      }

      for (int i = 0; i < stacks.size(); i++) {
         ItemStack stack = stacks.get(i);
         if (lastSlots[i] == null || !ItemStack.areEqual(stack, lastSlots[i])) {
            ItemStack copy = stack.copy();
            lastSlots[i] = copy;
            if (!whole || !copy.isEmpty()) {
               u.screenSlots.add(i);
               u.screenStacks.add(copy);
            }
         }
      }

      ItemStack carried = handler.getCursorStack();
      if (lastCarried == null || !ItemStack.areEqual(carried, lastCarried)) {
         lastCarried = carried.copy();
         u.carried = lastCarried;
      }

      List<Property> properties = ((PovScreenHandlerAccessor)handler).flashbacktext$pov_properties();
      if (lastProperties.length != properties.size()) {
         int old = lastProperties.length;
         lastProperties = Arrays.copyOf(lastProperties, properties.size());

         for (int ix = old; ix < lastProperties.length; ix++) {
            lastProperties[ix] = Integer.MIN_VALUE;
         }
      }

      for (int ix = 0; ix < properties.size(); ix++) {
         int value = properties.get(ix).get();
         if (value != lastProperties[ix]) {
            lastProperties[ix] = value;
            u.propertyIndexes.add(ix);
            u.propertyValues.add(value);
         }
      }

      if (handler instanceof MerchantScreenHandler merchant) {
         TradeOfferList offers = merchant.getRecipes();
         if (offers != lastOffers || merchant.getLevelProgress() != lastMerchantLevel || merchant.getExperience() != lastMerchantXp) {
            lastOffers = offers;
            lastMerchantLevel = merchant.getLevelProgress();
            lastMerchantXp = merchant.getExperience();
            u.offers = offers.copy();
            u.merchantLevel = lastMerchantLevel;
            u.merchantXp = lastMerchantXp;
            u.leveled = merchant.isLeveled();
            u.canRefresh = merchant.canRefreshTrades();
         }
      }
   }

   private static void captureCreative(PovMore more, CreativeInventoryScreen screen, boolean whole) {
      PovCreative now = PovPages.creative(screen);
      PovCreative last = whole ? null : lastCreative;
      if (last == null || !last.tab.equals(now.tab) || last.scroll != now.scroll || last.canScroll != now.canScroll || !Objects.equals(last.search, now.search)
         )
       {
         more.creative = true;
         more.tab = now.tab;
         more.scroll = now.scroll;
         more.canScroll = now.canScroll;
         more.search = now.search;
      }

      if (last == null || !last.tabs.equals(now.tabs)) {
         more.tabs = now.tabs;
         last = null;
      }

      for (int i = 0; i < 45; i++) {
         ItemStack stack = now.grid[i];
         if (last == null ? !stack.isEmpty() : !ItemStack.areEqual(stack, last.grid[i])) {
            more.gridSlots.add(i);
            more.gridStacks.add(stack);
         }
      }

      lastCreative = now;
   }

   private static String kind(ScreenHandler handler, boolean creative) {
      if (creative) {
         return "creative";
      } else if (handler instanceof PlayerScreenHandler) {
         return "inventory";
      } else {
         try {
            Identifier id = Registries.SCREEN_HANDLER.getId(handler.getType());
            if (id != null) {
               return id.toString();
            }
         } catch (UnsupportedOperationException var3) {
         }

         return "unknown:" + handler.getClass().getSimpleName();
      }
   }
}
