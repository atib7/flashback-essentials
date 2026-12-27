package com.flashbackessentials.dof;

import com.flashbackessentials.EssentialsSettings;
import com.flashbackessentials.camera.World;
import com.flashbackessentials.ui.EssentialsUi;
import com.moulberry.flashback.keyframe.Keyframe;
import imgui.moulberry90.ImGui;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;

public final class DofEditor {
   public static final char[] ICONS = new char[]{'\ue1b3'};
   private static float LABEL = 92.0F;
   private static float WIDTH = 340.0F;
   private static final int FAINT = -8753298;
   private static final int WARN = -11553537;
   private static final String[] FOCUS_NAMES = new String[]{"Subject", "Distance", "Auto"};
   private static final String[] FOCUS_TIPS = new String[]{
      "A player or entity, followed as they move", "A fixed distance from the camera", "Whatever is in the middle of the picture, like a camera's autofocus"
   };
   private static final float[] HEIGHTS = new float[]{0.1F, 0.55F, 0.9F};
   private static final String[] HEIGHT_NAMES = new String[]{"Feet", "Body", "Eyes"};
   private static final int[] BLADES = new int[]{0, 5, 6, 8};
   private static final String[] BLADE_NAMES = new String[]{"Round", "5 blades", "6 blades", "8 blades"};
   private static final String[] QUALITY_NAMES = new String[]{"Fast", "Normal", "Best"};

   private DofEditor() {
   }

   static void draw(DofKeyframe k, Consumer<Consumer<Keyframe>> update) {
      LABEL = EssentialsUi.px(92.0F);
      WIDTH = EssentialsUi.px(340.0F);
      boolean advanced = EssentialsUi.keyframeHeader("dof", "\ue3b4  Depth of Field", k, update, LABEL + WIDTH);
      DofPresets.row(k, update, LABEL, WIDTH);
      EssentialsUi.label("Focus on", LABEL);
      int chosen = EssentialsUi.choice("dofFocus", FOCUS_NAMES, FOCUS_TIPS, k.focus, WIDTH);
      if (chosen >= 0 && chosen != k.focus) {
         float here = (float)DepthOfField.centreDistance(MinecraftClient.getInstance().gameRenderer.getCamera());
         update.accept(f -> {
            DofKeyframe d = (DofKeyframe)f;
            d.focus = chosen;
            if (chosen == 1 && d.entity.isEmpty()) {
               d.distance = here;
            }
         });
      }

      if (k.focus == 0) {
         subject(k, update, advanced);
      } else if (k.focus == 1) {
         distance(k, update);
      } else if (advanced) {
         EssentialsUi.label("Catch up", LABEL);
         ImGui.setNextItemWidth(WIDTH);
         float[] speed = new float[]{k.autoSpeed};
         if (ImGui.sliderFloat("##fbeDofAuto", speed, 0.0F, 2.0F, k.autoSpeed < 0.01F ? "Instantly" : "In %.2f s")) {
            float v = speed[0] < 0.01F ? 0.0F : speed[0];
            update.accept(f -> ((DofKeyframe)f).autoSpeed = v);
         }

         ImGui.setItemTooltip(EssentialsUi.esc("How fast autofocus follows when something else comes into the middle"));
      }

      EssentialsUi.label("Aperture", LABEL);
      ImGui.setNextItemWidth(WIDTH);
      float[] stops = new float[]{DofKeyframe.stops(k)};
      if (ImGui.sliderFloat("##fbeDofAperture", stops, 0.5F, 8.9F, fNumber(k.fStop))) {
         float v = (float)Math.pow(2.0, stops[0] / 2.0F);
         update.accept(f -> ((DofKeyframe)f).fStop = Math.round(v * 10.0F) / 10.0F);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Lower = blurrier background, like a real lens (f/1.4 very soft, f/16 almost all sharp)"));
      if (advanced) {
         lens(k, update);
      }

      EssentialsUi.label("Show focus", LABEL);
      EssentialsSettings s = EssentialsSettings.get();
      if (ImGui.checkbox("##fbeDofShowFocus", s.dofShowFocus)) {
         s.dofShowFocus = !s.dofShowFocus;
         EssentialsSettings.changed();
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Green is sharp, orange is blurred in front, blue is blurred behind. Editor only, never in exports"));
      if (advanced) {
         ImGui.sameLine(0.0F, EssentialsUi.px(16.0F));
         if (ImGui.checkbox("Keep Text sharp##fbeDofText", s.dofKeepTextSharp)) {
            s.dofKeepTextSharp = !s.dofKeepTextSharp;
            EssentialsSettings.changed();
         }

         ImGui.setItemTooltip(EssentialsUi.esc("Text tracks aren't blurred (off: Text blurs like the rest of the world)"));
         EssentialsUi.label("Preview", LABEL);
         int q = EssentialsUi.choice(
            "dofQuality",
            QUALITY_NAMES,
            new String[]{"Smoothest editing", "Good balance", "What the export looks like"},
            Math.max(0, Math.min(2, s.dofQuality)),
            WIDTH
         );
         if (q >= 0) {
            s.dofQuality = q;
            EssentialsSettings.changed();
         }

         EssentialsUi.hint("Exports always use Best", LABEL);
      }

      ImGui.spacing();
      status();
      ImGui.separator();
   }

   private static void subject(DofKeyframe k, Consumer<Consumer<Keyframe>> update, boolean advanced) {
      EssentialsUi.label("Subject", LABEL);
      Entity current = World.find(k.entity);
      String preview = k.entity.isEmpty() ? "Choose an entity..." : (current != null ? World.name(current) : k.entityName + "  (not here right now)");
      ImGui.setNextItemWidth(WIDTH);
      if (ImGui.beginCombo("##fbeDofEntity", preview)) {
         for (Entity e : World.pickable()) {
            if (ImGui.selectable(World.name(e) + "##" + World.uuid(e), World.uuid(e).equals(k.entity))) {
               String uuid = World.uuid(e);
               String name = World.name(e);
               float distance = (float)DepthOfField.subjectDistance(e, k.focusHeight);
               update.accept(f -> {
                  DofKeyframe d = (DofKeyframe)f;
                  d.entity = uuid;
                  d.entityName = name;
                  d.distance = distance;
               });
            }
         }

         ImGui.endCombo();
      }

      EssentialsUi.label("Focus at", LABEL);
      if (advanced) {
         ImGui.setNextItemWidth(WIDTH);
         float[] height = new float[]{k.focusHeight * 100.0F};
         if (ImGui.sliderFloat("##fbeDofHeight", height, 0.0F, 100.0F, height[0] < 5.0F ? "Feet" : (height[0] > 95.0F ? "Top of the head" : "%.0f%% up"))) {
            float v = height[0] / 100.0F;
            update.accept(f -> ((DofKeyframe)f).focusHeight = v);
         }
      } else {
         int at = EssentialsUi.choice("dofHeight", HEIGHT_NAMES, null, nearest(HEIGHTS, k.focusHeight), WIDTH);
         if (at >= 0) {
            float v = HEIGHTS[at];
            update.accept(f -> ((DofKeyframe)f).focusHeight = v);
         }
      }
   }

   private static void distance(DofKeyframe k, Consumer<Consumer<Keyframe>> update) {
      EssentialsUi.label("Distance", LABEL);
      float button = EssentialsUi.px(150.0F);
      ImGui.setNextItemWidth(WIDTH - button - EssentialsUi.px(4.0F));
      float[] distance = new float[]{k.distance};
      if (ImGui.dragFloat("##fbeDofDistance", distance, 0.05F, 0.1F, 512.0F, "%.1f blocks")) {
         float v = Math.max(0.1F, distance[0]);
         update.accept(f -> ((DofKeyframe)f).distance = v);
      }

      ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
      if (ImGui.button("\ue1b3  Middle of picture##fbeDofHere", button, 0.0F)) {
         float v = (float)DepthOfField.centreDistance(MinecraftClient.getInstance().gameRenderer.getCamera());
         update.accept(f -> ((DofKeyframe)f).distance = Math.round(v * 10.0F) / 10.0F);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Focus on whatever is in the middle of the picture now"));
   }

   private static void lens(DofKeyframe k, Consumer<Consumer<Keyframe>> update) {
      EssentialsUi.label("Most blur", LABEL);
      ImGui.setNextItemWidth(WIDTH);
      float[] max = new float[]{k.maxBlur};
      if (ImGui.sliderFloat("##fbeDofMax", max, 0.5F, 10.0F, "%.1f%% of the picture")) {
         float v = max[0];
         update.accept(f -> ((DofKeyframe)f).maxBlur = v);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("How blurry the far background and close foreground can get"));
      EssentialsUi.label("Bokeh", LABEL);
      int blade = EssentialsUi.choice(
         "dofBlades",
         BLADE_NAMES,
         new String[]{"Round discs, like a modern lens", "Pentagons, like a cheap or vintage lens", "Hexagons", "Octagons, like most cinema lenses"},
         indexOf(BLADES, k.blades),
         WIDTH
      );
      if (blade >= 0) {
         int v = BLADES[blade];
         update.accept(f -> ((DofKeyframe)f).blades = v);
      }

      EssentialsUi.label("Anamorphic", LABEL);
      ImGui.setNextItemWidth(WIDTH);
      float[] squeeze = new float[]{k.squeeze};
      if (ImGui.sliderFloat("##fbeDofSqueeze", squeeze, 1.0F, 2.5F, k.squeeze < 1.02F ? "Off (round)" : "%.2fx taller ovals")) {
         float v = squeeze[0] < 1.02F ? 1.0F : squeeze[0];
         update.accept(f -> ((DofKeyframe)f).squeeze = v);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Oval bokeh like widescreen movie lenses"));
      EssentialsUi.label("Glow", LABEL);
      ImGui.setNextItemWidth(WIDTH);
      float[] glow = new float[]{k.glow * 100.0F};
      if (ImGui.sliderFloat("##fbeDofGlow", glow, 0.0F, 100.0F, glow[0] < 1.0F ? "Off" : "%.0f%%")) {
         float v = glow[0] / 100.0F;
         update.accept(f -> ((DofKeyframe)f).glow = v);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Bright points (torches, lanterns, the sun) bloom into bokeh discs"));
      EssentialsUi.label("Blur", LABEL);
      if (ImGui.checkbox("In front too##fbeDofFront", k.foreground)) {
         boolean v = !k.foreground;
         update.accept(f -> ((DofKeyframe)f).foreground = v);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Things closer than the focus get blurred too, like a real lens"));
      ImGui.sameLine(0.0F, EssentialsUi.px(16.0F));
      if (ImGui.checkbox("Zoom blurs more##fbeDofZoom", k.zoom)) {
         boolean v = !k.zoom;
         update.accept(f -> ((DofKeyframe)f).zoom = v);
      }

      ImGui.setItemTooltip(EssentialsUi.esc("A lower FOV blurs more, like a telephoto lens (off: the same at any FOV)"));
      EssentialsUi.label("Tilt-shift", LABEL);
      ImGui.setNextItemWidth(WIDTH);
      float[] tilt = new float[]{k.tilt * 100.0F};
      if (ImGui.sliderFloat("##fbeDofTilt", tilt, 0.0F, 100.0F, tilt[0] < 1.0F ? "Off" : "%.0f%%")) {
         float v = tilt[0] / 100.0F;
         update.accept(f -> ((DofKeyframe)f).tilt = v);
      }

      ImGui.setItemTooltip(
         EssentialsUi.esc("A sharp band across the picture, the rest blurred: makes the world look like a tiny model. Best from high up looking down")
      );
      if (k.tilt > 0.005F) {
         EssentialsUi.label("Band", LABEL);
         float third = (WIDTH - EssentialsUi.px(8.0F)) / 3.0F;
         ImGui.setNextItemWidth(third);
         float[] centre = new float[]{k.tiltCenter * 100.0F};
         if (ImGui.sliderFloat("##fbeDofTiltCentre", centre, 0.0F, 100.0F, "%.0f%% up")) {
            float v = centre[0] / 100.0F;
            update.accept(f -> ((DofKeyframe)f).tiltCenter = v);
         }

         ImGui.setItemTooltip(EssentialsUi.esc("Where the sharp band is"));
         ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
         ImGui.setNextItemWidth(third);
         float[] width = new float[]{k.tiltWidth * 200.0F};
         if (ImGui.sliderFloat("##fbeDofTiltWidth", width, 0.0F, 80.0F, "%.0f%% tall")) {
            float v = width[0] / 200.0F;
            update.accept(f -> ((DofKeyframe)f).tiltWidth = v);
         }

         ImGui.setItemTooltip(EssentialsUi.esc("How tall the sharp band is"));
         ImGui.sameLine(0.0F, EssentialsUi.px(4.0F));
         ImGui.setNextItemWidth(third);
         float[] angle = new float[]{k.tiltAngle};
         if (ImGui.sliderFloat("##fbeDofTiltAngle", angle, -90.0F, 90.0F, "%.0f°")) {
            float v = angle[0];
            update.accept(f -> ((DofKeyframe)f).tiltAngle = v);
         }

         ImGui.setItemTooltip(EssentialsUi.esc("Turn the band"));
      }
   }

   private static void status() {
      int color = -8753298;
      String text;
      if (DepthOfField.blocked != null) {
         text = DepthOfField.blocked;
         color = -11553537;
      } else if (!Double.isNaN(DepthOfField.lastFocus)) {
         text = String.format(Locale.ROOT, "In focus: %.1f blocks away. Two keyframes with different focus make a focus pull", DepthOfField.lastFocus);
      } else {
         text = "Blurs what's out of focus from the track's first keyframe to its last";
      }

      ImGui.pushStyleColor(0, color);
      ImGui.pushTextWrapPos(LABEL + WIDTH);
      ImGui.textWrapped(EssentialsUi.esc(text));
      if (PackDof.status != null) {
         ImGui.textWrapped(EssentialsUi.esc(PackDof.status));
      }

      ImGui.popTextWrapPos();
      ImGui.popStyleColor();
   }

   static String fNumber(float fStop) {
      float rounded = fStop >= 10.0F ? Math.round(fStop) : Math.round(fStop * 10.0F) / 10.0F;
      String n = rounded == Math.floor(rounded) ? String.valueOf((int)rounded) : String.valueOf(rounded);
      return "f/" + n;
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

   private static int indexOf(int[] values, int v) {
      for (int i = 0; i < values.length; i++) {
         if (values[i] == v) {
            return i;
         }
      }

      return -1;
   }
}
