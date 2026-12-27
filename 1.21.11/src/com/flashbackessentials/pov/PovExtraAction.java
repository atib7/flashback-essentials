package com.flashbackessentials.pov;

import com.flashbackessentials.FlashbackEssentials;
import com.moulberry.flashback.action.Action;
import com.moulberry.flashback.playback.ReplayServer;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.util.Identifier;

public final class PovExtraAction implements Action {
   public static final PovExtraAction INSTANCE = new PovExtraAction();
   public static final Identifier ID = Identifier.of("flashbackessentials", "action/pov_extra_optional");
   private static final Map<UUID, PovExtra> PENDING = new HashMap<>();
   private static WeakReference<ReplayServer> pendingServer = new WeakReference<>(null);
   private static boolean warned;

   private PovExtraAction() {
   }

   @Override
   public Identifier name() {
      return ID;
   }

   @Override
   public void handle(ReplayServer server, RegistryByteBuf buf) {
      PovExtra extra;
      try {
         extra = PovExtra.read(buf);
      } catch (Throwable var5) {
         if (!warned) {
            warned = true;
            FlashbackEssentials.LOGGER.warn("Skipping extra POV data that couldn't be read", var5);
         }

         buf.skipBytes(buf.readableBytes());
         return;
      }

      if (pendingServer.get() != server) {
         pendingServer = new WeakReference<>(server);
         PENDING.clear();
      }

      if (extra != null) {
         PENDING.put(extra.player, extra);
      }
   }

   static PovExtra take(UUID player) {
      return PENDING.remove(player);
   }
}
