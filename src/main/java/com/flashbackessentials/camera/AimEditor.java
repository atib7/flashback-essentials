package com.flashbackessentials.camera;

import com.flashbackessentials.ui.EssentialsUi;
import com.moulberry.flashback.keyframe.Keyframe;
import imgui.moulberry90.ImGui;
import java.util.function.Consumer;
import net.minecraft.entity.Entity;

final class AimEditor {
   private static float LABEL = 92.0F;
   private static float WIDTH = 340.0F;
   private static final int MUTED = -5858406;
   private static final int FAINT = -8753298;
   private static final float[] AIM = new float[]{0.05F, 0.45F, 0.7F, 0.92F};
   private static final String[] AIM_NAMES = new String[]{"Feet", "Waist", "Chest", "Head"};
   private static final float[] FOLLOW = new float[]{0.0F, 0.15F, 0.5F};
   private static final String[] FOLLOW_NAMES = new String[]{"Exact", "Smooth", "Very smooth"};

   private AimEditor() {
   }

   static void draw(AimKeyframe k, Consumer<Consumer<Keyframe>> update) {
      LABEL = EssentialsUi.px(92.0F);
      WIDTH = EssentialsUi.px(340.0F);
      boolean advanced = EssentialsUi.keyframeHeader("aim", "\ue55c  Camera Aim", k, update, LABEL + WIDTH);
      label("Look at");
      Entity current = World.find(k.entity);
      String preview = k.entity.isEmpty() ? "Choose an entity..." : (current != null ? World.name(current) : k.entityName + "  (not here right now)");
      ImGui.setNextItemWidth(WIDTH);
      if (ImGui.beginCombo("##fbeAimEntity", preview)) {
         for (Entity e : World.pickable()) {
            if (ImGui.selectable(World.name(e) + "##" + World.uuid(e), World.uuid(e).equals(k.entity))) {
               String uuid = World.uuid(e);
               String name = World.name(e);
               update.accept(f -> {
                  ((AimKeyframe)f).entity = uuid;
                  ((AimKeyframe)f).entityName = name;
               });
            }
         }

         ImGui.endCombo();
      }

      if (!advanced) {
         simple(k, update);
         ImGui.separator();
      } else {
         label("Aim at");
         ImGui.setNextItemWidth(WIDTH);
         float[] height = new float[]{k.height * 100.0F};
         if (ImGui.sliderFloat("##fbeAimHeight", height, 0.0F, 100.0F, height[0] < 5.0F ? "Feet" : (height[0] > 95.0F ? "Top of the head" : "%.0f%% up"))) {
            float v = height[0] / 100.0F;
            update.accept(f -> ((AimKeyframe)f).height = v);
         }

         label("Smoothing");
         ImGui.setNextItemWidth(WIDTH);
         float[] smoothing = new float[]{k.smoothing};
         if (ImGui.sliderFloat("##fbeAimSmooth", smoothing, 0.0F, 2.0F, k.smoothing < 0.01F ? "Off (locked on)" : "%.2f s behind")) {
            float v = smoothing[0] < 0.01F ? 0.0F : smoothing[0];
            update.accept(f -> ((AimKeyframe)f).smoothing = v);
         }

         ImGui.spacing();
         label("Dolly zoom");
         if (ImGui.checkbox("##fbeDolly", k.dolly)) {
            boolean v = !k.dolly;
            float h = AimCamera.currentViewHeight();
            update.accept(f -> {
               ((AimKeyframe)f).dolly = v;
               if (v) {
                  ((AimKeyframe)f).dollyHeight = h;
               }
            });
         }

         ImGui.setItemTooltip(EssentialsUi.esc("Same size, background stretches (Vertigo shot)"));
         ImGui.sameLine(0.0F, EssentialsUi.px(6.0F));
         ImGui.beginDisabled(!k.dolly);
         ImGui.setNextItemWidth(WIDTH - EssentialsUi.px(30.0F) - EssentialsUi.px(70.0F));
         float[] view = new float[]{k.dollyHeight};
         if (ImGui.dragFloat("##fbeDollyHeight", view, 0.05F, 0.2F, 200.0F, "%.1f blocks tall")) {
            float v = Math.max(0.2F, view[0]);
            update.accept(f -> ((AimKeyframe)f).dollyHeight = v);
         }

         ImGui.setItemTooltip(EssentialsUi.esc("Scene height at their distance"));
         ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
         if (ImGui.button("Current##fbeDollyNow", EssentialsUi.px(66.0F), 0.0F)) {
            float h = AimCamera.currentViewHeight();
            update.accept(f -> ((AimKeyframe)f).dollyHeight = h);
         }

         ImGui.setItemTooltip(EssentialsUi.esc("Match current zoom"));
         ImGui.endDisabled();
         ImGui.spacing();
         hint("Looks at them for the whole track");
         ImGui.separator();
      }
   }

   private static void simple(AimKeyframe k, Consumer<Consumer<Keyframe>> update) {
      label("Aim at");
      int chosen = EssentialsUi.choice("aimAt", AIM_NAMES, null, nearest(AIM, k.height), WIDTH);
      if (chosen >= 0) {
         float v = AIM[chosen];
         update.accept(f -> ((AimKeyframe)f).height = v);
      }

      label("Follow");
      chosen = EssentialsUi.choice("aimFollow", FOLLOW_NAMES, new String[]{"Locked on", "A little lag", "Slow and calm"}, nearest(FOLLOW, k.smoothing), WIDTH);
      if (chosen >= 0) {
         float v = FOLLOW[chosen];
         update.accept(f -> ((AimKeyframe)f).smoothing = v);
      }

      label("Dolly zoom");
      if (ImGui.checkbox("##fbeDollySimple", k.dolly)) {
         boolean v = !k.dolly;
         float h = AimCamera.currentViewHeight();
         update.accept(f -> {
            ((AimKeyframe)f).dolly = v;
            if (v) {
               ((AimKeyframe)f).dollyHeight = h;
            }
         });
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Same size, background stretches (Vertigo shot)"));
      ImGui.spacing();
      hint("Looks at them for the whole track");
   }

   private static int nearest(float[] values, float v) {
      int best = 0;

      for (int i = 1; i < values.length; i++) {
         if (Math.abs(v - values[i]) < Math.abs(v - values[best])) {
            best = i;
         }
      }

      return best;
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
}
