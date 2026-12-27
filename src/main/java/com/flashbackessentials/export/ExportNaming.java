package com.flashbackessentials.export;

import com.flashbackessentials.EssentialsSettings;
import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.playback.ReplayServer;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;

public final class ExportNaming {
   private ExportNaming() {
   }

   public static String sceneName() {
      EditorState state = EditorStateManager.getCurrent();
      if (state == null) {
         return "Replay";
      } else {
         long stamp = state.acquireRead();

         String var4;
         try {
            EditorScene scene = state.getCurrentScene(stamp);
            var4 = scene != null && scene.name != null && !scene.name.isBlank() ? scene.name.trim() : "Scene";
         } finally {
            state.release(stamp);
         }

         return var4;
      }
   }

   private static String key() {
      ReplayServer server = Flashback.getReplayServer();
      String replay = server != null && server.getMetadata() != null && server.getMetadata().replayIdentifier != null
         ? server.getMetadata().replayIdentifier.toString()
         : "replay";
      return replay + "/" + sceneName();
   }

   public static int nextJob() {
      return EssentialsSettings.get().jobNumbers.getOrDefault(key(), 0) + 1;
   }

   public static String nextName() {
      return safe(sceneName()) + " - Job " + nextJob();
   }

   public static synchronized void commit(String usedName) {
      String key = key();
      int next = EssentialsSettings.get().jobNumbers.getOrDefault(key, 0) + 1;
      String prefix = safe(sceneName()) + " - Job ";
      if (usedName != null && usedName.startsWith(prefix)) {
         try {
            next = Math.max(next, Integer.parseInt(usedName.substring(prefix.length()).trim()));
         } catch (NumberFormatException var5) {
         }
      }

      EssentialsSettings.get().jobNumbers.put(key, next);
      EssentialsSettings.changed();
   }

   public static String safe(String name) {
      String s = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();

      while (s.endsWith(".")) {
         s = s.substring(0, s.length() - 1);
      }

      return s.isEmpty() ? "Scene" : s;
   }
}
