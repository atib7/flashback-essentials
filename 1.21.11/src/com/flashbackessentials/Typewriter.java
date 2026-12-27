package com.flashbackessentials;

public final class Typewriter {
   private Typewriter() {
   }

   public static int length(String text) {
      return stripCodes(text).replace("\n", "").length();
   }

   static String stripCodes(String text) {
      return text == null ? "" : text.replaceAll("[&§][0-9a-fk-orA-FK-OR]", "");
   }

   public static int lettersAt(String text, float reveal) {
      return Math.round(Math.max(0.0F, Math.min(1.0F, reveal)) * length(text));
   }

   public static Typewriter.Shown between(String left, float leftReveal, String right, float rightReveal, double amount) {
      left = left == null ? "" : left;
      right = right == null ? "" : right;
      int from = lettersAt(left, leftReveal);
      int to = lettersAt(right, rightReveal);
      int keep = Math.min(sharedLetters(left, right), Math.min(from, to));
      int deleting = from - keep;
      int typing = to - keep;
      int steps = deleting + typing;
      if (steps == 0) {
         return new Typewriter.Shown(left, from);
      } else {
         double step = Math.max(0.0, Math.min(1.0, amount)) * steps + 1.0E-6;
         return step < deleting
            ? new Typewriter.Shown(left, from - (int)Math.floor(step))
            : new Typewriter.Shown(right, keep + (int)Math.floor(step - deleting));
      }
   }

   static int sharedLetters(String left, String right) {
      String a = stripCodes(left);
      String b = stripCodes(right);
      int n = Math.min(a.length(), b.length());
      int i = 0;

      while (i < n && a.charAt(i) == b.charAt(i)) {
         i++;
      }

      if (i < n) {
         int boundary = Math.max(a.lastIndexOf(32, i - 1), a.lastIndexOf(10, i - 1));
         i = boundary + 1;
      }

      String kept = a.substring(0, i);
      return kept.length() - (kept.length() - kept.replace("\n", "").length());
   }

   public record Shown(String text, int letters) {
   }
}
