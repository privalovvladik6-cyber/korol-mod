package ru.korol.client;

import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import ru.korol.KNet;

final class Banner {
   private static KNet.Announce cur;
   private static long shownAt;

   static void show(KNet.Announce a) {
      cur = a;
      shownAt = System.currentTimeMillis();
   }

   static void render(GuiGraphicsExtractor g, DeltaTracker t) {
      if (cur != null) {
         Minecraft mc = Minecraft.getInstance();
         long ms = System.currentTimeMillis() - shownAt;
         long total = (long)cur.ticks() * 50L;
         if (ms > total) {
            cur = null;
         } else {
            float a = Math.min(1.0F, Math.min((float)ms / 300.0F, (float)(total - ms) / 600.0F));
            if (!(a <= 0.02F)) {
               int alpha = (int)(a * 255.0F) << 24;
               int w = g.guiWidth();
               int boxW = Math.min(w - 40, cur.big() ? 300 : 340);
               float scale = cur.big() ? 2.0F : 1.25F;
               List<FormattedCharSequence> lines = mc.font.split(Component.literal(cur.text()), (int)((float)(boxW - 16) / scale));
               int lineH = (int)(10.0F * scale);
               int h = 20 + lines.size() * lineH + 8;
               int x0 = (w - boxW) / 2;
               int y0 = Mth.floor((float)g.guiHeight() * 0.12F);
               int bg = (int)(a * 224.0F) << 24 | 2758152;
               int gold = alpha | 15253052;
               g.fill(x0, y0, x0 + boxW, y0 + h, bg);
               g.fill(x0, y0, x0 + boxW, y0 + 2, gold);
               g.fill(x0, y0 + h - 2, x0 + boxW, y0 + h, gold);
               g.fill(x0, y0, x0 + 2, y0 + h, gold);
               g.fill(x0 + boxW - 2, y0, x0 + boxW, y0 + h, gold);
               g.centeredText(mc.font, cur.header(), w / 2, y0 + 7, alpha | 16761403);
               int y = y0 + 8 + 12;

               for(FormattedCharSequence line : lines) {
                  g.pose().pushMatrix();
                  g.pose().translate((float)w / 2.0F, (float)y);
                  g.pose().scale(scale, scale);
                  g.centeredText(mc.font, line, 0, 0, alpha | 16777215);
                  g.pose().popMatrix();
                  y += lineH;
               }

            }
         }
      }
   }

   private Banner() {
   }
}
