package ru.korol;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class DevTest4 {
   private static ServerPlayer p;
   private static int t = -1;
   private static boolean registered;
   private static final String[] IDS = new String[]{"tiny", "portrait", "sun", "music", "carpet", "pig_boss", "cows_fly", "loud_joy", "numbers", "snail", "swap", "commentator", "sugar_food", "sky_mail", "favorite"};
   private static final Set<String> FRONT = Set.of("tiny", "numbers", "favorite", "pig_boss", "loud_joy", "commentator");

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

   private static void look(Vec3 at) {
      Vec3 d = at.subtract(p.getEyePosition());
      float yaw = (float)(Mth.atan2(d.z, d.x) * (double)(180F / (float)Math.PI)) - 90.0F;
      float pitch = (float)(-(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * (double)(180F / (float)Math.PI)));
      p.teleportTo(p.level(), p.getX(), p.getY(), p.getZ(), Set.of(), yaw, pitch, true);
   }

   private static void step(ServerLevel l) {
      if (t > 300 && t < 4000 && (Arrest.busy(p) || Law.pending(p))) {
         Arrest.pardon(p);
         Law.reset();
         Arrest.clearImmunity(p);
      }

      if (t == 40) {
         Korol.state.paused = true;
         cmd(l, "time set 1000");
         cmd(l, "weather clear");
         cmd(l, "gamerule advance_time false");
         p.setGameMode(GameType.SURVIVAL);
         p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 12000, 4));
         BlockPos c0 = p.blockPosition();

         for(int dx = -24; dx <= 24; ++dx) {
            for(int dz = -24; dz <= 24; ++dz) {
               for(int dy = -3; dy <= 24; ++dy) {
                  BlockPos q = c0.offset(dx, dy, dz);
                  BlockState st = l.getBlockState(q);
                  if (st.is(BlockTags.LEAVES) || st.is(BlockTags.LOGS)) {
                     l.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
                  }
               }
            }
         }

         for(Chicken ch : l.getEntitiesOfClass(Chicken.class, p.getBoundingBox().inflate((double)64.0F))) {
            ch.discard();
         }
      }

      if (t == 80) {
         Vec3 f = p.getLookAngle().multiply((double)1.0F, (double)0.0F, (double)1.0F).normalize();
         Vec3 at = p.position().add(f.scale((double)6.0F));
         Mob hen = (Mob)EntityTypes.CHICKEN.create(l, EntitySpawnReason.COMMAND);
         hen.snapTo(at.x, (double)l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z)), at.z, 0.0F, 0.0F);
         l.addFreshEntity(hen);
      }

      if (t == 90) {
         Arrest.clearImmunity(p);
         Law.violate(p, "Тест: курица в небе");
      }

      if (t == 115) {
         List<Chicken> hs = l.getEntitiesOfClass(Chicken.class, p.getBoundingBox().inflate((double)20.0F));
         if (!hs.isEmpty()) {
            look(((Chicken)hs.get(0)).position().add((double)0.0F, (double)0.5F, (double)0.0F));
         }
      }

      if (t == 125) {
         log("SHOT chicken1");
      }

      if (t == 150) {
         List<Chicken> hs = l.getEntitiesOfClass(Chicken.class, p.getBoundingBox().inflate((double)30.0F));
         if (!hs.isEmpty()) {
            look(((Chicken)hs.get(0)).position().add((double)0.0F, (double)0.5F, (double)0.0F));
         }
      }

      if (t == 158) {
         log("SHOT chicken2");
      }

      if (t == 260) {
         Arrest.pardon(p);
         Law.reset();
      }

      int base = 320;
      int slot = 180;
      if (t >= base && t < base + slot * IDS.length) {
         int i = (t - base) / slot;
         int k = (t - base) % slot;
         String id = IDS[i];
         if (k == 0) {
            Decrees.start(l.getServer(), id);
            if (id.equals("sugar_food")) {
               p.getInventory().add(new ItemStack(Items.COOKED_BEEF, 5));
            }

            if (id.equals("music")) {
               Korol.later(302, () -> p.setLastClientInput(new Input(false, false, false, false, true, false, false)));
            }
         }

         if (k == 40 && FRONT.contains(id)) {
            KNet.cam(p, 2);
         }

         if (k == 60 && id.equals("sky_mail")) {
            look(p.position().add(p.getLookAngle().multiply((double)1.0F, (double)0.0F, (double)1.0F).normalize().scale((double)6.0F)).add((double)0.0F, (double)12.0F, (double)0.0F));
         }

         if (k == 100) {
            log("SHOT d{} {}", i, id);
         }

         if (k == 150) {
            KNet.cam(p, 0);
            Decrees.stop(l.getServer(), id, false);
         }
      }

      int fin = base + slot * IDS.length + 40;
      if (t == fin) {
         Throne.invite(l.getServer());
      }

      if (t == fin + 100) {
         log("SHOT invite");
      }

      if (t == fin + 120) {
         Throne.start(l.getServer());
      }

      if (t == fin + 200) {
         log("SHOT hall");
      }

      if (t == fin + 900 + 60) {
         log("SHOT pits");
      }

      if (t == fin + 900 + 100) {
         try {
            Field fg = Throne.class.getDeclaredField("good");
            fg.setAccessible(true);
            Field fh = Throne.class.getDeclaredField("hall");
            fh.setAccessible(true);
            int good = fg.getInt((Object)null);
            BlockPos h = (BlockPos)fh.get((Object)null);
            double x = (double)h.getX() + (good == 0 ? (double)4.0F : (double)13.0F);
            p.teleportTo(l, x, (double)h.getY() + (double)0.5F, (double)h.getZ() + (double)10.0F, Set.of(), 180.0F, 0.0F, true);
            log("прыгаю в яму {}", good + 1);
         } catch (Exception e) {
            log("не прыгнул {}", e.toString());
         }
      }

      if (t == fin + 900 + 160) {
         log("SHOT crowned finaleDone={}", Korol.state.finaleDone);
      }

      if (t == fin + 900 + 180) {
         KNet.cam(p, 2);
      }

      if (t == fin + 900 + 220) {
         log("SHOT crownfront");
      }

      if (t == fin + 900 + 260) {
         KNet.cam(p, 0);
         log("DONE");
         t = -1;
      }

   }
}
