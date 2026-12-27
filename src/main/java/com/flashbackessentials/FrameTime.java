package com.flashbackessentials;

import com.flashbackessentials.mixin.EditorStateAccessor;
import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.playback.ReplayServer;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.RealTimeMapping;
import org.jetbrains.annotations.Nullable;

public final class FrameTime {
   private static final boolean DEBUG = Boolean.getBoolean("flashbacktext.debugTiming");
   private static EditorState appliedState;
   private static double appliedTick;
   private static long appliedNanos;

   private FrameTime() {
   }

   public static void applied(EditorState state, float tick) {
      appliedState = state;
      appliedTick = tick;
      appliedNanos = System.nanoTime();
   }

   public static double tick(EditorState state) {
      if (Flashback.isExporting()) {
         return Flashback.EXPORT_JOB.getSettings().startTick() + Flashback.EXPORT_JOB.getCurrentTickDouble();
      } else {
         ReplayServer server = Flashback.getReplayServer();
         if (server == null) {
            return Double.NaN;
         } else if (!server.replayPaused && appliedState == state && System.nanoTime() - appliedNanos < 250000000L) {
            if (DEBUG) {
               FlashbackEssentials.LOGGER
                  .info(
                     "[timing] camera tick {} / clock now {} / difference {} ticks",
                     String.format("%.4f", appliedTick),
                     String.format("%.4f", server.getPartialReplayTick()),
                     String.format("%+.4f", server.getPartialReplayTick() - appliedTick)
                  );
            }

            return appliedTick;
         } else {
            return server.getPartialReplayTick();
         }
      }
   }

   @Nullable
   public static RealTimeMapping realTime(EditorState state) {
      return ((EditorStateAccessor)state).flashbacktext$realTimeMapping();
   }
}
