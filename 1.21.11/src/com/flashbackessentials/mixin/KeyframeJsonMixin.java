package com.flashbackessentials.mixin;

import com.flashbackessentials.TextKeyframe;
import com.flashbackessentials.camera.AimKeyframe;
import com.flashbackessentials.dof.DofKeyframe;
import com.flashbackessentials.mount.MountKeyframe;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.Keyframe.TypeAdapter;
import java.lang.reflect.Type;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {TypeAdapter.class},
   remap = false
)
public class KeyframeJsonMixin {
   @Inject(
      method = {"deserialize(Lcom/google/gson/JsonElement;Ljava/lang/reflect/Type;Lcom/google/gson/JsonDeserializationContext;)Lcom/moulberry/flashback/keyframe/Keyframe;"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void flashbacktext$read(JsonElement json, Type type, JsonDeserializationContext context, CallbackInfoReturnable<Keyframe> cir) {
      if (json.isJsonObject()) {
         JsonObject object = json.getAsJsonObject();
         boolean text = object.has("type") && "flashbacktext:text".equals(object.get("type").getAsString());
         if (object.has("type") && "flashbackessentials:camera_aim".equals(object.get("type").getAsString())) {
            cir.setReturnValue(AimKeyframe.read(object, context));
            return;
         }

         if (object.has("type") && "flashbackessentials:depth_of_field".equals(object.get("type").getAsString())) {
            cir.setReturnValue(DofKeyframe.read(object, context));
            return;
         }

         if (object.has("type") && "flashbacktext:camera_mount".equals(object.get("type").getAsString())) {
            cir.setReturnValue(MountKeyframe.read(object, context));
            return;
         }

         if (text || TextKeyframe.looksLikeOldText(object)) {
            cir.setReturnValue(TextKeyframe.read(object, context));
         }
      }
   }

   @Inject(
      method = {"serialize(Lcom/moulberry/flashback/keyframe/Keyframe;Ljava/lang/reflect/Type;Lcom/google/gson/JsonSerializationContext;)Lcom/google/gson/JsonElement;"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void flashbacktext$write(Keyframe src, Type type, JsonSerializationContext context, CallbackInfoReturnable<JsonElement> cir) {
      if (src instanceof AimKeyframe aim) {
         JsonObject object = aim.toJson();
         object.add("interpolation_type", context.serialize(aim.interpolationType()));
         cir.setReturnValue(object);
      } else if (src instanceof DofKeyframe dof) {
         JsonObject object = dof.toJson();
         object.add("interpolation_type", context.serialize(dof.interpolationType()));
         cir.setReturnValue(object);
      } else if (src instanceof MountKeyframe mount) {
         JsonObject object = mount.toJson();
         object.add("interpolation_type", context.serialize(mount.interpolationType()));
         cir.setReturnValue(object);
      } else {
         if (src instanceof TextKeyframe text) {
            JsonObject object = text.toJson();
            object.add("interpolation_type", context.serialize(text.interpolationType()));
            cir.setReturnValue(object);
         }
      }
   }
}
