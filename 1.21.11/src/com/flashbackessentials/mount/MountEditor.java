package com.flashbackessentials.mount;

import com.flashbackessentials.mixin.TimelineWindowAccessor;
import com.flashbackessentials.ui.EssentialsUi;
import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.playback.ReplayServer;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImGui;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

public final class MountEditor {
   private static float LABEL = 92.0F;
   private static float WIDTH = 340.0F;
   private static final int MUTED = -5858406;
   private static final int FAINT = -8753298;
   private static final int OFF = -12766157;
   private static final int NEW_PURPLE = -560733;
   private static final int X_RED = -11840539;
   private static final int Y_GREEN = -10835113;
   private static final int Z_BLUE = -2060470;
   static final float[] FOLLOW = new float[]{0.0F, 0.35F, 0.8F};
   static final String[] FOLLOW_NAMES = new String[]{"Exact", "Smooth", "Very smooth"};
   private static final String[] POINTS = new String[]{"Head", "Body", "Whole entity"};

   private MountEditor() {
   }

   static void draw(MountKeyframe k, Consumer<Consumer<Keyframe>> update) {
      LABEL = EssentialsUi.px(92.0F);
      WIDTH = EssentialsUi.px(340.0F);
      boolean advanced = EssentialsUi.keyframeHeader("mount", "\ue04b  Camera Mount", k, update, LABEL + WIDTH);
      pastTheEnd();
      entity(k, update);
      spot(k, update);
      if (!advanced) {
         follow(k, update);
         ImGui.separator();
         keepOnScreen();
      } else {
         label("Smoothing");
         ImGui.setNextItemWidth(WIDTH);
         float[] smoothing = new float[]{k.smoothing};
         if (ImGui.sliderFloat("##mountSmoothing", smoothing, 0.0F, 2.0F, k.smoothing < 0.01F ? "Off (rigid)" : "%.2f s behind")) {
            float v = smoothing[0] < 0.01F ? 0.0F : smoothing[0];
            update.accept(f -> ((MountKeyframe)f).smoothing = v);
         }

         ImGui.setItemTooltip(EssentialsUi.esc("Follow with a lag, no shake"));
         ImGui.spacing();
         if (section("Fine-tune", k.preset < 0, k.preset < 0 ? "Custom" : MountPresets.NAMES[k.preset])) {
            fineTune(k, update);
         }

         ImGui.spacing();
         hint("Rides on them for the whole track");
         ImGui.separator();
         keepOnScreen();
      }
   }

   private static void follow(MountKeyframe k, Consumer<Consumer<Keyframe>> update) {
      label("Follow");
      int nearest = 0;

      for (int i = 1; i < FOLLOW.length; i++) {
         if (Math.abs(k.smoothing - FOLLOW[i]) < Math.abs(k.smoothing - FOLLOW[nearest])) {
            nearest = i;
         }
      }

      int chosen = EssentialsUi.choice(
         "mountFollow", FOLLOW_NAMES, new String[]{"Fixed exactly to them", "A little lag, no shake", "A lot of lag, very calm"}, nearest, WIDTH
      );
      if (chosen >= 0) {
         float v = FOLLOW[chosen];
         update.accept(f -> ((MountKeyframe)f).smoothing = v);
      }
   }

   private static void keepOnScreen() {
      float top = ImGui.getMainViewport().getWorkPosY();
      float bottom = top + ImGui.getMainViewport().getWorkSizeY();
      float y = ImGui.getWindowPosY();
      float height = ImGui.getWindowHeight();
      if (y + height > bottom - 4.0F) {
         ImGui.setWindowPos(ImGui.getWindowPosX(), Math.max(top + 4.0F, bottom - 4.0F - height));
      }
   }

   private static void pastTheEnd() {
      int tick = TimelineWindowAccessor.flashbacktext$editingTick();
      ReplayServer server = Flashback.getReplayServer();
      if (server != null && tick > server.getTotalReplayTicks()) {
         int end = server.getTotalReplayTicks();
         int endSeconds = end / 20;
         ImGui.pushStyleColor(0, -11553537);
         ImGui.pushTextWrapPos(0.0F);
         ImGui.textWrapped(
            EssentialsUi.esc(
               String.format(Locale.ROOT, "Past the replay's end (%02d:%02d.%02d), drag it earlier", endSeconds / 60, endSeconds % 60, end % 20 * 5)
            )
         );
         ImGui.popTextWrapPos();
         ImGui.popStyleColor();
      }
   }

   private static void entity(MountKeyframe k, Consumer<Consumer<Keyframe>> update) {
      label("Mounted on");
      Entity current = MountCamera.find(k.entity);
      String preview = k.entity.isEmpty() ? "Choose an entity..." : (current != null ? describe(current) : k.entityName + "  (not here right now)");
      ImGui.setNextItemWidth(WIDTH);
      if (ImGui.beginCombo("##flashbacktextMountEntity", preview)) {
         MinecraftClient client = MinecraftClient.getInstance();
         List<Entity> players = new ArrayList<>();
         List<Entity> others = new ArrayList<>();
         Vec3d camera = client.gameRenderer.getCamera().getCameraPos();

         for (Entity e : client.world.getEntities()) {
            if (e != client.player) {
               if (e instanceof PlayerEntity) {
                  players.add(e);
               } else if (e.squaredDistanceTo(camera) < 4096.0) {
                  others.add(e);
               }
            }
         }

         players.sort(Comparator.comparing(ex -> ex.getName().getString()));
         others.sort(Comparator.comparingDouble(ex -> ex.squaredDistanceTo(camera)));
         ImGui.textDisabled(EssentialsUi.esc("Players"));

         for (Entity ex : players) {
            pick(k, ex, update);
         }

         if (!others.isEmpty()) {
            ImGui.separator();
            ImGui.textDisabled(EssentialsUi.esc("Nearby (closest first)"));

            for (int i = 0; i < Math.min(40, others.size()); i++) {
               pick(k, others.get(i), update);
            }
         }

         ImGui.endCombo();
      }

      if (k.entity.isEmpty()) {
         ImGui.setCursorPosX(LABEL);
         hintInline("Tip: right-click someone in the replay > Mount camera");
      }
   }

   private static void pick(MountKeyframe k, Entity e, Consumer<Consumer<Keyframe>> update) {
      if (ImGui.selectable(describe(e) + "##" + e.getUuidAsString(), e.getUuidAsString().equals(k.entity))) {
         String uuid = e.getUuidAsString();
         String name = e.getName().getString();
         boolean living = e instanceof LivingEntity;
         update.accept(f -> {
            MountKeyframe m = (MountKeyframe)f;
            m.entity = uuid;
            m.entityName = name;
            if (!living && m.point != 2) {
               MountPresets.apply(m, 4);
            }
         });
      }
   }

   private static String describe(Entity e) {
      String type = e.getType().getName().getString();
      String name = e.getName().getString();
      return name.equals(type) ? name : name + "  ·  " + type;
   }

   private static void spot(MountKeyframe k, Consumer<Consumer<Keyframe>> update) {
      label("Spot");
      ImGui.setNextItemWidth(WIDTH);
      String preview = k.preset >= 0 ? MountPresets.NAMES[k.preset] + "  ·  " + MountPresets.TIPS[k.preset] : "Custom";
      if (ImGui.beginCombo("##mountSpot", preview)) {
         for (int i = 0; i < MountPresets.NAMES.length; i++) {
            int preset = i;
            if (ImGui.selectable(MountPresets.NAMES[i] + "##mountPreset" + i, k.preset == i)) {
               update.accept(f -> MountPresets.apply((MountKeyframe)f, preset));
            }

            ImGui.sameLine(EssentialsUi.px(110.0F));
            ImGui.textDisabled(EssentialsUi.esc(MountPresets.TIPS[i]));
         }

         ImGui.endCombo();
      }
   }

   private static void fineTune(MountKeyframe k, Consumer<Consumer<Keyframe>> update) {
      label("Attach to");
      float w = (WIDTH - 2.0F * EssentialsUi.px(2.0F)) / 3.0F;

      for (int i = 0; i < POINTS.length; i++) {
         if (i > 0) {
            ImGui.sameLine(0.0F, EssentialsUi.px(2.0F));
         }

         boolean on = k.point == i;
         if (!on) {
            ImGui.pushStyleColor(21, -12766157);
         }

         int point = i;
         if (ImGui.button(POINTS[i] + "##mountPoint" + i, w, 0.0F)) {
            update.accept(f -> {
               ((MountKeyframe)f).point = point;
               ((MountKeyframe)f).preset = -1;
            });
         }

         if (!on) {
            ImGui.popStyleColor();
         }
      }

      float field = (WIDTH - 2.0F * EssentialsUi.px(4.0F)) / 3.0F;
      label("Offset");
      float[] right = new float[]{k.right};
      float[] up = new float[]{k.up};
      float[] forward = new float[]{k.forward};
      if (axis("mr", "R", -11840539, right, 0.01F, -10.0F, 10.0F, "%.2f", field)) {
         update.accept(f -> custom(f).right = right[0]);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Right (blocks)"));
      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      if (axis("mu", "U", -10835113, up, 0.01F, -10.0F, 10.0F, "%.2f", field)) {
         update.accept(f -> custom(f).up = up[0]);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Up (blocks)"));
      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      if (axis("mf", "F", -2060470, forward, 0.01F, -10.0F, 10.0F, "%.2f", field)) {
         update.accept(f -> custom(f).forward = forward[0]);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Forward (blocks)"));
      label("Turn");
      float[] yaw = new float[]{k.yaw};
      float[] pitch = new float[]{k.pitch};
      float[] roll = new float[]{k.roll};
      if (axis("my", "Y", -11840539, yaw, 0.5F, -180.0F, 180.0F, "%.1f°", field)) {
         update.accept(f -> custom(f).yaw = yaw[0]);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Yaw"));
      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      if (axis("mp", "P", -10835113, pitch, 0.5F, -90.0F, 90.0F, "%.1f°", field)) {
         update.accept(f -> custom(f).pitch = pitch[0]);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Pitch"));
      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      if (axis("mro", "R", -2060470, roll, 0.5F, -180.0F, 180.0F, "%.1f°", field)) {
         update.accept(f -> custom(f).roll = roll[0]);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Roll"));
      label("Match");
      float half = (WIDTH - EssentialsUi.px(4.0F)) / 2.0F;
      if (ImGui.button("\ue412  Camera position##mountMatchPos", half, 0.0F)) {
         matchCamera(k, false, update);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Sets Offset so the camera stays where it is now\nTurn this track off, fly the camera there, then press this"));
      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      if (ImGui.button("\ue412  Position + angle##mountMatchView", half, 0.0F)) {
         matchCamera(k, true, update);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Also sets Turn, so it looks the way the camera looks now"));
      ImGui.setCursorPosX(LABEL);
      ImGui.beginDisabled(k.point != 0);
      if (ImGui.checkbox("Hide their head", k.hideHead)) {
         boolean v = !k.hideHead;
         update.accept(f -> custom(f).hideHead = v);
      }

      ImGui.endDisabled();
      ImGui.setItemTooltip(EssentialsUi.esc("So a camera in the head can see"));
      ImGui.sameLine();
      if (ImGui.checkbox("Level horizon", k.levelHorizon)) {
         boolean v = !k.levelHorizon;
         update.accept(f -> custom(f).levelHorizon = v);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Never tilt sideways"));
   }

   private static void matchCamera(MountKeyframe k, boolean angle, Consumer<Consumer<Keyframe>> update) {
      float[] m = MountCamera.match(k, angle);
      if (m == null) {
         ReplayUI.setInfoOverlay("They aren't here at the playhead");
      } else {
         update.accept(f -> {
            MountKeyframe t = custom(f);
            t.right = m[0];
            t.up = m[1];
            t.forward = m[2];
            if (angle) {
               t.yaw = m[3];
               t.pitch = m[4];
               t.roll = m[5];
            }
         });
      }
   }

   private static MountKeyframe custom(Keyframe f) {
      MountKeyframe m = (MountKeyframe)f;
      m.preset = -1;
      return m;
   }

   private static boolean section(String title, boolean open, String summary) {
      boolean shown = ImGui.collapsingHeader(title + "##flashbacktextMount" + title, open ? 32 : 0);
      ImDrawList list = ImGui.getWindowDrawList();
      float minY = ImGui.getItemRectMinY();
      float maxX = ImGui.getItemRectMaxX();
      float maxY = ImGui.getItemRectMaxY();
      float textY = minY + (maxY - minY - ImGui.getTextLineHeight()) / 2.0F;
      if (summary != null && !shown) {
         list.addText(maxX - ImGui.calcTextSizeX(summary) - EssentialsUi.px(8.0F), textY, -5858406, summary);
      }

      return shown;
   }

   private static boolean axis(String id, String tag, int colour, float[] value, float speed, float min, float max, String format, float width) {
      ImGui.pushStyleColor(21, colour);
      ImGui.pushStyleColor(22, colour);
      ImGui.pushStyleColor(23, colour);
      ImGui.button(tag + "##tag" + id, EssentialsUi.px(18.0F), 0.0F);
      ImGui.popStyleColor(3);
      ImGui.sameLine(0.0F, 0.0F);
      ImGui.setNextItemWidth(width - EssentialsUi.px(18.0F));
      return ImGui.dragFloat("##" + id, value, speed, min, max, format);
   }

   private static void label(String text) {
      ImGui.alignTextToFramePadding();
      ImGui.pushStyleColor(0, -5858406);
      ImGui.textUnformatted(text);
      ImGui.popStyleColor();
      ImGui.sameLine(LABEL);
   }

   private static void hint(String text) {
      ImGui.pushStyleColor(0, -8753298);
      ImGui.textUnformatted(text);
      ImGui.popStyleColor();
   }

   private static void hintInline(String text) {
      ImGui.pushStyleColor(0, -8753298);
      ImGui.textUnformatted(text);
      ImGui.popStyleColor();
   }
}
