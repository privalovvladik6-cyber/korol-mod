package ru.korol;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class DevTest {
   private static ServerPlayer p;
   private static int t = -1;
   private static boolean registered;
   private static Arrest.Stage lastStage;
   private static Sites.Kind lastSite;
   private static int stageT;
   private static int arrests;
   private static int afterT = -1;
   private static Vec3 base;
   private static CartEntity demo;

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

   private static void lookAt(Vec3 at) {
      Vec3 from = p.getEyePosition();
      Vec3 d = at.subtract(from);
      float yaw = (float)(Mth.atan2(d.z, d.x) * (double)(180F / (float)Math.PI)) - 90.0F;
      float pitch = (float)(-(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * (double)(180F / (float)Math.PI)));
      if (p.isPassenger()) {
         p.setYRot(yaw);
         p.setXRot(pitch);
         p.connection.teleport(p.getX(), p.getY(), p.getZ(), yaw, pitch);
      } else {
         p.teleportTo(p.level(), p.getX(), p.getY(), p.getZ(), Set.of(), yaw, pitch, true);
      }

   }

   private static void step(ServerLevel l) {
      Arrest.Case c = Arrest.get(p);
      if (c != null) {
         watchArrest(l, c);
      } else {
         if (lastStage != null) {
            log("арест закончен: {} → {} дома={} режим={}", lastSite, lastStage, p.blockPosition().toShortString(), p.gameMode.getGameModeForPlayer());
            lastStage = null;
            afterT = 0;
            KNet.cam(p, 0);
         }

         if (afterT >= 0) {
            ++afterT;
            if (afterT == 40) {
               if (arrests == 1) {
                  log("SHOT home");
               }

               if (arrests < 3) {
                  Arrest.clearImmunity(p);
                  Law.violate(p, arrests == 1 ? "Тест: громко думал о Короле" : "Тест: стоял слишком красиво");
               } else {
                  afterT = -1;
                  t = 4990;
               }
            }

         } else {
            switch (t) {
               case 40:
                  Korol.state.paused = true;
                  Korol.config.sentenceSecMin = 14;
                  Korol.config.sentenceSecMax = 16;
                  Korol.config.immunitySec = 1;
                  cmd(l, "time set 1000");
                  cmd(l, "weather clear");
                  cmd(l, "gamerule advance_time false");
                  cmd(l, "gamerule advance_weather false");
                  p.setGameMode(GameType.SURVIVAL);

                  for(Chicken ch : l.getEntitiesOfClass(Chicken.class, p.getBoundingBox().inflate((double)64.0F))) {
                     ch.discard();
                  }

                  long t0 = System.currentTimeMillis();
                  Sites.ensure(l, p);
                  log("территория {} за {} мс", Sites.at(0, 0, 0).toShortString(), System.currentTimeMillis() - t0);
                  Arrest.forced.add(Sites.Kind.QUARRY);
                  Arrest.forced.add(Sites.Kind.PRISON);
                  Arrest.forced.add(Sites.Kind.SHAME);
                  base = p.position();
                  BlockPos c0 = p.blockPosition();

                  for(int dx = -22; dx <= 22; ++dx) {
                     for(int dz = -22; dz <= 22; ++dz) {
                        for(int dy = -3; dy <= 24; ++dy) {
                           BlockPos q = c0.offset(dx, dy, dz);
                           BlockState st = l.getBlockState(q);
                           if (st.is(BlockTags.LEAVES) || st.is(BlockTags.LOGS)) {
                              l.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
                           }
                        }
                     }
                  }

                  testUpgrader(l);
                  break;
               case 120:
                  log("SHOT welcome");
                  break;
               case 140:
                  demoCart(l);
                  break;
               case 165:
                  if (demo != null) {
                     lookAt(demo.position().add((double)0.0F, (double)1.0F, (double)0.0F));
                  }
                  break;
               case 170:
                  log("SHOT demo1");
                  break;
               case 200:
                  if (demo != null) {
                     demo.target = demo.position().add(demo.getLookAngle().scale((double)-30.0F));
                  }
                  break;
               case 235:
                  if (demo != null) {
                     lookAt(demo.position().add((double)0.0F, (double)1.0F, (double)0.0F));
                  }
                  break;
               case 240:
                  log("SHOT demo2");
                  break;
               case 270:
                  if (demo != null) {
                     demo.discardAll();
                  }

                  demo = null;
                  break;
               case 300:
                  Decrees.start(l.getServer(), "no_jump");
                  break;
               case 340:
                  log("SHOT decree");
                  break;
               case 400:
                  Decrees.start(l.getServer(), "pig_citizens");
                  Decrees.start(l.getServer(), "no_pain");
                  break;
               case 460:
                  log("SHOT hud");
                  Vec3 f = p.getLookAngle().multiply((double)1.0F, (double)0.0F, (double)1.0F).normalize();
                  Vec3 pigAt = p.position().add(f.scale((double)3.0F));
                  Vec3 henAt = p.position().add(f.scale((double)7.0F)).add(f.z * (double)2.0F, (double)0.0F, -f.x * (double)2.0F);
                  Mob pig = (Mob)EntityTypes.PIG.create(l, EntitySpawnReason.COMMAND);
                  pig.snapTo(pigAt.x, groundY(l, pigAt), pigAt.z, 0.0F, 0.0F);
                  l.addFreshEntity(pig);
                  Mob hen = (Mob)EntityTypes.CHICKEN.create(l, EntitySpawnReason.COMMAND);
                  hen.snapTo(henAt.x, groundY(l, henAt), henAt.z, 0.0F, 0.0F);
                  l.addFreshEntity(hen);
                  break;
               case 475:
                  List<Pig> pigs = l.getEntitiesOfClass(Pig.class, p.getBoundingBox().inflate((double)6.0F));
                  if (!pigs.isEmpty()) {
                     ((Pig)pigs.get(0)).hurtServer(l, l.damageSources().playerAttack(p), 1000.0F);
                  }

                  log("свинья убита, доносчиц: {}", Law.pending(p));
                  break;
               case 482:
                  List<Chicken> hens = l.getEntitiesOfClass(Chicken.class, p.getBoundingBox().inflate((double)20.0F), (chx) -> chx.hasCustomName());
                  if (!hens.isEmpty()) {
                     lookAt(((Chicken)hens.get(0)).position().add((double)0.0F, 0.4, (double)0.0F));
                  }
                  break;
               case 490:
                  log("SHOT chicken");
                  break;
               case 5000:
                  decreesPart2(l);
                  break;
               case 5080:
                  log("SHOT cola");
                  break;
               case 5140:
                  Decrees.stop(l.getServer(), "cola", false);

                  for(int i = 9; i < 20; ++i) {
                     p.getInventory().setItem(i, new ItemStack(Items.OAK_LOG, 10 + i));
                  }

                  p.getInventory().setItem(3, new ItemStack(Items.BREAD, 5));
                  Decrees.start(l.getServer(), "pockets");
                  Decrees.start(l.getServer(), "diabetes");
                  break;
               case 5190:
                  int locks = 0;
                  int sugar = 0;
                  int bread = 0;

                  for(int i = 0; i < p.getInventory().getContainerSize(); ++i) {
                     ItemStack s = p.getInventory().getItem(i);
                     if (Decrees.isLock(s)) {
                        ++locks;
                     }

                     if (Decrees.isRation(s)) {
                        sugar += s.getCount();
                     }

                     if (s.is(Items.BREAD)) {
                        bread += s.getCount();
                     }
                  }

                  log("карманы: замков {}, на хранении {}, сахар {}, хлеб {}", locks, Korol.state.rec(p.getUUID().toString()).stored.size(), sugar, bread);
                  Decrees.stop(l.getServer(), "pockets", true);
                  break;
               case 5210:
                  int logs = 0;
                  int locks = 0;

                  for(int i = 0; i < p.getInventory().getContainerSize(); ++i) {
                     ItemStack s = p.getInventory().getItem(i);
                     if (s.is(Items.OAK_LOG)) {
                        logs += s.getCount();
                     }

                     if (Decrees.isLock(s)) {
                        ++locks;
                     }
                  }

                  log("после отмены: брёвен {}, замков {}", logs, locks);
                  int ok = 0;

                  for(String id : new ArrayList(Decrees.ALL.keySet())) {
                     try {
                        Decrees.start(l.getServer(), id);

                        for(int k = 0; k < 40; ++k) {
                           for(Decree d : Decrees.active()) {
                              d.tick(p, (long)k);
                           }
                        }

                        Decrees.stop(l.getServer(), id, false);
                        ++ok;
                     } catch (Exception e) {
                        Korol.LOG.error("[devtest] указ {} упал", id, e);
                     }
                  }

                  log("все указы: {} из {} без ошибок", ok, Decrees.ALL.size());
                  Decrees.finale(l.getServer());
                  break;
               case 5330:
                  log("SHOT finale");
                  break;
               case 5380:
                  log("DONE");
                  t = -1;
            }

         }
      }
   }

   private static void demoCart(ServerLevel l) {
      Vec3 f = p.getLookAngle().multiply((double)1.0F, (double)0.0F, (double)1.0F).normalize();
      Vec3 right = new Vec3(-f.z, (double)0.0F, f.x);
      Vec3 from = p.position().add(f.scale((double)8.0F)).add(right.scale((double)4.0F));
      Vec3 to = p.position().add(f.scale((double)9.0F)).add(right.scale((double)-30.0F));
      demo = (CartEntity)Korol.CART.create(l, EntitySpawnReason.COMMAND);
      demo.managed = true;
      float yaw = (float)(Mth.atan2(to.z - from.z, to.x - from.x) * (double)(180F / (float)Math.PI)) - 90.0F;
      double y = CartEntity.groundY(l, from.x, from.z);
      demo.snapTo(from.x, y, from.z, yaw, 0.0F);
      l.addFreshEntity(demo);
      StaffEntity pu = ((StaffEntity)Korol.STAFF.create(l, EntitySpawnReason.COMMAND)).role(0);
      pu.snapTo(from.x, y, from.z, yaw, 0.0F);
      l.addFreshEntity(pu);
      pu.startRiding(demo, true, false);
      StaffEntity ov = ((StaffEntity)Korol.STAFF.create(l, EntitySpawnReason.COMMAND)).role(1);
      ov.snapTo(from.x, y, from.z, yaw, 0.0F);
      l.addFreshEntity(ov);
      ov.startRiding(demo, true, false);
      Mob v = (Mob)EntityTypes.VILLAGER.create(l, EntitySpawnReason.COMMAND);
      v.setNoAi(true);
      v.snapTo(from.x, y, from.z, yaw, 0.0F);
      l.addFreshEntity(v);
      v.startRiding(demo, true, false);
      demo.target = to;
      demo.speed = 0.1;
   }

   private static double groundY(ServerLevel l, Vec3 v) {
      return (double)l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(v.x), Mth.floor(v.z));
   }

   private static void decreesPart2(ServerLevel l) {
      for(KState.Active a : new ArrayList(Korol.state.active)) {
         Decrees.stop(l.getServer(), a.id, false);
      }

      Vec3 f = p.getLookAngle().multiply((double)1.0F, (double)0.0F, (double)1.0F).normalize();
      BlockPos c = BlockPos.containing(p.position().add(f.scale((double)5.0F)));
      int y = p.getBlockY() - 1;

      for(int dx = -3; dx <= 3; ++dx) {
         for(int dz = -3; dz <= 3; ++dz) {
            l.setBlock(new BlockPos(c.getX() + dx, y, c.getZ() + dz), Blocks.WATER.defaultBlockState(), 3);
            l.setBlock(new BlockPos(c.getX() + dx, y + 1, c.getZ() + dz), Blocks.AIR.defaultBlockState(), 3);
         }
      }

      lookAt(new Vec3((double)c.getX() + (double)0.5F, (double)y + (double)0.5F, (double)c.getZ() + (double)0.5F));
      Decrees.start(l.getServer(), "cola");
   }

   private static void watchArrest(ServerLevel l, Arrest.Case c) {
      if (c.stage != lastStage) {
         lastStage = c.stage;
         lastSite = c.site;
         stageT = 0;
         log("этап {} место {}", c.stage, c.site);
         if (c.stage == Arrest.Stage.SERVING) {
            ++arrests;
         }
      }

      ++stageT;
      switch (c.stage) {
         case COMING:
            if (c.cart != null && stageT >= 6 && stageT <= 14) {
               lookAt(c.cart.position().add((double)0.0F, (double)1.0F, (double)0.0F));
            }

            if (stageT == 12) {
               log("SHOT cart d={}", c.cart == null ? (double)-1.0F : c.cart.distH(p.position()));
            }
            break;
         case TO_SITE:
            if (stageT == 3) {
               KNet.cam(p, 1);
            }

            if (stageT == 3) {
               lookAt(c.cart.position().add(c.cart.getLookAngle().scale((double)5.0F)).add((double)0.0F, 1.2, (double)0.0F));
            }

            if (stageT == 30 && arrests == 0) {
               log("SHOT ride");
            }

            if (stageT == 60) {
               KNet.cam(p, 2);
            }

            if (stageT == 90 && arrests == 0) {
               log("SHOT ridefront");
            }

            if (stageT == 130) {
               KNet.cam(p, 0);
            }
            break;
         case SERVING:
            if (stageT == 1) {
               KNet.cam(p, 0);
            }

            if (c.site == Sites.Kind.QUARRY) {
               if (stageT == 30) {
                  log("SHOT quarry norm={}", c.norm);
               }

               if (stageT == 50 || stageT == 70 || stageT == 90) {
                  BlockPos below = p.blockPosition().below();
                  boolean ok = p.gameMode.destroyBlock(below);
                  log("копаю {} -> {}, сделано {}/{}", below.toShortString(), ok, c.done, c.norm);
               }
            }

            if (c.site == Sites.Kind.PRISON && stageT == 30) {
               log("SHOT prison");
            }

            if (c.site == Sites.Kind.SHAME) {
               if (stageT == 40) {
                  log("SHOT shame");
               }

               if (stageT == 60) {
                  KNet.cam(p, 2);
               }

               if (stageT == 90) {
                  log("SHOT shamefront");
               }

               if (stageT == 140) {
                  KNet.cam(p, 0);
               }
            }
            break;
         case HOME:
            if (stageT == 3) {
               KNet.cam(p, 1);
            }

            if (stageT == 25 && arrests == 1) {
               log("SHOT ridehome");
            }
      }

   }

   static void testUpgraderPublic(ServerLevel l, ServerPlayer pl) {
      p = pl;
      testUpgrader(l);
   }

   private static void testUpgrader(ServerLevel l) {
      try {
         Class<?> cls = Class.forName("net.execheinz.upgrader.menu.UpgraderMenu");
         Object menu = cls.getConstructor(Integer.TYPE, Inventory.class).newInstance(999, p.getInventory());
         Field fInput = cls.getDeclaredField("input");
         fInput.setAccessible(true);
         Field fWin = cls.getDeclaredField("pendingWin");
         fWin.setAccessible(true);
         Field fTarget = cls.getDeclaredField("target");
         fTarget.setAccessible(true);
         Field fCount = cls.getDeclaredField("targetCount");
         fCount.setAccessible(true);
         Method m = cls.getDeclaredMethod("applyResult");
         m.setAccessible(true);
         Container input = (Container)fInput.get(menu);
         int taken = 0;

         for(int i = 0; i < 200; ++i) {
            input.setItem(0, new ItemStack(Items.DIRT, 1));
            fWin.setBoolean(menu, true);
            fTarget.set(menu, Items.DIAMOND);
            fCount.setInt(menu, 1);
            m.invoke(menu);
            if (input.getItem(0).isEmpty()) {
               ++taken;
            }
         }

         log("апгрейд: из 200 выигрышей Король забрал {}", taken);
      } catch (Throwable e) {
         log("апгрейд не проверен: {}", e.toString());
      }

   }
}
