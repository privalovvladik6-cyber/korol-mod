package ru.korol;

import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

final class DevTest6 {
   private static ServerPlayer p;
   private static int t = -1;
   private static int tries;
   private static boolean registered;
   private static long t0;

   static void schedule(ServerPlayer player) {
      p = player;
      t = 0;
      if (!registered) {
         registered = true;
         ServerTickEvents.END_SERVER_TICK.register((ServerTickEvents.EndTick)(s) -> {
            if (t >= 0) {
               ++t;

               try {
                  step(p.level());
               } catch (Exception e) {
                  Korol.LOG.error("[devtest] ошибка", e);
                  Korol.LOG.info("[devtest] DONE");
                  t = -1;
               }

            }
         });
      }
   }

   private static void log(String m, Object... a) {
      Korol.LOG.info("[devtest] " + m, a);
   }

   private static void step(ServerLevel l) {
      if (t == 40) {
         Korol.state.paused = true;
         p.setGameMode(GameType.SURVIVAL);
      }

      if (t == 400) {
         int[] sq = Korol.state.square;
         p.teleportTo(l, (double)sq[0] + (double)5.5F, (double)sq[1], (double)sq[2] + (double)6.5F, Set.of(), 180.0F, 0.0F, true);
         p.getInventory().add(new ItemStack(Items.DIAMOND, 30));
      }

      if (t == 420) {
         log("SHOT agency");
      }

      if (t >= 440 && t % 20 == 0 && tries < 8 && t < 1000) {
         for(Villager v : l.getEntitiesOfClass(Villager.class, p.getBoundingBox().inflate((double)8.0F), (x) -> x.entityTags().contains("korol_travel"))) {
            double y0 = p.getX();
            Travel.use(p, v);
            ++tries;
            t0 = System.currentTimeMillis();
            log("попытка {} алмазов {}", tries, Decrees2.count(p, Items.DIAMOND));
         }
      }

      if (t >= 440 && t < 2000 && t % 10 == 0 && Math.abs(p.getX() - (double)Korol.state.square[0]) > (double)100.0F && tries < 100) {
         log("улетел в {} биом {} за {} мс после оплаты", p.blockPosition().toShortString(), ((ResourceKey)l.getBiome(p.blockPosition()).unwrapKey().get()).identifier(), System.currentTimeMillis() - t0);
         tries = 100;
      }

      if (tries == 100 && t > 0) {
         tries = 101;
         Korol.later(60, () -> log("SHOT swamp"));
         Korol.later(1840, () -> {
            log("вернулся {}", p.blockPosition().toShortString());
            log("DONE");
         });
      }

   }
}
