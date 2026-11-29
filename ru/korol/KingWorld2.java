package ru.korol;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class KingWorld2 {
   private static final RandomSource RNG = RandomSource.create();
   private static final Map<UUID, Long> cannonCd = new HashMap();
   private static final String[] SERVANT_LINES = new String[]{"Король сейчас занят. Он всегда занят", "Не наступайте на золото, его потом протирать", "Я полирую унитаз Короля. Это честь", "Король просил передать: нет", "Аудиенция? Записывайтесь в Министерство очередей", "Говорят, Король иногда чихает. Мы все молимся"};
   private static final String[] GUARD_LINES = new String[]{"Проходите, гражданин. Медленно", "Я вас запомнил", "Никого не пускать. Особенно вас", "Улыбнитесь. Вас снимает Король. Мысленно"};

   private static void set(ServerLevel l, BlockPos p, BlockState s) {
      l.setBlock(p, s, 2);
   }

   private static void sign(ServerLevel l, BlockPos p, int rot, String... lines) {
      set(l, p, (BlockState)Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, rot));
      Sites.text(l, p, lines);
   }

   private static void pad(ServerLevel l, BlockPos o, int w, int d, BlockState floor) {
      for(int x = 0; x < w; ++x) {
         for(int z = 0; z < d; ++z) {
            for(int y = 0; y <= 12; ++y) {
               set(l, o.offset(x, y, z), Blocks.AIR.defaultBlockState());
            }

            set(l, o.offset(x, -1, z), floor);

            for(int y = -2; y >= -24; --y) {
               BlockPos q = o.offset(x, y, z);
               BlockState s = l.getBlockState(q);
               if (!s.isAir() && !s.canBeReplaced() && !s.is(BlockTags.LEAVES) && s.getFluidState().isEmpty()) {
                  break;
               }

               set(l, q, Blocks.STONE_BRICKS.defaultBlockState());
            }
         }
      }

   }

   private static StaffEntity staff(ServerLevel l, Vec3 at, int role, String name, boolean walk) {
      StaffEntity e = ((StaffEntity)Korol.STAFF.create(l, EntitySpawnReason.EVENT)).role(role);
      e.snapTo(at.x, at.y, at.z, RNG.nextFloat() * 360.0F, 0.0F);
      if (name != null) {
         e.setCustomName(Component.literal(name));
         e.setCustomNameVisible(false);
      }

      if (walk) {
         e.setNoAi(false);
         e.addTag("korol_patrol");
      }

      e.addTag("korol_talk");
      l.addFreshEntity(e);
      return e;
   }

   public static void buildPlaza(ServerLevel l) {
      int[] c = Korol.state.castle;
      if (c != null) {
         BlockPos o = new BlockPos(c[0] - 12, c[1], c[2] + 8);
         pad(l, o, 25, 19, Blocks.POLISHED_ANDESITE.defaultBlockState());

         for(int z = 0; z < 19; ++z) {
            set(l, o.offset(12, -1, z), Blocks.GOLD_BLOCK.defaultBlockState());
         }

         sign(l, o.offset(13, 0, 17), 0, "Дорожка из", "чистого золота", "Возьмёте блок —", "сядете");

         for(int x = 0; x < 25; ++x) {
            for(int z = 0; z < 19; ++z) {
               boolean edge = x == 0 || x == 24 || z == 18;
               if (edge && (z != 18 || x < 10 || x > 14)) {
                  set(l, o.offset(x, 0, z), Blocks.STONE_BRICK_WALL.defaultBlockState());
               }
            }
         }

         for(int[] p : new int[][]{{0, 18}, {24, 18}, {0, 0}, {24, 0}, {10, 18}, {14, 18}}) {
            set(l, o.offset(p[0], 1, p[1]), Blocks.STONE_BRICK_WALL.defaultBlockState());
            set(l, o.offset(p[0], 2, p[1]), Blocks.LANTERN.defaultBlockState());
         }

         BlockPos f = o.offset(12, 0, 10);

         for(int x = -3; x <= 3; ++x) {
            for(int z = -3; z <= 3; ++z) {
               boolean ring = Math.abs(x) == 3 || Math.abs(z) == 3;
               set(l, f.offset(x, -1, z), Blocks.QUARTZ_BLOCK.defaultBlockState());
               set(l, f.offset(x, 0, z), ring ? Blocks.QUARTZ_SLAB.defaultBlockState() : Blocks.WATER.defaultBlockState());
            }
         }

         set(l, f, Blocks.QUARTZ_PILLAR.defaultBlockState());
         set(l, f.above(), Blocks.QUARTZ_PILLAR.defaultBlockState());
         set(l, f.above(2), Blocks.GOLD_BLOCK.defaultBlockState());
         set(l, f.above(3), Blocks.WATER.defaultBlockState());
         sign(l, f.offset(0, 0, 4), 0, "Фонтан", "«Слёзы налого-", "плательщиков»", "Пить можно");
         BlockPos t = o.offset(4, 0, 6);
         set(l, t, Blocks.GOLD_BLOCK.defaultBlockState());
         set(l, t.above(), Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE.defaultBlockState());
         set(l, t.north(), Blocks.GOLD_BLOCK.defaultBlockState());
         set(l, t.north().above(), Blocks.GOLD_BLOCK.defaultBlockState());
         set(l, t.north().above(2), (BlockState)Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));

         for(int dx = -1; dx <= 1; ++dx) {
            set(l, t.offset(dx, -1, 1), ((Block)Blocks.WOOL.red()).defaultBlockState());
         }

         sign(l, t.offset(2, 0, 1), 0, "Золотой унитаз", "Его Величества", "Нажмите, чтобы", "смыть");
         Korol.state.toilet = new int[]{t.getX(), t.getY(), t.getZ()};
         KingWorld.statue(l, o.offset(19, 0, 5), Direction.SOUTH);

         for(int z = 12; z <= 16; z += 2) {
            set(l, o.offset(2, 0, z), (BlockState)Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
            set(l, o.offset(22, 0, z), (BlockState)Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
         }

         sign(l, o.offset(3, 0, 12), 4, "Скамейка", "ожидания приёма", "Ожидание:", "300 лет");
         sign(l, o.offset(21, 0, 14), 12, "Здесь Король", "однажды чихнул", "Мемориал", "");
         set(l, o.offset(21, 0, 15), Blocks.GLOWSTONE.defaultBlockState());
         sign(l, o.offset(6, 0, 16), 0, "Не кормить", "охрану", "Охрана кусается", "(по указу)");
         sign(l, o.offset(18, 0, 16), 0, "Король видит", "тебя", "(на самом деле", "нет, он спит)");

         for(int x : new int[]{2, 22}) {
            for(int z = 2; z <= 4; ++z) {
               set(l, o.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState());
               set(l, o.offset(x, 0, z), (z % 2 == 0 ? Blocks.POPPY : Blocks.DANDELION).defaultBlockState());
            }
         }

         float yaw = 0.0F;

         for(int dx : new int[]{-2, 2}) {
            StaffEntity g = staff(l, new Vec3((double)(c[0] + dx) + (double)0.5F, (double)c[1], (double)c[2] + (double)7.5F), 2, "§cКоролевская стража", false);
            g.setYRot(yaw);
            g.setYHeadRot(yaw);
            g.setYBodyRot(yaw);
         }

         for(int i = 0; i < 2; ++i) {
            staff(l, Vec3.atBottomCenterOf(o.offset(4 + i * 16, 0, 14)), 2, "§cПатруль", true);
         }

         for(int i = 0; i < 3; ++i) {
            staff(l, Vec3.atBottomCenterOf(o.offset(7 + i * 5, 0, 3 + i * 4)), 5, "§7Слуга", true);
         }

         Korol.state.plaza = new int[]{o.getX() + 1, o.getY(), o.getZ() + 1, o.getX() + 23, o.getZ() + 17};
         KingWorld.protect(o.offset(0, -1, 0), o.offset(24, 10, 18));
         Korol.state.save();
         Korol.LOG.info("[Король] площадь у замка {}", o.toShortString());
      }
   }

   public static void buildStreet(ServerLevel l) {
      int[] sq = Korol.state.square;
      if (sq != null && sq[1] != -999) {
         BlockPos o = new BlockPos(sq[0], sq[1], sq[2]);
         buildStable(l, o.offset(-15, 0, 2));
         buildBank(l, o.offset(35, 0, 2));
         buildCannon(l, o.offset(10, 0, 25));
         Korol.state.save();
      }
   }

   private static void buildStable(ServerLevel l, BlockPos o) {
      pad(l, o, 12, 12, Blocks.DIRT_PATH.defaultBlockState());

      for(int x = 0; x < 12; ++x) {
         for(int z = 0; z < 12; ++z) {
            boolean edge = x == 0 || x == 11 || z == 0 || z == 11;
            if (edge && (z != 11 || x < 5 || x > 6)) {
               set(l, o.offset(x, 0, z), Blocks.OAK_FENCE.defaultBlockState());
            }

            if (z <= 3 && x > 0 && x < 11) {
               set(l, o.offset(x, 3, z), Blocks.DARK_OAK_SLAB.defaultBlockState());
            }
         }
      }

      for(int x : new int[]{1, 10}) {
         for(int y = 1; y <= 2; ++y) {
            set(l, o.offset(x, y, 3), Blocks.OAK_FENCE.defaultBlockState());
         }
      }

      for(int x = 2; x <= 9; x += 3) {
         set(l, o.offset(x, 0, 1), Blocks.HAY_BLOCK.defaultBlockState());
      }

      set(l, o.offset(5, 0, 11), Blocks.OAK_FENCE_GATE.defaultBlockState());
      set(l, o.offset(6, 0, 11), Blocks.OAK_FENCE_GATE.defaultBlockState());
      sign(l, o.offset(4, 0, 12), 0, "КОНЮШНЯ", "Лошадей заменили", "рабами. Экономия!", "Забирайте даром");
      String[] names = new String[]{"Лошадь Короля (уволена)", "Пони Принцессы (продан)", "Конь Первого Министра (на пенсии)"};

      for(int i = 0; i < 3; ++i) {
         AbstractHorse h = (AbstractHorse)EntityTypes.HORSE.create(l, EntitySpawnReason.EVENT);
         h.snapTo((double)(o.getX() + 3 + i * 3), (double)o.getY(), (double)(o.getZ() + 6), RNG.nextFloat() * 360.0F, 0.0F);
         h.setTamed(true);
         h.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
         h.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.GOLDEN_HORSE_ARMOR));
         h.setCustomName(Component.literal("§6" + names[i]));
         h.setPersistenceRequired();
         l.addFreshEntity(h);
      }

      KingWorld.protect(o.offset(0, -1, 0), o.offset(11, 4, 3));
   }

   private static void buildBank(ServerLevel l, BlockPos o) {
      pad(l, o, 10, 10, Blocks.POLISHED_ANDESITE.defaultBlockState());

      for(int x = 0; x < 10; ++x) {
         for(int z = 0; z < 9; ++z) {
            for(int y = 0; y <= 4; ++y) {
               boolean wall = x == 0 || x == 9 || z == 0 || z == 8;
               if (y == 4) {
                  set(l, o.offset(x, y, z), Blocks.GOLD_BLOCK.defaultBlockState());
               } else if (wall) {
                  set(l, o.offset(x, y, z), (x + y) % 3 == 0 ? Blocks.QUARTZ_PILLAR.defaultBlockState() : Blocks.QUARTZ_BLOCK.defaultBlockState());
               }
            }
         }
      }

      for(int y = 0; y <= 2; ++y) {
         for(int x = 4; x <= 5; ++x) {
            set(l, o.offset(x, y, 8), Blocks.AIR.defaultBlockState());
         }
      }

      for(int x = 1; x <= 8; ++x) {
         set(l, o.offset(x, 0, 4), Blocks.BARREL.defaultBlockState());
      }

      set(l, o.offset(4, 0, 4), Blocks.SPRUCE_TRAPDOOR.defaultBlockState());
      set(l, o.offset(5, 0, 4), Blocks.SPRUCE_TRAPDOOR.defaultBlockState());
      set(l, o.offset(2, 1, 2), Blocks.GOLD_BLOCK.defaultBlockState());
      set(l, o.offset(7, 1, 2), Blocks.GOLD_BLOCK.defaultBlockState());
      set(l, o.offset(4, 3, 4), (BlockState)Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
      set(l, o.offset(3, 2, 9), (BlockState)Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.SOUTH));
      Sites.text(l, o.offset(3, 2, 9), "БАНК КОРОЛЯ", "Вклад «Надежда»", "Доходность:", "от 0% до 300%");
      set(l, o.offset(6, 2, 9), (BlockState)Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.SOUTH));
      Sites.text(l, o.offset(6, 2, 9), "Банк не лопался", "уже 5 минут!", "Рекорд!", "");
      KingWorld.npc(l, o.offset(4, 0, 2), 0.0F, "§6Банкир", "bank");
      KingWorld.protect(o.offset(0, -1, 0), o.offset(9, 5, 9));
   }

   private static void buildCannon(ServerLevel l, BlockPos o) {
      pad(l, o, 9, 9, Blocks.SMOOTH_STONE.defaultBlockState());

      for(int x = 2; x <= 6; ++x) {
         set(l, o.offset(x, 0, 3), Blocks.DARK_OAK_PLANKS.defaultBlockState());
      }

      set(l, o.offset(2, 0, 2), Blocks.DARK_OAK_LOG.defaultBlockState());
      set(l, o.offset(6, 0, 2), Blocks.DARK_OAK_LOG.defaultBlockState());

      for(int i = 0; i < 4; ++i) {
         set(l, o.offset(4, 1 + i, 3 - i / 2), Blocks.COAL_BLOCK.defaultBlockState());
      }

      set(l, o.offset(4, 5, 1), Blocks.IRON_BARS.defaultBlockState());
      BlockPos plate = o.offset(4, 0, 6);
      set(l, plate.below(), Blocks.GOLD_BLOCK.defaultBlockState());
      set(l, plate, Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE.defaultBlockState());
      sign(l, o.offset(2, 0, 7), 0, "КОРОЛЕВСКАЯ", "ПУШКА", "Встаньте на", "золотую плиту");
      sign(l, o.offset(6, 0, 7), 0, "Полёт —", "бесплатно", "Приземление —", "за ваш счёт");
      Korol.state.cannon = new int[]{plate.getX(), plate.getY(), plate.getZ()};
      KingWorld.protect(o.offset(0, -1, 0), o.offset(8, 6, 8));
   }

   public static boolean onUseEntity(ServerPlayer p, Entity e) {
      if (e instanceof StaffEntity s) {
         if (e.entityTags().contains("korol_talk")) {
            String[] lines = s.role() == 5 ? SERVANT_LINES : GUARD_LINES;
            String var7 = s.role() == 5 ? "§7Слуга: §f" : "§cСтражник: §f";
            Msg.bar(p, var7 + lines[RNG.nextInt(lines.length)]);
            return true;
         }
      }

      if (e instanceof Villager v) {
         if (v.entityTags().contains("korol_bank")) {
            ItemStack held = p.getMainHandItem();
            if (held.isEmpty()) {
               Msg.bar(p, "§6Банкир: §fВклад «Надежда»: дайте мне что-нибудь — через минуту верну больше. Или нет");
               return true;
            }

            ItemStack dep = held.copy();
            p.getInventory().setItem(p.getInventory().getSelectedSlot(), ItemStack.EMPTY);
            int var10001 = dep.getCount();
            Msg.bar(p, "§6Банкир: §fВклад принят: " + var10001 + " × " + dep.getHoverName().getString() + ". Ждите минуту. Не волнуйтесь. Волнуйтесь");
            p.level().playSound((Entity)null, v.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 1.0F, 0.8F);
            Korol.later(1200, () -> {
               if (!p.isRemoved()) {
                  int r = RNG.nextInt(100);
                  int mult = r < 40 ? 0 : (r < 85 ? 2 : 3);
                  if (mult == 0) {
                     Msg.title(p, "§cБАНК ЛОПНУЛ", "§fВаш вклад ушёл на новую корону", 60);
                     Msg.sound(p, KSounds.SAD, 1.0F, 1.0F);
                  } else {
                     int k;
                     for(int n = dep.getCount() * mult; n > 0; n -= k) {
                        k = Math.min(n, dep.getMaxStackSize());
                        ItemStack out = dep.copyWithCount(k);
                        if (!p.getInventory().add(out)) {
                           p.drop(out, false, Prediction.SERVER_ONLY);
                        }
                     }

                     Msg.title(p, "§aПроценты!", "§fБанк вернул вклад ×" + mult, 60);
                     Msg.sound(p, SoundEvents.PLAYER_LEVELUP, 1.0F, 1.2F);
                  }

               }
            });
            return true;
         }
      }

      return false;
   }

   public static void onUseBlock(ServerPlayer p, BlockPos pos) {
      int[] t = Korol.state.toilet;
      if (t != null && Math.abs(pos.getX() - t[0]) <= 1 && Math.abs(pos.getY() - t[1]) <= 2 && Math.abs(pos.getZ() - t[2]) <= 1) {
         ServerLevel l = p.level();
         l.playSound((Entity)null, pos, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.BLOCKS, 1.5F, 0.7F);
         l.sendParticles(ParticleTypes.SPLASH, (double)t[0] + (double)0.5F, (double)t[1] + 1.2, (double)t[2] + (double)0.5F, 40, 0.3, 0.3, 0.3, 0.2);
         int r = RNG.nextInt(100);
         if (r < 30) {
            Msg.title(p, "§bВАС СМЫЛО", "§fЗолотой унитаз мощный", 40);
            p.setDeltaMovement(RNG.nextDouble() - (double)0.5F, 1.3, RNG.nextDouble() - (double)0.5F);
            p.connection.send(new ClientboundSetEntityMotionPacket(p));
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, false, false));
         } else if (r < 40) {
            ItemStack d = KingWorld.named(Items.DIAMOND, 1, "§bАлмаз из унитаза (не спрашивайте)");
            if (!p.getInventory().add(d)) {
               p.drop(d, false, Prediction.SERVER_ONLY);
            }

            Msg.title(p, "§bНаходка!", "§fВ унитазе Короля был алмаз", 40);
         } else {
            String[] lines = new String[]{"Смыто. Король доволен", "Королевский смыв. Звучит дорого", "Вы смыли чьи-то налоги", "Унитаз сказал «спасибо». Наверное"};
            Msg.bar(p, "§b" + lines[RNG.nextInt(lines.length)]);
         }

      }
   }

   public static void tick(MinecraftServer s) {
      ServerLevel l = s.overworld();
      long now = (long)s.getTickCount();
      int[] cn = Korol.state.cannon;
      if (cn != null) {
         for(ServerPlayer p : l.players()) {
            if (!Arrest.busy(p)) {
               BlockPos b = p.blockPosition();
               if (b.getX() == cn[0] && b.getZ() == cn[2] && Math.abs(b.getY() - cn[1]) <= 0) {
                  Long cd = (Long)cannonCd.get(p.getUUID());
                  if (cd == null || now - cd >= 60L) {
                     cannonCd.put(p.getUUID(), now);
                     l.sendParticles(ParticleTypes.EXPLOSION_EMITTER, p.getX(), p.getY(), p.getZ(), 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
                     l.playSound((Entity)null, p.blockPosition(), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 2.0F, 1.0F);
                     p.setDeltaMovement((RNG.nextDouble() - (double)0.5F) * 0.6, 1.7, -0.9);
                     p.connection.send(new ClientboundSetEntityMotionPacket(p));
                     Msg.title(p, "§c§lБА-БАХ!", "§fКоролевская пушка выстрелила", 40);
                     boolean mercy = RNG.nextBoolean();
                     Korol.later(22, () -> {
                        if (mercy) {
                           p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, false, false));
                           Msg.bar(p, "§aКороль сжалился: мягкая посадка");
                        } else {
                           Msg.bar(p, "§cКороль не сжалился. Приятного приземления");
                        }

                     });
                  }
               }
            }
         }
      }

      int[] pz = Korol.state.plaza;
      if (pz != null && now % 40L == 0L) {
         AABB box = new AABB((double)(pz[0] - 4), (double)(pz[1] - 3), (double)(pz[2] - 4), (double)(pz[3] + 4), (double)(pz[1] + 6), (double)(pz[4] + 4));

         for(StaffEntity e : l.getEntitiesOfClass(StaffEntity.class, box, (ex) -> ex.entityTags().contains("korol_patrol"))) {
            if (e.isNoAi()) {
               e.setNoAi(false);
            }

            if (e.getNavigation().isDone() && RNG.nextInt(3) == 0) {
               double x = (double)pz[0] + RNG.nextDouble() * (double)(pz[3] - pz[0]);
               double z = (double)pz[2] + RNG.nextDouble() * (double)(pz[4] - pz[2]);
               e.getNavigation().moveTo(x, (double)pz[1], z, 0.6);
            }
         }
      }

   }
}
