package com.flashbackessentials.markers;

import com.flashbackessentials.EssentialsSettings;
import com.flashbackessentials.Features;
import com.flashbackessentials.FlashbackEssentials;
import com.flashbackessentials.mixin.RecorderAccessor;
import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.record.FlashbackMeta;
import com.moulberry.flashback.record.Recorder;
import com.moulberry.flashback.record.ReplayMarker;
import com.moulberry.flashback.record.ReplayMarker.MarkerPosition;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;

public final class EventMarkers {
   private static final int HIT_WINDOW = 6;
   private static final int KILL_WINDOW = 100;
   private static final int TOTEM_WINDOW = 200;
   private static Recorder recorder;
   private static int clientTicks;
   private static boolean armedHalfHealth;
   private static boolean armedCritical;
   private static boolean armedHalfHeart;
   private static boolean alive;
   private static long lastDay = -1L;
   private static final Map<UUID, Integer> swungAt = new HashMap<>();
   private static final Map<UUID, Integer> hitAt = new HashMap<>();
   private static final Map<UUID, Integer> killedAt = new HashMap<>();
   private static final Map<String, MarkerType> pending = new LinkedHashMap<>();
   private static int lastWrittenTick = -1;
   private static Object lastPlayer;
   private static Object lastWorld;
   private static int quietTicks;
   private static int worldQuietTicks;
   private static final int QUIET = 40;

   private EventMarkers() {
   }

   private static boolean recording() {
      return Features.MARKERS.on() && Flashback.RECORDER != null && !Flashback.isInReplay() && !Flashback.RECORDER.isPaused();
   }

   private static void add(MarkerType type, String text) {
      if (recording()) {
         pending.putIfAbsent(text, type);
      }
   }

   public static void tick(MinecraftClient client) {
      clientTicks++;
      Recorder current = !Flashback.isInReplay() && Features.MARKERS.on() ? Flashback.RECORDER : null;
      ClientPlayerEntity player = client.player;
      if (current != null && player != null && client.world != null) {
         if (current != recorder) {
            recorder = current;
            float h = player.getHealth();
            float max = Math.max(1.0F, player.getMaxHealth());
            armedHalfHealth = h > max / 2.0F;
            armedCritical = h > 6.0F;
            armedHalfHeart = h > 1.0F;
            alive = h > 0.0F;
            lastDay = client.world.getTimeOfDay() / 24000L + 1L;
            swungAt.clear();
            hitAt.clear();
            killedAt.clear();
            pending.clear();
            lastWrittenTick = -1;
            lastPlayer = player;
            lastWorld = client.world;
            quietTicks = 0;
            worldQuietTicks = 0;
         } else {
            if (player != lastPlayer) {
               lastPlayer = player;
               quietTicks = 40;
            }

            if (client.world != lastWorld) {
               lastWorld = client.world;
               worldQuietTicks = 40;
            }

            if (worldQuietTicks > 0) {
               worldQuietTicks--;
               lastDay = client.world.getTimeOfDay() / 24000L + 1L;
            }

            if (quietTicks > 0) {
               quietTicks--;
               float h = player.getHealth();
               float max = Math.max(1.0F, player.getMaxHealth());
               armedHalfHealth = h > max / 2.0F;
               armedCritical = h > 6.0F;
               armedHalfHeart = h > 1.0F;
               alive = h > 0.0F && !player.isDead();
            }

            float h = player.getHealth();
            float max = Math.max(1.0F, player.getMaxHealth());
            if (quietTicks <= 0) {
               if (!(h <= 0.0F) && !player.isDead()) {
                  alive = true;
                  if (h <= max / 2.0F && armedHalfHealth) {
                     add(MarkerType.HALF_HEALTH, "Half health");
                  }

                  if (h <= 6.0F && armedCritical) {
                     add(MarkerType.CRITICAL_HEALTH, "Critical health");
                  }

                  if (h <= 1.0F && armedHalfHeart) {
                     add(MarkerType.HALF_HEART, "Half a heart left");
                  }

                  armedHalfHealth = h > max / 2.0F;
                  armedCritical = h > 6.0F;
                  armedHalfHeart = h > 1.0F;
               } else {
                  if (alive) {
                     add(MarkerType.DEATH, "Died");
                  }

                  alive = false;
               }
            }

            Iterator<Entry<UUID, Integer>> it = hitAt.entrySet().iterator();

            while (it.hasNext()) {
               Entry<UUID, Integer> e = it.next();
               if (clientTicks - e.getValue() > Math.max(100, 200)) {
                  it.remove();
               } else {
                  PlayerEntity target = client.world.getPlayerByUuid(e.getKey());
                  if (target != null && (target.isDead() || target.getHealth() <= 0.0F) && clientTicks - e.getValue() <= 100) {
                     killed(target);
                     it.remove();
                  }
               }
            }

            swungAt.values().removeIf(t -> clientTicks - t > 6);
            killedAt.values().removeIf(t -> clientTicks - t > 100);
            long day = client.world.getTimeOfDay() / 24000L + 1L;
            if (day != lastDay) {
               if (day > lastDay && lastDay > 0L) {
                  long marked = DayMarks.lastMarkedBetween(EssentialsSettings.get(), lastDay, day);
                  if (marked > 0L) {
                     add(MarkerType.DAY, "Day " + marked);
                  }
               }

               lastDay = day;
            }

            flush(current, player);
         }
      } else {
         recorder = null;
         pending.clear();
      }
   }

   private static void killed(PlayerEntity target) {
      if (!killedAt.containsKey(target.getUuid())) {
         killedAt.put(target.getUuid(), clientTicks);
         add(MarkerType.KILL, "Killed " + target.getName().getString());
      }
   }

   private static void flush(Recorder current, ClientPlayerEntity player) {
      if (!pending.isEmpty()) {
         try {
            List<Entry<String, MarkerType>> events = new ArrayList<>(pending.entrySet());
            events.sort(Comparator.comparingInt(e -> e.getValue().ordinal()));
            StringBuilder text = new StringBuilder();

            for (Entry<String, MarkerType> e : events) {
               text.append(text.isEmpty() ? "" : "  ·  ").append(e.getKey());
            }

            int colour = events.get(0).getValue().defaultColour;
            RecorderAccessor access = (RecorderAccessor)current;
            int tick = access.flashbackessentials$writtenTicks();
            FlashbackMeta meta = access.flashbackessentials$metadata();
            ReplayMarker existing = meta != null && meta.replayMarkers != null ? meta.replayMarkers.get(tick) : null;
            if (existing != null) {
               String old = existing.description() != null && !existing.description().isBlank() ? existing.description() : "";
               text.insert(0, old.isEmpty() ? "" : old + "  ·  ");
               if (tick != lastWrittenTick) {
                  colour = existing.colour();
               }
            }

            MarkerPosition position = new MarkerPosition(player.getEyePos().toVector3f(), player.getEntityWorld().getRegistryKey().toString());
            current.addMarker(new ReplayMarker(colour, position, text.toString()));
            lastWrittenTick = tick;
         } catch (Throwable var10) {
            FlashbackEssentials.LOGGER.warn("Couldn't add an event marker", var10);
         }

         pending.clear();
      }
   }

   public static void onAttack(Entity target) {
      if (recording() && target instanceof PlayerEntity && target != MinecraftClient.getInstance().player) {
         swungAt.put(target.getUuid(), clientTicks);
      }
   }

   public static void onDamaged(Entity entity, DamageSource source) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (recording() && entity instanceof PlayerEntity target && entity != client.player && client.player != null) {
         boolean byYou = source != null && (source.getAttacker() == client.player || source.getSource() == client.player)
            || swungAt.containsKey(target.getUuid());
         if (byYou) {
            swungAt.remove(target.getUuid());
            hitAt.put(target.getUuid(), clientTicks);
            add(MarkerType.HIT, "Hit " + target.getName().getString());
         }
      }
   }

   public static void onStatus(Entity entity, byte status) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (recording() && entity != null && client.player != null) {
         if (status == 35) {
            if (entity == client.player) {
               add(MarkerType.TOTEM, "Totem popped");
            } else if (entity instanceof PlayerEntity other) {
               Integer hit = hitAt.get(other.getUuid());
               if (hit != null && clientTicks - hit <= 200) {
                  add(MarkerType.TOTEM, other.getName().getString() + " popped a totem");
               }
            }
         } else if (status == 3 && entity == client.player) {
            if (alive) {
               add(MarkerType.DEATH, "Died");
               alive = false;
            }
         } else if (status == 3 && entity instanceof PlayerEntity otherx && entity != client.player) {
            Integer hit = hitAt.get(otherx.getUuid());
            if (hit != null && clientTicks - hit <= 100) {
               killed(otherx);
               hitAt.remove(otherx.getUuid());
            }
         }
      }
   }
}
