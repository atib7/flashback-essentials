package com.flashbackessentials.pov;

import com.flashbackessentials.FlashbackEssentials;
import com.moulberry.flashback.action.Action;
import com.moulberry.flashback.playback.ReplayPlayer;
import com.moulberry.flashback.playback.ReplayServer;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.util.Identifier;

public final class PovAction implements Action {
   public static final PovAction INSTANCE = new PovAction();
   public static final Identifier ID = Identifier.of("flashbackessentials", "action/pov_optional");
   public static final Identifier[] OLD_IDS = new Identifier[]{Identifier.of("flashbacktext", "pov"), Identifier.of("flashbackpov", "pov")};
   private static WeakReference<ReplayServer> stateServer = new WeakReference<>(null);
   private static final Map<UUID, PovState> STATES = new HashMap<>();
   private static boolean warned;

   private PovAction() {
   }

   @Override
   public Identifier name() {
      return ID;
   }

   @Override
   public void handle(ReplayServer server, RegistryByteBuf buf) {
      PovUpdate update;
      try {
         update = PovUpdate.read(buf);
      } catch (Throwable var10) {
         if (!warned) {
            warned = true;
            FlashbackEssentials.LOGGER.warn("Skipping POV data that couldn't be read", var10);
         }

         buf.skipBytes(buf.readableBytes());
         return;
      }

      if (update != null) {
         if (stateServer.get() != server) {
            stateServer = new WeakReference<>(server);
            STATES.clear();
         }

         PovState state = update.applyTo(STATES.get(update.player));
         PovExtra extra = PovExtraAction.take(update.player);
         if (extra != null) {
            extra.applyTo(state);
         }

         PovMore more = PovMoreAction.take(update.player);
         if (more != null) {
            more.applyTo(state);
         }

         state.tick = server.getReplayTick();
         STATES.put(update.player, state);
         PovPayload payload = new PovPayload(state.copy());

         for (ReplayPlayer viewer : server.getReplayViewers()) {
            ServerPlayNetworking.send(viewer, payload);
         }
      }
   }
}
