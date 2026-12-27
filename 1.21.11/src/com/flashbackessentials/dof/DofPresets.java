package com.flashbackessentials.dof;

import com.flashbackessentials.presets.PresetDropdown;
import com.flashbackessentials.presets.PresetStore;
import com.google.gson.JsonObject;
import com.moulberry.flashback.keyframe.Keyframe;
import java.util.List;
import java.util.function.Consumer;

public final class DofPresets {
   private static DofKeyframe editing;
   private static Consumer<Consumer<Keyframe>> update;
   public static final String DEFAULT = "Cinematic";
   static final List<PresetDropdown.BuiltIn> BUILT_IN = List.of(
      new PresetDropdown.BuiltIn("Portrait", "f/1.8, creamy background, subject pops", lens(1.8F, 4.0F, 0, 1.0F, 0.35F, 0.0F)),
      new PresetDropdown.BuiltIn("Cinematic", "f/2.8, the classic movie look", lens(2.8F, 3.0F, 8, 1.0F, 0.3F, 0.0F)),
      new PresetDropdown.BuiltIn("Anamorphic", "f/2, tall oval bokeh, widescreen blockbuster", lens(2.0F, 3.5F, 0, 1.8F, 0.5F, 0.0F)),
      new PresetDropdown.BuiltIn("Documentary", "f/5.6, natural, background a little soft", lens(5.6F, 2.0F, 6, 1.0F, 0.1F, 0.0F)),
      new PresetDropdown.BuiltIn("Deep focus", "f/16, nearly everything sharp", lens(16.0F, 1.5F, 6, 1.0F, 0.0F, 0.0F)),
      new PresetDropdown.BuiltIn("Macro close-up", "f/1.2, a thin slice in focus", lens(1.2F, 6.0F, 0, 1.0F, 0.3F, 0.0F)),
      new PresetDropdown.BuiltIn("Dreamy", "f/1.4, glowing bokeh, music video", lens(1.4F, 4.5F, 0, 1.0F, 0.9F, 0.0F)),
      new PresetDropdown.BuiltIn("Tilt-shift miniature", "a sharp band, the world looks like a model", lens(2.8F, 5.0F, 0, 1.0F, 0.2F, 1.0F))
   );
   public static final PresetDropdown DROPDOWN = new PresetDropdown(
      "flashbackessentialsDofLooks",
      "Lens looks",
      '\ue3af',
      new PresetStore("depth-of-field-presets.json", "lens"),
      () -> BUILT_IN,
      new PresetDropdown.Handler() {
         @Override
         public JsonObject capture() {
            return DofPresets.editing == null ? new JsonObject() : DofKeyframe.lensJson(DofPresets.editing);
         }

         @Override
         public void apply(JsonObject data) {
            if (DofPresets.update != null) {
               DofPresets.update.accept(f -> DofKeyframe.readLens(data, (DofKeyframe)f));
            }
         }

         @Override
         public Boolean matches(JsonObject data) {
            if (DofPresets.editing == null) {
               return null;
            } else {
               DofKeyframe k = new DofKeyframe();
               DofKeyframe.copyLens(DofPresets.editing, k);
               DofKeyframe.readLens(data, k);
               return DofKeyframe.lensJson(k).equals(DofKeyframe.lensJson(DofPresets.editing));
            }
         }
      },
      false,
      null,
      "The lens: aperture, bokeh and tilt-shift (not what's in focus)",
      380.0F
   );

   private DofPresets() {
   }

   private static JsonObject lens(float fStop, float maxBlur, int blades, float squeeze, float glow, float tilt) {
      DofKeyframe k = new DofKeyframe();
      k.fStop = fStop;
      k.maxBlur = maxBlur;
      k.blades = blades;
      k.squeeze = squeeze;
      k.glow = glow;
      k.tilt = tilt;
      if (tilt > 0.0F) {
         k.tiltCenter = 0.45F;
         k.tiltWidth = 0.06F;
      }

      return DofKeyframe.lensJson(k);
   }

   static void applyDefault(DofKeyframe k) {
      for (PresetDropdown.BuiltIn b : BUILT_IN) {
         if (b.name().equals("Cinematic")) {
            DofKeyframe.readLens(b.data(), k);
         }
      }
   }

   static void row(DofKeyframe k, Consumer<Consumer<Keyframe>> u, float labelWidth, float width) {
      editing = k;
      update = u;
      DROPDOWN.row(labelWidth, width, "Lens looks used by filmmakers");
   }
}
