package com.flashbackessentials.pov;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.CustomPayload.Id;
import net.minecraft.util.Identifier;

public record PovPayload(PovState state) implements CustomPayload {
   public static final Id<PovPayload> ID = new Id<>(Identifier.of("flashbacktext", "pov_state"));
   public static final PacketCodec<RegistryByteBuf, PovPayload> CODEC = PacketCodec.of(
      (payload, buf) -> payload.state.write(buf), buf -> new PovPayload(PovState.read(buf))
   );

   @Override
   public Id<? extends CustomPayload> getId() {
      return ID;
   }
}
