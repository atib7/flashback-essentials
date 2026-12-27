package com.flashbackessentials.mount;

import com.flashbackessentials.ui.EssentialsUi;
import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.playback.ReplayServer;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorSceneHistoryAction;
import com.moulberry.flashback.state.EditorSceneHistoryEntry;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import com.moulberry.flashback.state.KeyframeTrack;
import com.moulberry.flashback.state.EditorSceneHistoryAction.AddTrack;
import com.moulberry.flashback.state.EditorSceneHistoryAction.RemoveKeyframe;
import com.moulberry.flashback.state.EditorSceneHistoryAction.RemoveTrack;
import com.moulberry.flashback.state.EditorSceneHistoryAction.SetKeyframe;
import imgui.moulberry90.ImGui;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

public final class MountActions {
   private MountActions() {
   }

   public static void entityPopup(Entity entity) {
      ImGui.separator();
      if (ImGui.button("\ue04b  Mount camera")) {
         mountOn(entity);
         ImGui.closeCurrentPopup();
      }

      ImGui.setItemTooltip(EssentialsUi.esc("Ride on " + entity.getName().getString() + " for 10 s from the playhead"));
   }

   public static void mountOn(Entity entity) {
      EditorState state = EditorStateManager.getCurrent();
      ReplayServer server = Flashback.getReplayServer();
      if (state != null && server != null) {
         int start = server.getReplayTick();
         int end = Math.max(start + 1, Math.min(server.getTotalReplayTicks(), start + 200));
         MountKeyframe keyframe = new MountKeyframe();
         MountPresets.apply(keyframe, entity instanceof PlayerEntity ? 0 : (entity instanceof LivingEntity ? 1 : 4));
         MountPresets.target(keyframe, entity);
         long stamp = state.acquireWrite();

         try {
            EditorScene scene = state.getCurrentScene(stamp);
            List<EditorSceneHistoryAction> undo = new ArrayList<>();
            List<EditorSceneHistoryAction> redo = new ArrayList<>();
            int trackIndex = -1;

            for (int i = 0; i < scene.keyframeTracks.size(); i++) {
               if (scene.keyframeTracks.get(i).keyframeType == MountKeyframeType.INSTANCE) {
                  trackIndex = i;
                  break;
               }
            }

            if (trackIndex < 0) {
               trackIndex = scene.keyframeTracks.size();
               redo.add(new AddTrack(MountKeyframeType.INSTANCE, trackIndex));
               undo.add(new RemoveTrack(MountKeyframeType.INSTANCE, trackIndex));
            } else {
               KeyframeTrack track = scene.keyframeTracks.get(trackIndex);
               track.enabled = true;

               for (int tick : new int[]{start, end}) {
                  Keyframe old = track.keyframesByTick.get(tick);
                  undo.add(
                     (EditorSceneHistoryAction)(old != null
                        ? new SetKeyframe(MountKeyframeType.INSTANCE, trackIndex, tick, old.copy())
                        : new RemoveKeyframe(MountKeyframeType.INSTANCE, trackIndex, tick))
                  );
               }
            }

            redo.add(new SetKeyframe(MountKeyframeType.INSTANCE, trackIndex, start, keyframe));
            redo.add(new SetKeyframe(MountKeyframeType.INSTANCE, trackIndex, end, keyframe.copy()));
            scene.push(new EditorSceneHistoryEntry(undo, redo, "Mount camera on " + entity.getName().getString()));
         } finally {
            state.release(stamp);
         }

         state.markDirty();
      }
   }
}
