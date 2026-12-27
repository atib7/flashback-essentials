package com.flashbackessentials.pov;

import com.flashbackessentials.Features;
import com.flashbackessentials.FlashbackEssentials;
import com.flashbackessentials.FrameTime;
import com.flashbackessentials.mixin.PovHandledScreenAccessor;
import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.playback.ReplayServer;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2fStack;

public final class PovOverlay {
   public static boolean building;
   public static boolean rendering;
   public static PlayerEntity renderTarget;
   private static final Identifier ARROW = Identifier.of("flashbacktext", "textures/gui/cursor_arrow.png");
   private static final Identifier PIXEL = Identifier.of("flashbacktext", "textures/gui/cursor_pixel.png");
   private static final Identifier DOT = Identifier.of("flashbacktext", "textures/gui/cursor_dot.png");
   private static final boolean DEBUG_CURSOR = Boolean.getBoolean("flashbackessentials.debugCursor");
   private static ScreenView view;
   private static ClientWorld viewWorld;
   private static PageView pageView;
   private static ClientWorld pageWorld;
   private static int nowTick;
   private static final IntArrayList DRAG_SLOTS = new IntArrayList();
   private static boolean warned;

   private PovOverlay() {
   }

   public static void render(DrawContext context, RenderTickCounter counter) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.world != null && client.currentScreen == null && Flashback.isInReplay() && Features.POV.on()) {
         PovSettings settings = PovSettings.get();
         AbstractClientPlayerEntity target = settings.showOverlay ? Flashback.getSpectatingPlayer() : null;
         if (target == null) {
            view = null;
            pageView = null;
         } else {
            PovClient.Entry entry = PovClient.get(target.getUuid());
            PovState state = entry == null ? null : entry.state;
            float partial = counter.getTickProgress(false);
            nowTick = (int)Math.floor(replayTime(partial));

            try {
               PovState.Screen recorded = state != null && settings.showScreens ? state.screen : null;
               PovPage page = state != null && settings.showScreens && recorded == null ? state.page : null;
               if (page != null) {
                  view = null;
                  drawPage(context, target, entry, page, partial, settings);
               } else if (recorded == null && !settings.alwaysInventory) {
                  view = null;
                  pageView = null;
               } else {
                  pageView = null;
                  drawScreen(context, target, entry, recorded, partial, settings);
               }

               if (settings.showChat && state != null && state.chat != null) {
                  drawChat(context, state.chat);
               }
            } catch (Throwable var10) {
               view = null;
               pageView = null;
               rendering = false;
               if (!warned) {
                  warned = true;
                  FlashbackEssentials.LOGGER.error("Couldn't draw the POV overlay", var10);
               }
            }
         }
      } else {
         view = null;
         pageView = null;
      }
   }

   private static void drawScreen(
      DrawContext context, PlayerEntity target, PovClient.Entry entry, PovState.Screen recorded, float partial, PovSettings settings
   ) {
      MinecraftClient client = MinecraftClient.getInstance();
      int serial = recorded == null ? -1 : recorded.serial;
      String kind = recorded == null ? "inventory" : recorded.kind;
      boolean creativeChanged = view != null && recorded != null && view.isCreativeMenu() != (recorded.kind.equals("creative") && recorded.creative != null);
      if (view == null || view.serial != serial || !view.kind.equals(kind) || view.target != target || viewWorld != client.world || creativeChanged) {
         view = recorded == null ? ScreenView.inventory(target, -1, false) : ScreenView.create(recorded, target);
         viewWorld = client.world;
      }

      float scale = settings.size == 0 ? 1.0F : (float)settings.size / client.getWindow().getScaleFactor();
      int width = Math.round(context.getScaledWindowWidth() / scale);
      int height = Math.round(context.getScaledWindowHeight() / scale);
      view.layout(width, height);
      view.fill(recorded, Fakes.active(target.getUuid()));
      view.showText(recorded);
      PovState state = entry == null ? null : entry.state;
      boolean creative = target instanceof AbstractClientPlayerEntity player && player.isCreative();
      int level = state != null && state.hasStats ? state.xpLevel : 0;
      view.setStats(level, creative);
      float[] mouse = null;
      if (recorded != null && !view.hideCursor && entry != null && settings.showCursor) {
         double time = replayTime(partial) - 1.0;
         mouse = mouseAt(entry, time, settings.smoothCursor);
         if (DEBUG_CURSOR && mouse != null) {
            FlashbackEssentials.LOGGER.info("[cursor] t={} x={} y={}", String.format("%.3f", time), mouse[0], mouse[1]);
         }

         if (mouse == null) {
            mouse = new float[]{width / 2.0F - view.left(), height / 2.0F - view.top()};
         }
      }

      int left = view.left();
      int top = view.top();
      int mx = mouse == null ? -10000 : Math.round(left + mouse[0]);
      int my = mouse == null ? -10000 : Math.round(top + mouse[1]);
      if (recorded != null && entry != null) {
         int type = PovClient.dragAt(entry, replayTime(partial) - 1.0, DRAG_SLOTS);
         view.showDrag(type, DRAG_SLOTS, recorded.slots.length);
      } else {
         view.showDrag(-1, DRAG_SLOTS, 0);
      }

      context.getMatrices().pushMatrix();
      context.getMatrices().scale(scale, scale);
      rendering = true;
      renderTarget = target;
      ClientPlayerEntity self = client.player;
      int ownLevel = self == null ? 0 : self.experienceLevel;
      boolean ownCreative = self != null && self.getAbilities().creativeMode;
      if (self != null) {
         self.experienceLevel = level;
         self.getAbilities().creativeMode = creative;
      }

      try {
         view.screen.renderWithTooltip(context, mx, my, partial);
      } finally {
         rendering = false;
         renderTarget = null;
         if (self != null) {
            self.experienceLevel = ownLevel;
            self.getAbilities().creativeMode = ownCreative;
         }
      }

      if (mouse != null) {
         context.createNewRootLayer();
         drawCursor(context, left + mouse[0], top + mouse[1], settings);
      }

      context.getMatrices().popMatrix();
   }

   private static void drawPage(DrawContext context, PlayerEntity target, PovClient.Entry entry, PovPage page, float partial, PovSettings settings) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (pageView == null || pageView.serial != page.serial || !pageView.fits(page) || pageView.target != target || pageWorld != client.world) {
         pageView = PageView.create(page, target, ScreenView.puppet(target));
         pageWorld = client.world;
      }

      float scale = settings.size == 0 ? 1.0F : (float)settings.size / client.getWindow().getScaleFactor();
      int width = Math.round(context.getScaledWindowWidth() / scale);
      int height = Math.round(context.getScaledWindowHeight() / scale);
      pageView.layout(width, height);
      pageView.show(page, nowTick);
      float[] mouse = null;
      if (entry != null && settings.showCursor) {
         mouse = mouseAt(entry, replayTime(partial) - 1.0, settings.smoothCursor);
         if (mouse == null) {
            mouse = new float[]{width / 2.0F - pageView.left(), height / 2.0F - pageView.top()};
         } else {
            mouse = new float[]{mouse[0], pageView.mouseY(page, mouse[1])};
         }
      }

      int left = pageView.left();
      int top = pageView.top();
      int mx = mouse == null ? -10000 : Math.round(left + mouse[0]);
      int my = mouse == null ? -10000 : Math.round(top + mouse[1]);
      context.getMatrices().pushMatrix();
      context.getMatrices().scale(scale, scale);
      rendering = true;
      renderTarget = target;

      try {
         pageView.screen.renderWithTooltip(context, mx, my, partial);
      } finally {
         rendering = false;
         renderTarget = null;
      }

      if (mouse != null) {
         context.createNewRootLayer();
         drawCursor(context, left + mouse[0], top + mouse[1], settings);
      }

      context.getMatrices().popMatrix();
   }

   static int tickNow() {
      return nowTick;
   }

   private static double replayTime(float partial) {
      EditorState state = EditorStateManager.getCurrent();
      double tick = state == null ? Double.NaN : FrameTime.tick(state);
      if (Double.isNaN(tick)) {
         ReplayServer server = Flashback.getReplayServer();
         tick = server == null ? 0.0 : server.getReplayTick() + partial;
      }

      return tick;
   }

   static float[] mouseAt(PovClient.Entry entry, double time, boolean smooth) {
      FloatArrayList trail = entry.trail;
      int n = trail.size() / 3;
      if (n == 0) {
         return null;
      } else if (time <= trail.getFloat(0)) {
         return new float[]{trail.getFloat(1), trail.getFloat(2)};
      } else {
         for (int i = 1; i < n; i++) {
            float t = trail.getFloat(i * 3);
            if (time < t) {
               float t0 = trail.getFloat(i * 3 - 3);
               float x0 = trail.getFloat(i * 3 - 2);
               float y0 = trail.getFloat(i * 3 - 1);
               if (!smooth) {
                  return new float[]{x0, y0};
               }

               float k = (float)((time - t0) / Math.max(1.0E-4, (double)(t - t0)));
               return new float[]{x0 + (trail.getFloat(i * 3 + 1) - x0) * k, y0 + (trail.getFloat(i * 3 + 2) - y0) * k};
            }
         }

         return new float[]{trail.getFloat(n * 3 - 2), trail.getFloat(n * 3 - 1)};
      }
   }

   private static void drawCursor(DrawContext context, float x, float y, PovSettings settings) {
      if (settings.showCursor) {
         float size = 11.0F * settings.cursorSize;
         Matrix3x2fStack m = context.getMatrices();
         m.pushMatrix();
         switch (settings.cursorStyle) {
            case 1:
               m.translate(x, y);
               m.scale(size / 19.0F, size / 19.0F);
               context.drawTexture(RenderPipelines.GUI_TEXTURED, PIXEL, -1, -1, 0.0F, 0.0F, 14, 21, 14, 21);
               break;
            case 2:
               float d = size * 0.8F;
               m.translate(x - d / 2.0F, y - d / 2.0F);
               m.scale(d / 64.0F, d / 64.0F);
               context.drawTexture(RenderPipelines.GUI_TEXTURED, DOT, 0, 0, 0.0F, 0.0F, 64, 64, 64, 64);
               break;
            default:
               m.translate(x, y);
               m.scale(size / 76.0F, size / 76.0F);
               context.drawTexture(RenderPipelines.GUI_TEXTURED, ARROW, -8, -8, 0.0F, 0.0F, 64, 96, 64, 96);
         }

         m.popMatrix();
      }
   }

   private static void drawChat(DrawContext context, String text) {
      MinecraftClient client = MinecraftClient.getInstance();
      TextRenderer font = client.textRenderer;
      int w = context.getScaledWindowWidth();
      int h = context.getScaledWindowHeight();
      context.createNewRootLayer();
      context.fill(2, h - 14, w - 2, h - 2, client.options.getTextBackgroundColor(Integer.MIN_VALUE));
      String shown = text;
      int room = w - 12;

      while (font.getWidth(shown) > room && !shown.isEmpty()) {
         shown = shown.substring(1);
      }

      context.drawTextWithShadow(font, shown, 4, h - 12, -2039584);
      int end = 4 + font.getWidth(shown) + 1;
      ReplayServer server = Flashback.getReplayServer();
      int tick = server == null ? 0 : server.getReplayTick();
      if (tick / 6 % 2 == 0) {
         context.drawTextWithShadow(font, "_", end, h - 12, -2039584);
      }
   }

   public static boolean owns(Screen screen) {
      return view != null && view.owns(screen) || pageView != null && pageView.owns(screen);
   }

   public static void tick() {
      if (view != null) {
         try {
            ((PovHandledScreenAccessor)view.screen).flashbacktext$pov_handledScreenTick();
         } catch (Throwable var1) {
         }
      }
   }
}
