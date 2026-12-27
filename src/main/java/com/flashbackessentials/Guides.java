package com.flashbackessentials;

import com.moulberry.flashback.Flashback;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImGui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.Window;

public final class Guides {
   public static final String RULE_OF_THIRDS = "rule_of_thirds";
   public static final String OFF = "off";
   public static final String[] IDS = new String[]{
      "rule_of_thirds", "golden_spiral", "golden_section", "golden_triangles", "harmonious_triangles", "spiral_section", "off"
   };
   public static final String[] NAMES = new String[]{
      "Rule of Thirds", "Golden Spiral", "Golden Section", "Golden Triangles", "Harmonious Triangles", "Spiral Section", "Off"
   };
   private static final int COLOUR = -1426063361;
   private static final float THICKNESS = 2.0F;
   private static final double PHI_SMALL = 0.381966011250105;
   private static final double PHI_BIG = 0.618033988749895;
   public static final String[] FRAMES = new String[]{
      "Off", "Shorts / TikTok / Reels (9:16)", "Instagram post (4:5)", "Square (1:1)", "Letterbox 2.39:1 (scope)", "Letterbox 2:1", "Letterbox 1.85:1"
   };
   private static final float[] FRAME_ASPECTS = new float[]{0.0F, 0.5625F, 0.8F, 1.0F, 2.39F, 2.0F, 1.85F};
   private static final int SHADE = -1342177280;
   private static final int BAR = -268435456;
   private static final int SOLID_BAR = -16777216;
   private static final int SAFE = -1438594817;
   private static final int CROP_EDGE = -855638017;

   private Guides() {
   }

   public static boolean isLetterbox(int frame) {
      return frame > 0 && frame < FRAMES.length && FRAME_ASPECTS[frame] > 1.5F;
   }

   public static boolean barsInExport() {
      EssentialsSettings s = EssentialsSettings.get();
      return s.letterboxInExport && isLetterbox(s.frameOverlay) && Features.GUIDES.on();
   }

   public static void drawExportBars(DrawContext context) {
      if (Flashback.isExporting() && barsInExport()) {
         Window window = MinecraftClient.getInstance().getWindow();
         int w = window.getFramebufferWidth();
         int h = window.getFramebufferHeight();
         float aspect = FRAME_ASPECTS[EssentialsSettings.get().frameOverlay];
         int bar = Math.round((h - Math.min((float)h, w / aspect)) / 2.0F);
         if (bar > 0) {
            float scale = 1 / window.getScaleFactor();
            context.createNewRootLayer();
            context.getMatrices().pushMatrix();
            context.getMatrices().scale(scale, scale);
            context.fill(0, 0, w, bar, -16777216);
            context.fill(0, h - bar, w, h, -16777216);
            context.getMatrices().popMatrix();
         }
      }
   }

   public static void drawFrame(int frame, float fx, float fy, float fw, float fh) {
      if (frame > 0 && frame < FRAMES.length && !(fw <= 1.0F) && !(fh <= 1.0F)) {
         ImDrawList list = ImGui.getBackgroundDrawList();
         float aspect = FRAME_ASPECTS[frame];
         if (aspect > 1.5F) {
            float h = Math.min(fh, fw / aspect);
            float bar = (fh - h) / 2.0F;
            if (bar > 0.5F) {
               int colour = EssentialsSettings.get().letterboxInExport ? -16777216 : -268435456;
               list.addRectFilled(fx, fy, fx + fw, fy + bar, colour);
               list.addRectFilled(fx, fy + fh - bar, fx + fw, fy + fh, colour);
            }
         } else {
            float cw = Math.min(fw, fh * aspect);
            float ch = Math.min(fh, cw / aspect);
            float cx = fx + (fw - cw) / 2.0F;
            float cy = fy + (fh - ch) / 2.0F;
            list.addRectFilled(fx, fy, cx, fy + fh, -1342177280);
            list.addRectFilled(cx + cw, fy, fx + fw, fy + fh, -1342177280);
            list.addRectFilled(cx, fy, cx + cw, cy, -1342177280);
            list.addRectFilled(cx, cy + ch, cx + cw, fy + fh, -1342177280);
            list.addRect(cx, cy, cx + cw, cy + ch, -855638017, 0.0F, 0, 2.0F);
            if (frame == 1) {
               float left = cx + cw * 0.06F;
               float right = cx + cw * 0.84F;
               float top = cy + ch * 0.12F;
               float bottom = cy + ch * 0.78F;
               list.addRect(left, top, right, bottom, -1438594817, 0.0F, 0, 2.0F);
               list.addText(left + 4.0F, top + 2.0F, -1438594817, "Safe area");
               list.addText(cx + 4.0F, bottom + 4.0F, -1438594817, "Caption");
               list.addText(right + 2.0F, cy + ch * 0.45F, -1438594817, "Buttons");
            } else if (frame == 2 || frame == 3) {
               float m = Math.min(cw, ch) * 0.05F;
               list.addRect(cx + m, cy + m, cx + cw - m, cy + ch - m, -1438594817, 0.0F, 0, 2.0F);
            }
         }
      }
   }

   public static int index(String id) {
      for (int i = 0; i < IDS.length; i++) {
         if (IDS[i].equals(id)) {
            return i;
         }
      }

      return IDS.length - 1;
   }

   public static boolean flippable(String id) {
      return id.equals("golden_spiral") || id.equals("spiral_section") || id.equals("golden_triangles") || id.equals("harmonious_triangles");
   }

   public static void draw(String id, int flip, float fx, float fy, float fw, float fh) {
      if (id != null && !id.equals("off") && !id.equals("rule_of_thirds") && !(fw <= 1.0F) && !(fh <= 1.0F)) {
         Guides.Frame f = new Guides.Frame(ImGui.getBackgroundDrawList(), fx, fy, fw, fh, (flip & 1) != 0, (flip & 2) != 0);
         switch (id) {
            case "golden_section":
               f.straight(0.381966011250105, 0.0, 0.381966011250105, 1.0);
               f.straight(0.618033988749895, 0.0, 0.618033988749895, 1.0);
               f.straight(0.0, 0.381966011250105, 1.0, 0.381966011250105);
               f.straight(0.0, 0.618033988749895, 1.0, 0.618033988749895);
               break;
            case "golden_triangles":
               triangles(f, false);
               break;
            case "harmonious_triangles":
               triangles(f, true);
               break;
            case "spiral_section":
               spiral(f, false);
               break;
            case "golden_spiral":
               spiral(f, true);
         }
      }
   }

   private static void triangles(Guides.Frame f, boolean otherDiagonal) {
      double w = f.w;
      double h = f.h;
      double[] a = otherDiagonal ? new double[]{0.0, 0.0} : new double[]{0.0, h};
      double[] b = otherDiagonal ? new double[]{w, h} : new double[]{w, 0.0};
      double[] c1 = otherDiagonal ? new double[]{w, 0.0} : new double[]{0.0, 0.0};
      double[] c2 = otherDiagonal ? new double[]{0.0, h} : new double[]{w, h};
      f.straight(a[0] / w, a[1] / h, b[0] / w, b[1] / h);

      for (double[] c : new double[][]{c1, c2}) {
         double dx = b[0] - a[0];
         double dy = b[1] - a[1];
         double t = ((c[0] - a[0]) * dx + (c[1] - a[1]) * dy) / (dx * dx + dy * dy);
         double px = a[0] + dx * t;
         double py = a[1] + dy * t;
         double[] end = toEdge(c[0], c[1], px - c[0], py - c[1], w, h);
         f.straight(c[0] / w, c[1] / h, end[0] / w, end[1] / h);
      }
   }

   private static double[] toEdge(double x, double y, double dx, double dy, double w, double h) {
      double t = Double.MAX_VALUE;
      if (dx > 1.0E-9) {
         t = Math.min(t, (w - x) / dx);
      }

      if (dx < -1.0E-9) {
         t = Math.min(t, -x / dx);
      }

      if (dy > 1.0E-9) {
         t = Math.min(t, (h - y) / dy);
      }

      if (dy < -1.0E-9) {
         t = Math.min(t, -y / dy);
      }

      return new double[]{x + dx * t, y + dy * t};
   }

   private static void spiral(Guides.Frame f, boolean arcs) {
      double x = 0.0;
      double y = 0.0;
      double w = 1.0;
      double h = 1.0;
      double ex = 0.0;
      double ey = 0.0;

      for (int i = 0; i < 9; i++) {
         double cx;
         double cy;
         double xx;
         double xy;
         switch (i % 4) {
            case 0: {
               double sw = w * 0.618033988749895;
               cx = x + sw;
               cy = y;
               xx = x + sw;
               xy = y + h;
               f.straight(x + sw, y, x + sw, y + h);
               x += sw;
               w -= sw;
               break;
            }
            case 1: {
               double sh = h * 0.618033988749895;
               double sy = y + h - sh;
               cx = x;
               cy = sy;
               xx = x + w;
               xy = sy;
               f.straight(x, sy, x + w, sy);
               h -= sh;
               break;
            }
            case 2: {
               double sw = w * 0.618033988749895;
               double sx = x + w - sw;
               cx = sx;
               cy = y + h;
               xx = sx;
               xy = y;
               f.straight(sx, y, sx, y + h);
               w -= sw;
               break;
            }
            default: {
               double sh = h * 0.618033988749895;
               cx = x + w;
               cy = y + sh;
               xx = x;
               xy = y + sh;
               f.straight(x, y + sh, x + w, y + sh);
               y += sh;
               h -= sh;
            }
         }

         if (arcs) {
            f.arc(cx, cy, ex - cx, ey - cy, xx - cx, xy - cy);
         }

         ex = xx;
         ey = xy;
      }
   }

   private record Frame(ImDrawList list, float x0, float y0, float w, float h, boolean flipX, boolean flipY) {
      float sx(double u) {
         return this.x0 + (float)((this.flipX ? 1.0 - u : u) * this.w);
      }

      float sy(double v) {
         return this.y0 + (float)((this.flipY ? 1.0 - v : v) * this.h);
      }

      void straight(double u1, double v1, double u2, double v2) {
         this.list.removeFlags(1);
         this.list.addLine(this.sx(u1), this.sy(v1), this.sx(u2), this.sy(v2), -1426063361, 2.0F);
         this.list.addFlags(1);
      }

      void arc(double cu, double cv, double au, double av, double bu, double bv) {
         int steps = 40;
         float px = this.sx(cu + au);
         float py = this.sy(cv + av);

         for (int k = 1; k <= steps; k++) {
            double t = (Math.PI / 2) * k / steps;
            double u = cu + au * Math.cos(t) + bu * Math.sin(t);
            double v = cv + av * Math.cos(t) + bv * Math.sin(t);
            float nx = this.sx(u);
            float ny = this.sy(v);
            this.list.addLine(px, py, nx, ny, -1426063361, 2.0F);
            px = nx;
            py = ny;
         }
      }
   }
}
