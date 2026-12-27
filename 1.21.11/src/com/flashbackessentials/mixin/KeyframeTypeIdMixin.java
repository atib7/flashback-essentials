package com.flashbackessentials.mixin;

import com.flashbackessentials.FlashbackEssentials;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.moulberry.flashback.keyframe.KeyframeType;
import com.moulberry.flashback.keyframe.KeyframeRegistry.TypeAdapter;
import java.lang.reflect.Type;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {TypeAdapter.class},
   remap = false
)
public class KeyframeTypeIdMixin {
   @Inject(
      method = {"deserialize(Lcom/google/gson/JsonElement;Ljava/lang/reflect/Type;Lcom/google/gson/JsonDeserializationContext;)Lcom/moulberry/flashback/keyframe/KeyframeType;"},
      at = {@At("HEAD")},
      remap = false
   )
   private void flashbacktext$ensureRegistered(JsonElement json, Type type, JsonDeserializationContext context, CallbackInfoReturnable<KeyframeType<?>> cir) {
      FlashbackEssentials.registerTextElement();
   }
}
