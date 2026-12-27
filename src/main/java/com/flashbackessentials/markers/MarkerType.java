package com.flashbackessentials.markers;

import com.flashbackessentials.EssentialsSettings;
import java.util.regex.Pattern;

public enum MarkerType {
   DEATH("death", "Player death", "Died", 9109504),
   KILL("kill", "Player kill", "Killed ", 16726843),
   TOTEM("totem", "Totem popped", null, 16765503),
   HALF_HEART("half_heart", "Half a heart", "Half a heart left", 16736162),
   CRITICAL_HEALTH("critical_health", "Critical health (3 hearts or less)", "Critical health", 16747546),
   HALF_HEALTH("half_health", "Half health", "Half health", 11766015),
   HIT("hit", "Player hit", "Hit ", 6013163),
   DAY("day", "Day milestones", null, 8115081),
   OTHER("flashback", "Flashback's own markers", null, -1);

   public final String id;
   public final String title;
   private final String prefix;
   public final int defaultColour;
   private static final Pattern DAY_PATTERN = Pattern.compile("Day \\d+");
   public static final String JOIN = "  ·  ";

   private MarkerType(String id, String title, String prefix, int defaultColour) {
      this.id = id;
      this.title = title;
      this.prefix = prefix;
      this.defaultColour = defaultColour;
   }

   public static MarkerType of(String part) {
      if (part == null) {
         return OTHER;
      } else {
         part = part.trim();
         if (part.equals("Totem popped") || part.endsWith(" popped a totem")) {
            return TOTEM;
         } else if (DAY_PATTERN.matcher(part).matches()) {
            return DAY;
         } else if (part.equals("Died")) {
            return DEATH;
         } else {
            for (MarkerType t : values()) {
               if (t.prefix != null
                  && t != DEATH
                  && (t.prefix.endsWith(" ") ? part.startsWith(t.prefix) && part.length() > t.prefix.length() : part.equals(t.prefix))) {
                  return t;
               }
            }

            return OTHER;
         }
      }
   }

   public static String[] parts(String description) {
      return description == null ? new String[]{""} : description.split(Pattern.quote("  ·  "));
   }

   public boolean enabled() {
      return EssentialsSettings.get().markerEnabled.getOrDefault(this.id, true);
   }

   public void setEnabled(boolean on) {
      EssentialsSettings.get().markerEnabled.put(this.id, on);
      EssentialsSettings.changed();
   }

   public int colour() {
      Integer c = EssentialsSettings.get().markerColours.get(this.id);
      return c != null ? c : this.defaultColour;
   }
}
