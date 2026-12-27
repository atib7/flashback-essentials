package com.flashbackessentials.camera;

import com.flashbackessentials.mount.MountCamera;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3d;

public final class World {
   private World() {
   }

   public static Entity find(String uuid) {
      return MountCamera.find(uuid);
   }

   public static String uuid(Entity e) {
      return e.getUuidAsString();
   }

   public static String name(Entity e) {
      return e.getName().getString();
   }

   public static boolean isPlayer(Entity e) {
      return e instanceof PlayerEntity;
   }

   public static Vector3d position(Entity e, float partial) {
      Vec3d p = e.getLerpedPos(partial);
      return new Vector3d(p.x, p.y, p.z);
   }

   public static double height(Entity e) {
      return e.getHeight();
   }

   public static float yaw(Entity e, float partial) {
      return e.getYaw(partial);
   }

   public static float partial() {
      return MinecraftClient.getInstance().getRenderTickCounter().getTickProgress(false);
   }

   public static List<Entity> pickable() {
      MinecraftClient client = MinecraftClient.getInstance();
      List<Entity> players = new ArrayList<>();
      List<Entity> others = new ArrayList<>();
      if (client.world == null) {
         return players;
      } else {
         Vec3d camera = client.gameRenderer.getCamera().getCameraPos();

         for (Entity e : client.world.getEntities()) {
            if (e != client.player) {
               if (e instanceof PlayerEntity) {
                  players.add(e);
               } else if (e.squaredDistanceTo(camera) < 4096.0) {
                  others.add(e);
               }
            }
         }

         players.sort(Comparator.comparing(ex -> ex.getName().getString()));
         others.sort(Comparator.comparingDouble(ex -> ex.squaredDistanceTo(camera)));
         if (others.size() > 40) {
            others = others.subList(0, 40);
         }

         players.addAll(others);
         return players;
      }
   }

   public static List<Entity> players() {
      MinecraftClient client = MinecraftClient.getInstance();
      List<Entity> list = new ArrayList<>();
      if (client.world != null) {
         for (PlayerEntity p : client.world.getPlayers()) {
            if (p != client.player) {
               list.add(p);
            }
         }
      }

      return list;
   }

   public static Vector3d cameraPos() {
      Vec3d p = MinecraftClient.getInstance().gameRenderer.getCamera().getCameraPos();
      return new Vector3d(p.x, p.y, p.z);
   }

   public static float cameraYaw() {
      return MinecraftClient.getInstance().gameRenderer.getCamera().getYaw();
   }

   public static float cameraPitch() {
      return MinecraftClient.getInstance().gameRenderer.getCamera().getPitch();
   }

   public static boolean moveFreeCamera(double x, double y, double z, float yaw, float pitch) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.player != null && client.getCameraEntity() == client.player) {
         client.player.refreshPositionAndAngles(x, y, z, yaw, pitch);
         client.player.setVelocity(0.0, 0.0, 0.0);
         client.player.lastYaw = yaw;
         client.player.lastPitch = pitch;
         return true;
      } else {
         return false;
      }
   }

   public static double[] freeCamera() {
      MinecraftClient client = MinecraftClient.getInstance();
      return client.player == null
         ? null
         : new double[]{client.player.getX(), client.player.getY(), client.player.getZ(), client.player.getYaw(), client.player.getPitch()};
   }

   public static boolean spectating() {
      MinecraftClient client = MinecraftClient.getInstance();
      return client.player != null && client.getCameraEntity() != client.player;
   }

   public static List<Vector3d> entityDots() {
      List<Vector3d> dots = new ArrayList<>();
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.world != null) {
         for (PlayerEntity p : client.world.getPlayers()) {
            if (p != client.player) {
               dots.add(new Vector3d(p.getX(), p.getY(), p.getZ()));
            }
         }
      }

      return dots;
   }
}
