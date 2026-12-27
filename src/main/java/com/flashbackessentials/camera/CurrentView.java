package com.flashbackessentials.camera;

import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class CurrentView {
   private CurrentView() {
   }

   public static Vec3d position() {
      return MinecraftClient.getInstance().gameRenderer.getCamera().getCameraPos();
   }

   public static Quaternionf cameraRotation() {
      return new Quaternionf(MinecraftClient.getInstance().gameRenderer.getCamera().getRotation());
   }

   public static Quaternionf rotation() {
      Quaternionf q = cameraRotation();
      EditorState state = EditorStateManager.getCurrent();
      if (state != null && state.replayVisuals.overrideRoll) {
         q.rotateZ((float)Math.toRadians(state.replayVisuals.overrideRollAmount));
      }

      return q;
   }

   public static float[] angles() {
      Vector3f e = rotation().getEulerAnglesYXZ(new Vector3f());
      float yaw = MathHelper.wrapDegrees(180.0F - (float)Math.toDegrees(e.y));
      float pitch = -((float)Math.toDegrees(e.x));
      float roll = MathHelper.wrapDegrees((float)Math.toDegrees(e.z));
      return new float[]{yaw, pitch, roll};
   }
}
