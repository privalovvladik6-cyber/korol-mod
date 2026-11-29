package ru.korol;

import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class DevTest3 {
   private static ServerPlayer p;
   private static int t = -1;
   private static boolean registered;
   private static BlockPos o;
   private static BlockPos statueAt;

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

   private static void tpLook(Vec3 from, Vec3 at) {
      Vec3 d = at.subtract(from.add((double)0.0F, 1.62, (double)0.0F));
      float yaw = (float)(Mth.atan2(d.z, d.x) * (double)(180F / (float)Math.PI)) - 90.0F;
      float pitch = (float)(-(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * (double)(180F / (float)Math.PI)));
      p.teleportTo(p.level(), from.x, from.y, from.z, Set.of(), yaw, pitch, true);
   }

   private static Vec3 v(double x, double y, double z) {
      return new Vec3((double)o.getX() + x, (double)o.getY() + y, (double)o.getZ() + z);
   }

   private static void step(ServerLevel l) {
      switch (t) {
         case 40:
            Korol.state.paused = true;
            KingWorld.queueTicks = 600;
            cmd(l, "time set 1000");
            cmd(l, "weather clear");
            cmd(l, "gamerule advance_time false");
            p.setGameMode(GameType.SURVIVAL);
            break;
         case 60:
            KingWorld.buildSquare(l, p);
            KingWorld.buildCastle(l, p);
            int[] s = Korol.state.square;
            o = new BlockPos(s[0], s[1], s[2]);
            log("площадь {} замок {}", o.toShortString(), Korol.state.castle == null ? "нет" : Korol.state.castle[0] + "," + Korol.state.castle[1] + "," + Korol.state.castle[2]);
            break;
         case 80:
            tpLook(v((double)16.0F, (double)0.0F, (double)17.0F), v((double)16.0F, (double)2.0F, (double)4.0F));
            break;
         case 110:
            log("SHOT square");
            break;
         case 130:
            tpLook(v((double)12.0F, (double)0.0F, (double)11.0F), v((double)6.0F, (double)2.0F, (double)19.0F));
            break;
         case 160:
            log("SHOT board");
            break;
         case 180:
            tpLook(v((double)5.5F, (double)0.0F, (double)6.5F), v((double)5.5F, (double)1.5F, (double)2.5F));
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE, 16));
            break;
         case 190:
            for(Villager vi : l.getEntitiesOfClass(Villager.class, p.getBoundingBox().inflate((double)6.0F), (x) -> x.entityTags().contains("korol_tax"))) {
               log("налог: {} уплачено {}", KingWorld.onUseEntity(p, vi), Korol.state.rec(p.getUUID().toString()).taxPaid);
            }
            break;
         case 210:
            log("SHOT tax");
            break;
         case 230:
            tpLook(v((double)28.5F, (double)0.0F, (double)4.5F), v((double)16.0F, (double)1.5F, (double)4.5F));
            break;
         case 270:
            log("SHOT queue inQueue={}", KingWorld.inQueue(p));
            break;
         case 900:
            StringBuilder sb = new StringBuilder();

            for(int i = 0; i < p.getInventory().getContainerSize(); ++i) {
               ItemStack s = p.getInventory().getItem(i);
               if (!s.isEmpty()) {
                  sb.append(s.getHoverName().getString()).append("x").append(s.getCount()).append("; ");
               }
            }

            log("после очереди: {}", sb);
            break;
         case 920:
            int[] c = Korol.state.castle;
            if (c != null) {
               Vec3 from = new Vec3((double)c[0] + (double)26.5F, (double)0.0F, (double)c[2] + (double)26.5F);
               int y = l.getHeight(Types.MOTION_BLOCKING, Mth.floor(from.x), Mth.floor(from.z));
               tpLook(new Vec3(from.x, (double)Math.max(y, c[1] + 6), from.z), new Vec3((double)c[0], (double)(c[1] + 8), (double)c[2]));
               p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0));
               p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 2000, 4));
               KingWorld.kingVoice(l.getServer());
            }
            break;
         case 960:
            log("SHOT castle");
            break;
         case 980:
            tpLook(v((double)16.0F, (double)0.0F, (double)17.0F), v((double)16.0F, (double)0.0F, (double)40.0F));
            KingWorld.giftStatue(l, p);
            break;
         case 990:
            for(int[] b : Korol.state.protectedBoxes) {
               if (b[4] - b[1] == 8) {
                  statueAt = new BlockPos(b[0] + 2, b[1] + 2, b[2] + 2);
                  tpLook(Vec3.atCenterOf(statueAt).add((double)-7.0F, (double)-2.5F, (double)-7.0F), Vec3.atCenterOf(statueAt).add((double)0.0F, (double)3.0F, (double)0.0F));
               }
            }
            break;
         case 1010:
            log("SHOT statue statues={}", Korol.state.statues);
            break;
         case 1030:
            if (statueAt == null) {
               statueAt = p.blockPosition();
            }

            DevTest3.BlockState0.before = l.getBlockState(statueAt).getBlock().toString();
            boolean ok = p.gameMode.destroyBlock(statueAt);
            log("ломаю статую {} ({}): {} -> блок после {} арест/донос {}", statueAt.toShortString(), DevTest3.BlockState0.before, ok, l.getBlockState(statueAt).getBlock(), Arrest.busy(p) || Law.pending(p));
            break;
         case 1040:
            Arrest.pardon(p);
            Law.reset();
            break;
         case 1080:
            Decrees.start(l.getServer(), "hand_tax");
            break;
         case 1300:
            log("рука: {}", Decrees3.handless.contains(p.getUUID()));
            break;
         case 1320:
            log("SHOT hand");
            break;
         case 1330:
            KNet.cam(p, 2);
            break;
         case 1360:
            log("SHOT handfront");
            break;
         case 1420:
            KNet.cam(p, 0);
            Decrees.stop(l.getServer(), "hand_tax", true);
            Decrees.start(l.getServer(), "eye_tax");
            break;
         case 1640:
            log("SHOT eye глаз={}", Decrees3.eyeless.contains(p.getUUID()));
            break;
         case 1680:
            Decrees.stop(l.getServer(), "eye_tax", true);
            Decrees.start(l.getServer(), "teeth_tax");
            break;
         case 1900:
            log("зубы: {}, есть стейк запрещено: {}, суп: {}", Decrees3.toothless.contains(p.getUUID()), Decrees3.forbidEat(p, new ItemStack(Items.COOKED_BEEF)), Decrees3.forbidEat(p, new ItemStack(Items.MUSHROOM_STEW)));
            break;
         case 1920:
            log("SHOT teeth");
            break;
         case 1960:
            Decrees.stop(l.getServer(), "teeth_tax", true);
            log("DONE");
            t = -1;
      }

   }

   private static final class BlockState0 {
      static String before;
   }
}
