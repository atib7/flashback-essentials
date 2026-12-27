package com.flashbackessentials.camera;

import com.flashbackessentials.Features;
import com.flashbackessentials.mount.MountKeyframeType;
import com.flashbackessentials.presets.PresetStore;
import com.flashbackessentials.ui.EssentialsUi;
import com.google.gson.JsonObject;
import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.editor.ui.ImGuiHelper;
import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.impl.CameraKeyframe;
import com.moulberry.flashback.keyframe.types.CameraKeyframeType;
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
import imgui.moulberry90.type.ImString;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.entity.Entity;
import org.joml.Vector3d;

public final class ShotsBar {
   private static final PresetStore SHOTS = new PresetStore("camera-shots.json", "shot");
   private static final ImString rename = ImGuiHelper.createResizableImString("");
   private static String targetUuid;
   private static boolean addKeyframe = true;

   private ShotsBar() {
   }

   public static void saveButton() {
      if (Features.SHOTS.on()) {
         Entity target = target();
         ImGui.beginDisabled(target == null);
         if (ImGui.menuItem("\ue161  Save shot##fbeShotSaveBar") && target != null) {
            save(target);
         }

         ImGui.endDisabled();
         ImGui.setItemTooltip(EssentialsUi.esc(target == null ? "Save camera spot (nobody here)" : "Save camera spot, relative to " + World.name(target)));
      }
   }

   public static void panel() {
      menu(target());
   }

   private static Entity target() {
      Entity e = targetUuid == null ? null : World.find(targetUuid);
      if (e == null) {
         e = MountKeyframeType.guessEntity();
         targetUuid = e == null ? null : World.uuid(e);
      }

      return e;
   }

   private static void menu(Entity target) {
      ImGui.alignTextToFramePadding();
      ImGui.textDisabled("Relative to");
      ImGui.sameLine(EssentialsUi.px(80.0F));
      ImGui.setNextItemWidth(-1.0F);
      if (ImGui.beginCombo("##fbeShotTarget", target == null ? "Nobody here" : World.name(target))) {
         for (Entity e : World.pickable()) {
            if (ImGui.selectable(World.name(e) + "##" + World.uuid(e), target != null && World.uuid(e).equals(World.uuid(target)))) {
               targetUuid = World.uuid(e);
            }
         }

         ImGui.endCombo();
      }

      ImGui.beginDisabled(target == null);
      if (ImGui.button("\ue161  Save camera spot##fbeShotSave", -1.0F, ImGui.getFrameHeight() * 1.4F) && target != null) {
         save(target);
      }

      ImGui.endDisabled();
      if (ImGui.checkbox("Add a Camera keyframe too##fbeShotKf", addKeyframe)) {
         addKeyframe = !addKeyframe;
      }

      ImGui.setItemTooltip(EssentialsUi.esc("At the playhead"));
      ImGui.separator();
      List<PresetStore.Preset> list = SHOTS.sorted();
      if (list.isEmpty()) {
         ImGui.textDisabled(EssentialsUi.esc("No shots yet. Move the camera and save."));
      }

      PresetStore.Preset remove = null;

      for (PresetStore.Preset shot : list) {
         if (ImGui.selectable(shot.name + "##fbeShot" + shot.name, false, target == null ? 8 : 0) && target != null) {
            apply(shot, target);
         }

         ImGui.setItemTooltip(EssentialsUi.esc(describe(shot.data) + "\nRight click: rename, delete"));
         if (ImGui.beginPopupContextItem("##fbeShotCtx" + shot.name)) {
            if (ImGui.isWindowAppearing()) {
               rename.set(shot.name);
               ImGui.setKeyboardFocusHere();
            }

            ImGui.setNextItemWidth(EssentialsUi.px(180.0F));
            if (ImGui.inputText("##fbeShotRename", rename, 4160)) {
               String name = rename.get().trim();
               if (!name.isEmpty() && !name.equals(shot.name) && SHOTS.rename(shot, name)) {
                  say("Renamed to \"" + name + "\"");
               }

               ImGui.closeCurrentPopup();
            }

            ImGui.setItemTooltip(EssentialsUi.esc("Rename, Enter to save"));
            if (ImGui.menuItem("\ue872  Delete##fbeShotDel")) {
               remove = shot;
            }

            ImGui.endPopup();
         }
      }

      if (remove != null) {
         SHOTS.delete(remove);
         say("Deleted \"" + remove.name + "\"");
      }
   }

   private static void say(String text) {
      ReplayUI.setInfoOverlay(text);
   }

   private static void save(Entity target) {
      double[] cam = World.freeCamera();
      if (cam != null) {
         if (World.spectating()) {
            say("Stop spectating first");
         } else {
            float partial = World.partial();
            Vector3d base = World.position(target, partial);
            double yaw = Math.toRadians(World.yaw(target, partial));
            double dx = cam[0] - base.x;
            double dy = cam[1] - base.y;
            double dz = cam[2] - base.z;
            double forward = -Math.sin(yaw) * dx + Math.cos(yaw) * dz;
            double right = -Math.cos(yaw) * dx - Math.sin(yaw) * dz;
            JsonObject o = new JsonObject();
            o.addProperty("right", right);
            o.addProperty("up", dy);
            o.addProperty("forward", forward);
            o.addProperty("yaw", wrap(cam[3] - World.yaw(target, partial)));
            o.addProperty("pitch", cam[4]);
            int n = SHOTS.size() + 1;

            while (SHOTS.find("Shot " + n) != null) {
               n++;
            }

            String name = "Shot " + n;
            SHOTS.put(name, o);
            say("Saved \"" + name + "\"");
         }
      }
   }

   private static void apply(PresetStore.Preset shot, Entity target) {
      JsonObject o = shot.data;
      if (World.spectating()) {
         say("Stop spectating first");
      } else {
         float partial = World.partial();
         Vector3d base = World.position(target, partial);
         float targetYaw = World.yaw(target, partial);
         double yaw = Math.toRadians(targetYaw);
         double right = num(o, "right");
         double up = num(o, "up");
         double forward = num(o, "forward");
         double x = base.x - Math.sin(yaw) * forward - Math.cos(yaw) * right;
         double z = base.z + Math.cos(yaw) * forward - Math.sin(yaw) * right;
         float camYaw = (float)(targetYaw + num(o, "yaw"));
         float camPitch = (float)num(o, "pitch");
         if (!World.moveFreeCamera(x, base.y + up, z, camYaw, camPitch)) {
            say("Couldn't move the camera");
         } else {
            if (addKeyframe) {
               addCameraKeyframe(new Vector3d(x, base.y + up, z), camYaw, camPitch);
            }

            say("Camera at \"" + shot.name + "\"");
         }
      }
   }

   private static void addCameraKeyframe(Vector3d position, float yaw, float pitch) {
      EditorState state = EditorStateManager.getCurrent();
      ReplayServer server = Flashback.getReplayServer();
      if (state != null && server != null) {
         int tick = server.getReplayTick();
         long stamp = state.acquireWrite();

         try {
            EditorScene scene = state.getCurrentScene(stamp);
            List<EditorSceneHistoryAction> undo = new ArrayList<>();
            List<EditorSceneHistoryAction> redo = new ArrayList<>();
            int index = -1;

            for (int i = 0; i < scene.keyframeTracks.size(); i++) {
               KeyframeTrack t = scene.keyframeTracks.get(i);
               if (t.keyframeType == CameraKeyframeType.INSTANCE && t.enabled) {
                  index = i;
                  break;
               }
            }

            if (index < 0) {
               index = scene.keyframeTracks.size();
               redo.add(new AddTrack(CameraKeyframeType.INSTANCE, index));
               undo.add(new RemoveTrack(CameraKeyframeType.INSTANCE, index));
            } else {
               Keyframe old = scene.keyframeTracks.get(index).keyframesByTick.get(tick);
               undo.add(
                  (EditorSceneHistoryAction)(old != null
                     ? new SetKeyframe(CameraKeyframeType.INSTANCE, index, tick, old.copy())
                     : new RemoveKeyframe(CameraKeyframeType.INSTANCE, index, tick))
               );
            }

            redo.add(new SetKeyframe(CameraKeyframeType.INSTANCE, index, tick, new CameraKeyframe(position, yaw, pitch, 0.0F)));
            scene.push(new EditorSceneHistoryEntry(undo, redo, "Camera keyframe from a shot"));
         } finally {
            state.release(stamp);
         }

         state.markDirty();
      }
   }

   private static String describe(JsonObject o) {
      return String.format(Locale.ROOT, "%.1f right, %.1f up, %.1f forward, turned %.0f°", num(o, "right"), num(o, "up"), num(o, "forward"), num(o, "yaw"));
   }

   private static double num(JsonObject o, String key) {
      return o.has(key) ? o.get(key).getAsDouble() : 0.0;
   }

   private static double wrap(double degrees) {
      return (degrees % 360.0 + 540.0) % 360.0 - 180.0;
   }
}
