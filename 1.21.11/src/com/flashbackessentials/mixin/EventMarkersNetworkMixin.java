package com.flashbackessentials.mixin;

import com.flashbackessentials.markers.EventMarkers;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.network.packet.s2c.play.EntityDamageS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ClientPlayNetworkHandler.class})
public abstract class EventMarkersNetworkMixin {
   @Shadow
   private ClientWorld world;

   @Inject(
      method = {"onEntityStatus"},
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/network/NetworkThreadUtils;forceMainThread(Lnet/minecraft/network/packet/Packet;Lnet/minecraft/network/listener/PacketListener;Lnet/minecraft/network/PacketApplyBatcher;)V",
         shift = Shift.AFTER
      )}
   )
   private void flashbackessentials$status(EntityStatusS2CPacket packet, CallbackInfo ci) {
      try {
         if (this.world != null) {
            EventMarkers.onStatus(packet.getEntity(this.world), packet.getStatus());
         }
      } catch (Throwable var4) {
      }
   }

   @Inject(
      method = {"onEntityDamage"},
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/network/NetworkThreadUtils;forceMainThread(Lnet/minecraft/network/packet/Packet;Lnet/minecraft/network/listener/PacketListener;Lnet/minecraft/network/PacketApplyBatcher;)V",
         shift = Shift.AFTER
      )}
   )
   private void flashbackessentials$damage(EntityDamageS2CPacket packet, CallbackInfo ci) {
      try {
         if (this.world != null) {
            EventMarkers.onDamaged(this.world.getEntityById(packet.entityId()), packet.createDamageSource(this.world));
         }
      } catch (Throwable var4) {
      }
   }
}
