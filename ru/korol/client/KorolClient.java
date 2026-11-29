package ru.korol.client;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import ru.korol.KNet;
import ru.korol.Korol;

public class KorolClient implements ClientModInitializer {
   static List<String> ids = new ArrayList();
   static List<String> names = new ArrayList();
   static List<Integer> left = new ArrayList();
   static long syncedAt;

   static boolean active(String id) {
      return ids.contains(id);
   }

   public void onInitializeClient() {
      EntityRendererRegistry.register(Korol.CART, CartRenderer::new);
      EntityRendererRegistry.register(Korol.STAFF, StaffRenderer::new);
      ModelLayerRegistry.registerModelLayer(CartModel.LAYER, CartModel::createLayer);
      ClientPlayNetworking.registerGlobalReceiver(KNet.Hud.TYPE, (payload, ctx) -> {
         ids = new ArrayList(payload.ids());
         names = new ArrayList(payload.names());
         left = new ArrayList(payload.secondsLeft());
         syncedAt = System.currentTimeMillis();
      });
      ClientPlayNetworking.registerGlobalReceiver(KNet.Cam.TYPE, (payload, ctx) -> ctx.client().options.setCameraType(CameraType.values()[Math.floorMod(payload.mode(), CameraType.values().length)]));
      ClientPlayNetworking.registerGlobalReceiver(KNet.Announce.TYPE, (payload, ctx) -> Banner.show(payload));
      HudElementRegistry.addLast(Korol.id("banner"), Banner::render);
      ClientPlayConnectionEvents.DISCONNECT.register((ClientPlayConnectionEvents.Disconnect)(h, c) -> {
         ids.clear();
         names.clear();
         left.clear();
         Body.hands.clear();
         Body.eyes.clear();
      });
      ClientPlayNetworking.registerGlobalReceiver(KNet.Body.TYPE, (payload, ctx) -> {
         Body.hands.clear();
         Body.hands.addAll(payload.hands());
         Body.eyes.clear();
         Body.eyes.addAll(payload.eyes());
      });
      HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, Korol.id("eye"), (g, t) -> {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && Body.eyes.contains(mc.player.getUUID())) {
            int w = g.guiWidth();
            int h = g.guiHeight();
            int half = w / 2 - 30;
            g.fill(0, 0, half, h, -184549376);

            for(int i = 0; i < 40; ++i) {
               int a = (int)((double)245.0F * ((double)1.0F - (double)i / (double)40.0F));
               g.fill(half + i, 0, half + i + 1, h, a << 24);
            }

         }
      });
      HudElementRegistry.addLast(Korol.id("decrees"), (g, t) -> {
         Minecraft mc = Minecraft.getInstance();
         if (!names.isEmpty()) {
            int w = g.guiWidth();
            int boxW = 150;

            for(String n : names) {
               boxW = Math.max(boxW, mc.font.width("• " + n + "  0:00") + 12);
            }

            int x0 = w - boxW - 4;
            int y0 = 4;
            int h = 16 + names.size() * 11;
            g.fill(x0, y0, x0 + boxW, y0 + h, -1876948480);
            g.fill(x0, y0, x0 + boxW, y0 + 1, -1524164);
            g.fill(x0, y0 + h - 1, x0 + boxW, y0 + h, -1524164);
            g.text(mc.font, "§6§lУказы Короля", x0 + 6, y0 + 4, -1, true);
            long passed = (System.currentTimeMillis() - syncedAt) / 1000L;

            for(int i = 0; i < names.size(); ++i) {
               int s = (int)Math.max(0L, (long)(Integer)left.get(i) - passed);
               String time = String.format("%d:%02d", s / 60, s % 60);
               int y = y0 + 15 + i * 11;
               g.text(mc.font, "§e• §f" + (String)names.get(i), x0 + 6, y, -1, true);
               g.text(mc.font, "§7" + time, x0 + boxW - 6 - mc.font.width(time), y, -1, true);
            }

         }
      });
      HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, Korol.id("portrait"), (g, t) -> {
         if (active("portrait")) {
            int h = g.guiHeight();
            int w = g.guiWidth();
            int size = (int)((double)h * 0.62);
            int x = w / 2 - size - 10 + (int)(Math.sin((double)System.currentTimeMillis() / (double)700.0F) * (double)6.0F);
            g.blit(RenderPipelines.GUI_TEXTURED, Korol.id("textures/gui/portrait.png"), x, h - size - 30, 0.0F, 0.0F, size, size, size, size, size, size);
         }
      });
      HudElementRegistry.replaceElement(VanillaHudElements.HEALTH_BAR, (old) -> (g, t) -> {
            if (!active("no_pain")) {
               old.extractRenderState(g, t);
            } else {
               Minecraft mc = Minecraft.getInstance();
               if (mc.player != null && !mc.player.isCreative() && !mc.player.isSpectator()) {
                  g.text(mc.font, "§7Боль отменена", g.guiWidth() / 2 - 91, g.guiHeight() - 39, -1, true);
               }
            }
         });
   }
}
