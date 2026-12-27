package com.flashbackessentials.camera;

import com.flashbackessentials.FrameTime;
import com.flashbackessentials.ui.EssentialsUi;
import com.moulberry.flashback.keyframe.change.KeyframeChange;
import com.moulberry.flashback.keyframe.change.KeyframeChangeCameraPosition;
import com.moulberry.flashback.keyframe.change.KeyframeChangeCameraPositionOrbit;
import com.moulberry.flashback.keyframe.change.KeyframeChangeFov;
import com.moulberry.flashback.keyframe.handler.KeyframeHandler;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import com.moulberry.flashback.state.KeyframeTrack;
import com.moulberry.flashback.state.RealTimeMapping;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImGui;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.joml.Vector3d;

public final class CameraPathPreview {
   private static boolean sideView;
   private static List<Vector3d> path = new ArrayList<>();
   private static List<Vector3d> keyframes = new ArrayList<>();
   private static int pathFrame = -1000;
   private static boolean pathFromOffTracks;
   private static final int BG = -535293424;
   private static final int GRID = 822083583;
   private static final int PATH = -1531840;
   private static final int KEY = -1;
   private static final int CAM = -12602113;
   private static final int YOU = -5197648;
   private static final int PLAYER = -10432416;
   private static final int TEXT = -5858406;

   private CameraPathPreview() {
   }

   private static boolean useDisabled(EditorScene scene) {
      for (KeyframeTrack track : scene.keyframeTracks) {
         if (track.enabled && isCamera(track)) {
            return false;
         }
      }

      return true;
   }

   private static boolean isCamera(KeyframeTrack track) {
      Class<? extends KeyframeChange> type = track.keyframeType.keyframeChangeType();
      return !track.keyframesByTick.isEmpty() && (type == KeyframeChangeCameraPosition.class || type == KeyframeChangeCameraPositionOrbit.class);
   }

   private static boolean counts(KeyframeTrack track, boolean disabled) {
      return track.enabled != disabled;
   }

   private static CameraPathPreview.Capture sample(EditorScene scene, double tick, RealTimeMapping realTime) {
      CameraPathPreview.Capture capture = new CameraPathPreview.Capture();
      boolean disabled = useDisabled(scene);

      for (KeyframeTrack track : scene.keyframeTracks) {
         if (counts(track, disabled)
            && !track.keyframesByTick.isEmpty()
            && track.keyframeType.keyframeChangeType() != null
            && capture.supportsKeyframeChange(track.keyframeType.keyframeChangeType())) {
            KeyframeChange change = track.createKeyframeChange((float)tick, realTime);
            if (change != null) {
               change.apply(capture);
            }
         }
      }

      return capture;
   }

   public static void drawEmbedded() {
      EditorState state = EditorStateManager.getCurrent();
      if (state != null) {
         double now = FrameTime.tick(state);
         RealTimeMapping realTime = FrameTime.realTime(state);
         CameraPathPreview.Capture current = null;
         long stamp = state.acquireRead();

         try {
            EditorScene scene = state.getCurrentScene(stamp);
            if (ImGui.getFrameCount() - pathFrame > 15) {
               pathFrame = ImGui.getFrameCount();
               rebuild(scene, realTime);
            }

            if (!Double.isNaN(now)) {
               current = sample(scene, now, realTime);
            }
         } finally {
            state.release(stamp);
         }

         if (ImGui.radioButton("Top", !sideView)) {
            sideView = false;
         }

         ImGui.sameLine();
         if (ImGui.radioButton("Side", sideView)) {
            sideView = true;
         }

         ImGui.sameLine();
         int n = keyframes.size();
         ImGui.textDisabled(
            EssentialsUi.esc(path.isEmpty() ? "No Camera keyframes" : n + (n == 1 ? " keyframe" : " keyframes") + (pathFromOffTracks ? " (track off)" : ""))
         );
         map(current);
      }
   }

   private static void rebuild(EditorScene scene, RealTimeMapping realTime) {
      path = new ArrayList<>();
      keyframes = new ArrayList<>();
      int first = Integer.MAX_VALUE;
      int last = Integer.MIN_VALUE;
      boolean disabled = useDisabled(scene);
      pathFromOffTracks = disabled;

      for (KeyframeTrack track : scene.keyframeTracks) {
         if (counts(track, disabled) && isCamera(track)) {
            first = Math.min(first, track.keyframesByTick.firstKey());
            last = Math.max(last, track.keyframesByTick.lastKey());

            for (int tick : track.keyframesByTick.keySet()) {
               CameraPathPreview.Capture c = sample(scene, tick, realTime);
               if (c.position != null) {
                  keyframes.add(c.position);
               }
            }
         }
      }

      if (first <= last) {
         int samples = Math.min(400, Math.max(2, (last - first) * 2));

         for (int i = 0; i <= samples; i++) {
            CameraPathPreview.Capture c = sample(scene, first + (last - first) * ((double)i / samples), realTime);
            if (c.position != null) {
               path.add(c.position);
            }
         }
      }
   }

   private static double mx(Vector3d p) {
      return p.x;
   }

   private static double my(Vector3d p) {
      return sideView ? -p.y : p.z;
   }

   private static void map(CameraPathPreview.Capture current) {
      float x0 = ImGui.getCursorScreenPosX();
      float y0 = ImGui.getCursorScreenPosY();
      float size = Math.max(EssentialsUi.px(80.0F), Math.min(ImGui.getContentRegionAvailX(), EssentialsUi.px(300.0F)));
      ImDrawList list = ImGui.getWindowDrawList();
      list.addRectFilled(x0, y0, x0 + size, y0 + size, -535293424, EssentialsUi.px(4.0F));
      double[] you = World.freeCamera();
      Vector3d youPos = you == null ? null : new Vector3d(you[0], you[1], you[2]);
      List<Vector3d> players = World.entityDots();
      double minX = Double.MAX_VALUE;
      double minY = Double.MAX_VALUE;
      double maxX = -Double.MAX_VALUE;
      double maxY = -Double.MAX_VALUE;
      List<Vector3d> fit = new ArrayList<>(path);
      if (current != null && current.position != null) {
         fit.add(current.position);
      }

      if (youPos != null) {
         fit.add(youPos);
      }

      if (fit.isEmpty()) {
         ImGui.dummy(size, size);
         ImGui.textDisabled(EssentialsUi.esc("Add Camera keyframes to see the path."));
      } else {
         for (Vector3d p : fit) {
            minX = Math.min(minX, mx(p));
            maxX = Math.max(maxX, mx(p));
            minY = Math.min(minY, my(p));
            maxY = Math.max(maxY, my(p));
         }

         double span = Math.max(8.0, Math.max(maxX - minX, maxY - minY)) * 1.15;
         double cx = (minX + maxX) / 2.0;
         double cy = (minY + maxY) / 2.0;
         float scale = (float)(size / span);
         double step = span > 200.0 ? 50.0 : 10.0;

         for (double g = Math.floor((cx - span / 2.0) / step) * step; g < cx + span / 2.0; g += step) {
            float sx = (float)(x0 + size / 2.0F + (g - cx) * scale);
            if (sx > x0 && sx < x0 + size) {
               list.addLine(sx, y0, sx, y0 + size, 822083583);
            }
         }

         for (double gx = Math.floor((cy - span / 2.0) / step) * step; gx < cy + span / 2.0; gx += step) {
            float sy = (float)(y0 + size / 2.0F + (gx - cy) * scale);
            if (sy > y0 && sy < y0 + size) {
               list.addLine(x0, sy, x0 + size, sy, 822083583);
            }
         }

         list.pushClipRect(x0, y0, x0 + size, y0 + size, true);

         for (Vector3d p : players) {
            float[] s = screen(p, x0, y0, size, cx, cy, scale);
            list.addCircleFilled(s[0], s[1], EssentialsUi.px(3.0F), -10432416);
         }

         for (int i = 1; i < path.size(); i++) {
            float[] a = screen(path.get(i - 1), x0, y0, size, cx, cy, scale);
            float[] b = screen(path.get(i), x0, y0, size, cx, cy, scale);
            list.addLine(a[0], a[1], b[0], b[1], -1531840, EssentialsUi.px(2.0F));
         }

         for (Vector3d k : keyframes) {
            float[] s = screen(k, x0, y0, size, cx, cy, scale);
            list.addCircle(s[0], s[1], EssentialsUi.px(4.0F), -1, 12, EssentialsUi.px(1.5F));
         }

         if (youPos != null) {
            arrow(list, screen(youPos, x0, y0, size, cx, cy, scale), you[3], you[4], -5197648, EssentialsUi.px(16.0F), 70.0F);
         }

         if (current != null && current.position != null) {
            float fov = Float.isNaN(current.fov) ? 70.0F : current.fov;
            arrow(list, screen(current.position, x0, y0, size, cx, cy, scale), current.yaw, current.pitch, -12602113, EssentialsUi.px(26.0F), fov);
         }

         list.popClipRect();
         ImGui.dummy(size, size);
         String info = current == null || current.position == null
            ? "The path doesn't cover this moment"
            : (youPos == null ? "" : String.format(Locale.ROOT, "Camera is %.0f blocks from you", current.position.distance(youPos)));
         ImGui.textDisabled(EssentialsUi.esc(info));
         ImGui.setItemTooltip(EssentialsUi.esc("Blue: path · Orange: camera · Grey: you · Green: players"));
      }
   }

   private static float[] screen(Vector3d p, float x0, float y0, float size, double cx, double cy, float scale) {
      return new float[]{(float)(x0 + size / 2.0F + (mx(p) - cx) * scale), (float)(y0 + size / 2.0F + (my(p) - cy) * scale)};
   }

   private static void arrow(ImDrawList list, float[] s, double yaw, double pitch, int colour, float length, float fov) {
      double angle;
      if (sideView) {
         double forwardX = -Math.sin(Math.toRadians(yaw));
         angle = Math.atan2(Math.sin(Math.toRadians(pitch)), forwardX * Math.cos(Math.toRadians(pitch)));
      } else {
         angle = Math.atan2(Math.cos(Math.toRadians(yaw)), -Math.sin(Math.toRadians(yaw)));
      }

      double half = Math.toRadians(Math.max(5.0F, Math.min(170.0F, fov)) / 2.0F);
      float lx = s[0] + (float)(Math.cos(angle - half) * length);
      float ly = s[1] + (float)(Math.sin(angle - half) * length);
      float rx = s[0] + (float)(Math.cos(angle + half) * length);
      float ry = s[1] + (float)(Math.sin(angle + half) * length);
      list.addTriangleFilled(s[0], s[1], lx, ly, rx, ry, colour & 16777215 | 1342177280);
      list.addLine(s[0], s[1], lx, ly, colour, EssentialsUi.px(1.0F));
      list.addLine(s[0], s[1], rx, ry, colour, EssentialsUi.px(1.0F));
      list.addCircleFilled(s[0], s[1], EssentialsUi.px(4.0F), colour);
   }

   private static final class Capture implements KeyframeHandler {
      Vector3d position;
      double yaw;
      double pitch;
      float fov = Float.NaN;

      @Override
      public boolean supportsKeyframeChange(Class<? extends KeyframeChange> type) {
         return type == KeyframeChangeCameraPosition.class || type == KeyframeChangeCameraPositionOrbit.class || type == KeyframeChangeFov.class;
      }

      @Override
      public void applyCameraPosition(Vector3d position, double yaw, double pitch, double roll) {
         this.position = new Vector3d(position);
         this.yaw = yaw;
         this.pitch = pitch;
      }

      @Override
      public void applyFov(float fov) {
         this.fov = fov;
      }
   }
}
