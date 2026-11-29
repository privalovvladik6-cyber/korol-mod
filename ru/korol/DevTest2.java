package ru.korol;

import java.util.ArrayList;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class DevTest2 {
   private static ServerPlayer p;
   private static int t = -1;
   private static boolean registered;
   private static Arrest.Stage lastStage;
   private static int stageT;
   private static int arrests;
   private static int afterT = -1;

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
      Vec3 d = at.subtract(p.getEyePosition());
      float yaw = (float)(Mth.atan2(d.z, d.x) * (double)(180F / (float)Math.PI)) - 90.0F;
      float pitch = (float)(-(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * (double)(180F / (float)Math.PI)));
      p.teleportTo(p.level(), p.getX(), p.getY(), p.getZ(), Set.of(), yaw, pitch, true);
   }

   private static void step(ServerLevel l) {
      Arrest.Case c = Arrest.get(p);
      if (c != null) {
         watch(l, c);
      } else {
         if (lastStage != null) {
            lastStage = null;
            afterT = 0;
            KNet.cam(p, 0);
            log("арест закончен, режим={}", p.gameMode.getGameModeForPlayer());
         }

         if (afterT >= 0) {
            ++afterT;
            if (afterT == 30) {
               if (arrests < 3) {
                  Arrest.clearImmunity(p);
                  Arrest.dispatch(p, "Тест второго этапа", 10);
               } else {
                  afterT = -1;
                  t = 990;
               }
            }

         } else {
            switch (t) {
               case 40:
                  Korol.state.paused = true;
                  Korol.config.sentenceSecMin = 25;
                  Korol.config.sentenceSecMax = 26;
                  Korol.config.immunitySec = 1;
                  cmd(l, "time set 1000");
                  cmd(l, "weather clear");
                  cmd(l, "gamerule advance_time false");
                  p.setGameMode(GameType.SURVIVAL);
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

                  Sites.ensure(l, p);
                  Arrest.forced.add(Sites.Kind.WHEEL);
                  Arrest.forced.add(Sites.Kind.POTATO);
                  Arrest.forced.add(Sites.Kind.PARKOUR);
                  break;
               case 60:
                  Arrest.dispatch(p, "Тест второго этапа", 10);
                  break;
               case 1000:
                  Decrees.start(l.getServer(), "kiosk");
                  break;
               case 1060:
                  Entity vendor = null;

                  for(Villager v : l.getEntitiesOfClass(Villager.class, p.getBoundingBox().inflate((double)16.0F), (v) -> v.entityTags().contains("korol_npc"))) {
                     vendor = v;
                  }

                  if (vendor != null) {
                     lookAt(vendor.position().add((double)0.0F, 1.4, (double)0.0F));
                  }

                  log("киоск: продавец {}", vendor != null);
                  ItemStack coupon = Decrees2.Kiosk.coupon(1);
                  p.setItemInHand(InteractionHand.MAIN_HAND, coupon);
                  p.getInventory().add(new ItemStack(Items.COOKED_BEEF, 3));
                  if (vendor != null) {
                     log("обмен талона: {}", Decrees.onUseEntity(p, vendor));
                  }
                  break;
               case 1080:
                  log("SHOT kiosk");
                  StringBuilder sb = new StringBuilder();

                  for(int i = 0; i < p.getInventory().getContainerSize(); ++i) {
                     ItemStack s = p.getInventory().getItem(i);
                     if (!s.isEmpty()) {
                        sb.append(s.getHoverName().getString()).append("x").append(s.getCount()).append("; ");
                     }
                  }

                  log("инвентарь после киоска: {}", sb);
                  break;
               case 1120:
                  Decrees.stop(l.getServer(), "kiosk", false);
                  Vec3 f = p.getLookAngle().multiply((double)1.0F, (double)0.0F, (double)1.0F).normalize();
                  BlockPos b = BlockPos.containing(p.position().add(f.scale((double)6.0F)));

                  for(int y = 0; y < 10; ++y) {
                     l.setBlock(b.above(y), Blocks.COBBLESTONE.defaultBlockState(), 3);
                  }

                  lookAt(Vec3.atCenterOf(b.above(4)));
                  log("башня у {}", b.toShortString());
                  break;
               case 1140:
                  log("SHOT tower");
                  break;
               case 1170:
                  Decrees.start(l.getServer(), "height");
                  break;
               case 1220:
                  log("SHOT cut");
                  break;
               case 1240:
                  Decrees.stop(l.getServer(), "height", false);
                  Decrees.start(l.getServer(), "weak");
                  Decrees.start(l.getServer(), "census");
                  Decrees.start(l.getServer(), "mail");
                  break;
               case 1290:
                  log("слабость: макс. здоровье {}", p.getMaxHealth());
                  DevTest.testUpgraderPublic(l, p);
                  break;
               case 1320:
                  log("SHOT weak");
                  break;
               case 2470:
                  log("SHOT census zero={}", Decrees2.Census.isZero(p));
                  break;
               case 2480:
                  ItemEntity it = new ItemEntity(l, p.getX(), p.getY() + 0.3, p.getZ(), new ItemStack(Items.APPLE));
                  it.setPickUpDelay(0);
                  l.addFreshEntity(it);
                  break;
               case 2540:
                  long left = (long)l.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate((double)2.0F), (e) -> e.getItem().is(Items.APPLE)).size();
                  log("гражданин №0: яблоко на земле {}", left);
                  break;
               case 2600:
                  for(KState.Active a : new ArrayList(Korol.state.active)) {
                     Decrees.stop(l.getServer(), a.id, false);
                  }

                  log("после отмены: макс. здоровье {}", p.getMaxHealth());
                  break;
               case 2660:
                  log("DONE");
                  t = -1;
            }

         }
      }
   }

   private static void watch(ServerLevel l, Arrest.Case c) {
      if (c.stage != lastStage) {
         lastStage = c.stage;
         stageT = 0;
         log("этап {} место {}", c.stage, c.site);
         if (c.stage == Arrest.Stage.SERVING) {
            ++arrests;
         }
      }

      ++stageT;
      if (c.stage == Arrest.Stage.SERVING) {
         switch (c.site) {
            case WHEEL:
               if (stageT == 20) {
                  log("SHOT wheel");
               }

               if (stageT > 30) {
                  p.setLastClientInput(new Input(true, false, false, false, false, false, false));
               }

               if (stageT == 45) {
                  KNet.cam(p, 2);
               }

               if (stageT == 70) {
                  log("SHOT wheelfront done={}", c.done);
               }

               if (stageT == 120) {
                  KNet.cam(p, 0);
               }
               break;
            case POTATO:
               if (stageT == 20) {
                  log("SHOT potato");
               }

               if (stageT == 40 || stageT == 60) {
                  BlockPos b = BlockPos.containing(p.position()).offset(stageT == 40 ? 1 : -1, 0, 1);
                  log("рву картошку {} -> {} ({})", b.toShortString(), p.gameMode.destroyBlock(b), c.done);
               }
               break;
            case PARKOUR:
               if (stageT == 3) {
                  KNet.cam(p, 1);
               }

               if (stageT == 30) {
                  log("SHOT parkour");
               }

               if (stageT == 50) {
                  Vec3 g = Sites.atv((double)59.5F, (double)0.0F, (double)24.5F);
                  p.teleportTo(l, g.x, g.y, g.z, Set.of(), 0.0F, 0.0F, true);
               }

               if (stageT == 80) {
                  KNet.cam(p, 0);
               }
         }

      }
   }
}
