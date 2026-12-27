package com.flashbackessentials.markers;

import com.flashbackessentials.EssentialsSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

public final class DayMarks {
   private static final int MAX_LIST = 100000;
   private static String cachedText;
   private static TreeSet<Long> cachedDays = new TreeSet<>();

   private DayMarks() {
   }

   public static boolean everyMode(EssentialsSettings s) {
      return !"list".equals(s.dayMarkMode);
   }

   public static synchronized TreeSet<Long> parseList(String text) {
      if (text != null && text.equals(cachedText)) {
         return cachedDays;
      } else {
         cachedText = text;
         cachedDays = read(text);
         return cachedDays;
      }
   }

   private static TreeSet<Long> read(String text) {
      TreeSet<Long> days = new TreeSet<>();
      if (text == null) {
         return days;
      } else {
         for (String part : text.split("[,;\\s]+")) {
            part = part.trim();
            if (!part.isEmpty()) {
               try {
                  int dash = part.indexOf(45, 1);
                  if (dash > 0) {
                     long a = Long.parseLong(part.substring(0, dash).trim());
                     long b = Long.parseLong(part.substring(dash + 1).trim());
                     long from = Math.max(1L, Math.min(a, b));
                     long to = Math.max(a, b);

                     for (long d = from; d <= to && days.size() < 100000; d++) {
                        days.add(d);
                     }
                  } else {
                     long d = Long.parseLong(part);
                     if (d > 0L) {
                        days.add(d);
                     }
                  }
               } catch (NumberFormatException var17) {
               }
            }
         }

         return days;
      }
   }

   public static boolean marks(EssentialsSettings s, long day) {
      if (day < 1L) {
         return false;
      } else if (everyMode(s)) {
         int every = Math.max(1, s.dayEvery);
         if (s.dayFrom > 0 && day < s.dayFrom) {
            return false;
         } else {
            return s.dayTo > 0 && day > s.dayTo ? false : day % every == 0L;
         }
      } else {
         return parseList(s.dayMilestones).contains(day);
      }
   }

   public static long lastMarkedBetween(EssentialsSettings s, long from, long to) {
      if (to <= from) {
         return -1L;
      } else if (everyMode(s)) {
         long stop = Math.max(from, to - 100000L);

         for (long d = to; d > stop; d--) {
            if (marks(s, d)) {
               return d;
            }
         }

         return -1L;
      } else {
         Long dx = parseList(s.dayMilestones).floor(to);
         return dx != null && dx > from ? dx : -1L;
      }
   }

   public static List<Long> preview(EssentialsSettings s, int count) {
      List<Long> list = new ArrayList<>();
      if (everyMode(s)) {
         int every = Math.max(1, s.dayEvery);
         long start = Math.max(every, s.dayFrom > 0 ? (s.dayFrom + every - 1) / every * every : every);

         for (long d = start; list.size() < count && (s.dayTo <= 0 || d <= s.dayTo); d += every) {
            list.add(d);
         }
      } else {
         for (long d : parseList(s.dayMilestones)) {
            if (list.size() >= count) {
               break;
            }

            list.add(d);
         }
      }

      return list;
   }

   public static long count(EssentialsSettings s) {
      if (!everyMode(s)) {
         return parseList(s.dayMilestones).size();
      } else if (s.dayTo <= 0) {
         return -1L;
      } else {
         int every = Math.max(1, s.dayEvery);
         long first = s.dayFrom > 0 ? (s.dayFrom + every - 1) / every * every : every;
         return s.dayTo < first ? 0L : (s.dayTo - first) / every + 1L;
      }
   }

   public static String summary(EssentialsSettings s) {
      if (everyMode(s)) {
         int every = Math.max(1, s.dayEvery);
         String text = every == 1 ? "Every day" : "Every " + every + " days";
         if (s.dayFrom > 0 && s.dayTo > 0) {
            text = text + ", days " + s.dayFrom + "-" + s.dayTo;
         } else if (s.dayFrom > 0) {
            text = text + " from day " + s.dayFrom;
         } else if (s.dayTo > 0) {
            text = text + " up to day " + s.dayTo;
         }

         return text;
      } else {
         String list = s.dayMilestones == null ? "" : s.dayMilestones.trim();
         return list.isEmpty() ? "No days" : "Days " + list;
      }
   }
}
