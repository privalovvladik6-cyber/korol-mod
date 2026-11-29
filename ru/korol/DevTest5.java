package ru.korol;

import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class DevTest5 {
   private static ServerPlayer p;
   private static int t = -1;
   private static boolean registered;

   static void schedule(ServerPlayer player) {
      p = player;
      t = 0;
      if (!registered) {
         registered = true;
         ServerTickEvents.END_SERVER_TICK.register((ServerTickEvents.EndTick)(s) -> {
            if (t >= 0 && p != null) {
               ++t;

               try {
                  step(p.level());
               } catch (Exception e) {
                  Korol.LOG.error("[devtest] ошибка", e);
                  log("DONE (ошибка)");
                  t = -1;
               }

            }
         });
      }
   }

   private static void log(String m, Object... a) {
      Korol.LOG.info("[devtest] " + m, a);
   }

   private static void cmd(ServerLevel l, String c) {
      l.getServer().getCommands().performPrefixedCommand(l.getServer().createCommandSourceStack().withSuppressedOutput(), c);
   }

   private static void tpLook(ServerLevel l, Vec3 from, Vec3 at) {
      Vec3 d = at.subtract(from.add((double)0.0F, 1.62, (double)0.0F));
      float yaw = (float)(Mth.atan2(d.z, d.x) * (double)(180F / (float)Math.PI)) - 90.0F;
      float pitch = (float)(-(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * (double)(180F / (float)Math.PI)));
      p.teleportTo(l, from.x, from.y, from.z, Set.of(), yaw, pitch, true);
   }

   private static Vec3 ground(ServerLevel l, double x, double z) {
      return new Vec3(x, (double)l.getHeight(Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)), z);
   }

   private static void step(ServerLevel l) {
      if (t > 60 && (Arrest.busy(p) || Law.pending(p))) {
         Arrest.pardon(p);
         Law.reset();
      }

      int[] c = Korol.state.castle;
      int[] pz = Korol.state.plaza;
      int[] sq = Korol.state.square;
      int[] cn = Korol.state.cannon;
      switch (t) {
         case 40:
            Korol.state.paused = true;
            cmd(l, "time set 1000");
            cmd(l, "weather clear");
            cmd(l, "gamerule advance_time false");
            p.setGameMode(GameType.SURVIVAL);
            p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 18000, 4));
            break;
         case 500:
            log("постройки: площадь {} замок {} площадь-у-замка {} пушка {}", sq != null, c != null, pz != null && pz[1] != -999, cn != null);
            break;
         case 520:
            if (pz != null) {
               tpLook(l, new Vec3((double)(pz[0] + pz[3]) / (double)2.0F + (double)0.5F, (double)pz[1], (double)pz[4] + (double)0.5F), new Vec3((double)(pz[0] + pz[3]) / (double)2.0F, (double)(pz[1] + 4), (double)(pz[2] - 4)));
            }
            break;
         case 560:
            log("SHOT plaza");
            break;
         case 580:
            if (pz != null) {
               tpLook(l, new Vec3((double)pz[0] + (double)3.5F, (double)pz[1], (double)pz[2] + (double)9.5F), new Vec3((double)pz[0] + (double)3.5F, (double)pz[1] + (double)0.5F, (double)pz[2] + (double)4.5F));
            }
            break;
         case 600:
            log("SHOT toilet");
            break;
         case 610:
            int[] tt = Korol.state.toilet;
            if (tt != null) {
               for(int i = 0; i < 4; ++i) {
                  KingWorld2.onUseBlock(p, new BlockPos(tt[0], tt[1], tt[2]));
               }
            }
            break;
         case 640:
            if (sq != null) {
               tpLook(l, new Vec3((double)sq[0] - (double)9.5F, (double)sq[1], (double)sq[2] + (double)12.5F), new Vec3((double)sq[0] - (double)9.5F, (double)(sq[1] + 1), (double)(sq[2] + 4)));
            }
            break;
         case 670:
            log("SHOT stable");
            break;
         case 690:
            if (sq != null) {
               tpLook(l, new Vec3((double)sq[0] + (double)39.5F, (double)sq[1], (double)sq[2] + (double)16.5F), new Vec3((double)sq[0] + (double)39.5F, (double)(sq[1] + 2), (double)(sq[2] + 6)));
            }
            break;
         case 720:
            log("SHOT bank");

            for(Villager v : l.getEntitiesOfClass(Villager.class, p.getBoundingBox().inflate((double)20.0F), (x) -> x.entityTags().contains("korol_bank"))) {
               p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT, 10));
               log("вклад в банк: {}", KingWorld2.onUseEntity(p, v));
            }
            break;
         case 740:
            if (cn != null) {
               tpLook(l, new Vec3((double)cn[0] + (double)0.5F, (double)cn[1], (double)cn[2] + (double)6.5F), new Vec3((double)cn[0] + (double)0.5F, (double)cn[1] + (double)1.5F, (double)(cn[2] - 3)));
            }
            break;
         case 770:
            log("SHOT cannon");
            break;
         case 780:
            if (cn != null) {
               p.teleportTo(l, (double)cn[0] + (double)0.5F, (double)cn[1], (double)cn[2] + (double)0.5F, Set.of(), 180.0F, -30.0F, true);
            }
            break;
         case 800:
            log("SHOT launch y={}", (int)p.getY());
            break;
         case 1000:
            Decrees.start(l.getServer(), "salute");
            Decrees.start(l.getServer(), "pig_farm");
            log("наложение: активно {} ({})", Korol.state.active.size(), ((KState.Active)Korol.state.active.get(0)).id);
            break;
         case 1040:
            List<Pig> pigs = l.getEntitiesOfClass(Pig.class, p.getBoundingBox().inflate((double)30.0F), (x) -> x.entityTags().contains("korol_farm"));
            log("свиней: {}", pigs.size());
            if (!pigs.isEmpty()) {
               tpLook(l, p.position(), ((Pig)pigs.get(0)).position());
            }
            break;
         case 1070:
            log("SHOT pigs");
            break;
         case 1100:
            Decrees.start(l.getServer(), "salute");
            break;
         case 1130:
            log("свиньи убраны: {}", l.getEntitiesOfClass(Pig.class, p.getBoundingBox().inflate((double)40.0F), (x) -> x.entityTags().contains("korol_farm")).isEmpty());
            break;
         case 1360:
            log("SHOT salute");
            break;
         case 1400:
            Decrees.start(l.getServer(), "horse_neck");
            KNet.cam(p, 1);
            break;
         case 1460:
            log("SHOT horse");

            for(AbstractHorse h : l.getEntitiesOfClass(AbstractHorse.class, p.getBoundingBox().inflate((double)5.0F))) {
               log("лошадь dy={}", h.getY() - p.getY());
            }
            break;
         case 1470:
            p.teleportTo(l, p.getX(), p.getY(), p.getZ(), Set.of(), p.getYRot(), 25.0F, true);
            break;
         case 1490:
            log("SHOT horse2");
            break;
         case 1500:
            KNet.cam(p, 0);
            log("до отпуска {}", p.blockPosition().toShortString());
            Decrees.start(l.getServer(), "vacation");
            break;
         case 1560:
            log("SHOT vacation at {}", p.blockPosition().toShortString());
            break;
         case 1600:
            Decrees.stop(l.getServer(), "vacation", true);
            log("после отпуска {}", p.blockPosition().toShortString());
            break;
         case 1700:
            log("DONE");
            t = -1;
      }

   }
}
