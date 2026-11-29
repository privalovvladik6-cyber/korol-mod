package ru.korol;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class Throne {
   private static final RandomSource RNG = RandomSource.create();
   private static int stage;
   private static int t;
   private static int good;
   private static BlockPos hall;
   private static UUID king;
   private static final Map<UUID, GameType> modes = new HashMap();
   private static ServerPlayer winner;
   private static final String[] SPEECH = new String[]{"О! Гости! Я вас не звал, но заходите", "Я — Король Рахит Третий. Первый и Второй тоже были я. Просто подстриженный", "Мне доложили, что вы много сидели. Я тоже много сижу. На троне", "Вы, наверное, думали, что я живу на горе. Я и живу на горе. Это гора", "Я устал править. Указы, указы... Даже чихнуть некогда. АПЧХИ!", "Простите. Это был королевский чих. Его надо записать в историю", "Короче. Мне нужен новый король. Я лично ухожу на пенсию. Пенсию я себе отменил", "Видите пол? Сейчас в нём будут две ямы. Ямы копал раб. Раб старался", "В одной яме — смерть. В другой — тоже смерть, но моя", "Кто прыгнет в правильную — тот король. Прыгайте! Я отвернусь"};

   public static boolean active() {
      return stage > 0 && stage < 4;
   }

   public static void invite(MinecraftServer s) {
      KState st = Korol.state;
      if (!st.throneInvited && !st.finaleDone) {
         ServerLevel l = s.overworld();
         if (st.castle == null) {
            List<ServerPlayer> ps = s.getPlayerList().getPlayers();
            if (ps.isEmpty()) {
               return;
            }

            KingWorld.buildCastle(l, (ServerPlayer)ps.get(0));
            if (st.castle == null) {
               return;
            }
         }

         int[] c = st.castle;
         int bx = c[0];
         int bz = c[2] + 9;
         int by = l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
         BlockPos bell = new BlockPos(bx, by, bz);
         l.setBlock(bell.below(), Blocks.GOLD_BLOCK.defaultBlockState(), 3);
         l.setBlock(bell, Blocks.BELL.defaultBlockState(), 3);
         BlockPos sign = bell.east();
         l.setBlock(sign, (BlockState)Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, 8), 3);
         Sites.text(l, sign, "Позвоните,", "Король", "примет вас", "(наверное)");
         KingWorld.protect(bell.offset(-1, -1, -1), bell.offset(1, 1, 1));
         st.bell = new int[]{bell.getX(), bell.getY(), bell.getZ()};
         st.throneInvited = true;
         st.save();

         for(ServerPlayer p : s.getPlayerList().getPlayers()) {
            KNet.announce(p, "Указ Его Величества Короля Рахита Третьего!", "Король готов принять вас лично! Идите к замку на самой высокой горе и позвоните в колокол у ворот", 300, false);
            Msg.sound(p, KSounds.FANFARE, 1.0F, 0.9F);
            Korol.later(320, () -> Msg.bar(p, "§6Замок Короля: §f" + c[0] + " " + c[1] + " " + c[2] + " §7(колокол у южных ворот)"));
         }

         Korol.LOG.info("[Король] приглашение в замок, колокол у {}", bell.toShortString());
      }
   }

   public static boolean onUseBlock(ServerPlayer p, BlockPos pos) {
      int[] b = Korol.state.bell;
      if (b != null && !active() && !Korol.state.finaleDone) {
         if (Math.abs(pos.getX() - b[0]) <= 1 && Math.abs(pos.getY() - b[1]) <= 1 && Math.abs(pos.getZ() - b[2]) <= 1) {
            if (Arrest.busy(p)) {
               return false;
            } else {
               Msg.bar(p, "§6Дзынь! §7Кто-то идёт открывать...");
               Korol.later(50, () -> start(p.level().getServer()));
               stage = 1;
               t = -50;
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static void set(ServerLevel l, int x, int y, int z, BlockState s) {
      l.setBlock(hall.offset(x, y, z), s, 2);
   }

   private static void build(ServerLevel l) {
      int[] c = Korol.state.castle;
      hall = new BlockPos(c[0] - 8, Math.min(l.getMaxY() - 20, c[1] + 45), c[2] - 10);
      BlockState air = Blocks.AIR.defaultBlockState();

      for(int x = -1; x <= 17; ++x) {
         for(int z = -1; z <= 21; ++z) {
            for(int y = -1; y <= 9; ++y) {
               boolean wall = x == -1 || x == 17 || z == -1 || z == 21;
               BlockState s;
               if (y == -1) {
                  s = (x + z) % 2 == 0 ? Blocks.GOLD_BLOCK.defaultBlockState() : ((Block)Blocks.WOOL.purple()).defaultBlockState();
               } else if (y == 9) {
                  s = Blocks.GLOWSTONE.defaultBlockState();
               } else if (wall) {
                  s = y % 3 == 0 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.QUARTZ_BRICKS.defaultBlockState();
               } else {
                  s = air;
               }

               set(l, x, y, z, s);
            }
         }
      }

      for(int z = 4; z <= 20; ++z) {
         set(l, 8, -1, z, ((Block)Blocks.WOOL.red()).defaultBlockState());
      }

      for(int x = 7; x <= 9; ++x) {
         for(int z = 1; z <= 3; ++z) {
            set(l, x, 0, z, Blocks.GOLD_BLOCK.defaultBlockState());
         }
      }

      set(l, 8, 1, 1, Blocks.GOLD_BLOCK.defaultBlockState());
      set(l, 8, 2, 1, Blocks.GOLD_BLOCK.defaultBlockState());
      set(l, 8, 3, 1, Blocks.DIAMOND_BLOCK.defaultBlockState());
      set(l, 8, 0, 4, (BlockState)Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));

      for(int z = 6; z <= 18; z += 6) {
         for(int x : new int[]{1, 15}) {
            for(int y = 0; y <= 8; ++y) {
               set(l, x, y, z, Blocks.QUARTZ_PILLAR.defaultBlockState());
            }
         }
      }

      for(int side = 0; side < 2; ++side) {
         int px = side == 0 ? 3 : 12;
         BlockPos sp = hall.offset(px + (side == 0 ? -1 : 2), 0, 9);
         l.setBlock(sp, (BlockState)Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, 8), 2);
         Sites.text(l, sp, "Яма №" + (side + 1), "Смерть?", "Или нет?", "");
      }

   }

   private static void pits(ServerLevel l, boolean open) {
      for(int side = 0; side < 2; ++side) {
         int px = side == 0 ? 3 : 12;

         for(int x = px; x <= px + 1; ++x) {
            for(int z = 9; z <= 10; ++z) {
               set(l, x, -1, z, open ? Blocks.AIR.defaultBlockState() : ((Block)Blocks.WOOL.black()).defaultBlockState());
            }
         }
      }

   }

   public static void start(MinecraftServer s) {
      if (stage <= 1 && !Korol.state.finaleDone) {
         ServerLevel l = s.overworld();
         if (Korol.state.castle != null) {
            Korol.state.paused = true;

            for(KState.Active a : new ArrayList(Korol.state.active)) {
               Decrees.stop(s, a.id, false);
            }

            Arrest.releaseAll(s);
            build(l);
            pits(l, false);
            good = RNG.nextInt(2);
            StaffEntity k = ((StaffEntity)Korol.STAFF.create(l, EntitySpawnReason.EVENT)).role(4);
            k.snapTo((double)hall.getX() + (double)8.5F, (double)(hall.getY() + 1), (double)hall.getZ() + (double)2.5F, 0.0F, 0.0F);
            k.setYHeadRot(0.0F);
            k.setYBodyRot(0.0F);
            k.setCustomNameVisible(true);
            k.setCustomName(Component.literal("§6Король Рахит III"));
            l.addFreshEntity(k);
            king = k.getUUID();
            modes.clear();
            int i = 0;

            for(ServerPlayer p : s.getPlayerList().getPlayers()) {
               if (!p.isSpectator()) {
                  modes.put(p.getUUID(), p.gameMode.getGameModeForPlayer());
                  p.setGameMode(GameType.ADVENTURE);
                  p.teleportTo(l, (double)hall.getX() + (double)6.5F + (double)(i * 4), (double)hall.getY(), (double)hall.getZ() + (double)17.5F, Set.of(), 180.0F, 0.0F, true);
                  Msg.title(p, "§6§lТРОННЫЙ ЗАЛ", "§fЕго Величество примет вас", 60);
                  ++i;
               }
            }

            Msg.chatAll(s, "§6Король Рахит Третий принимает гостей.");
            stage = 2;
            t = 0;
            winner = null;
            Korol.state.save();
            Korol.LOG.info("[Король] тронный зал у {}, правильная яма {}", hall.toShortString(), good + 1);
         }
      }
   }

   private static StaffEntity king(ServerLevel l) {
      Entity e = king == null ? null : l.getEntity(king);
      StaffEntity var10000;
      if (e instanceof StaffEntity s) {
         var10000 = s;
      } else {
         var10000 = null;
      }

      return var10000;
   }

   public static void tick(MinecraftServer s) {
      KState st = Korol.state;
      if (!st.throneInvited && !st.finaleDone && s.getTickCount() % 100 == 0) {
         List<ServerPlayer> ps = s.getPlayerList().getPlayers();
         boolean all = !ps.isEmpty();

         for(ServerPlayer p : ps) {
            if (st.rec(p.getUUID().toString()).arrests < Korol.config.finaleArrests) {
               all = false;
            }
         }

         if (all) {
            invite(s);
         }
      }

      if (stage >= 2) {
         ServerLevel l = s.overworld();
         ++t;
         StaffEntity k = king(l);
         if (stage == 2) {
            int line = t / 90;
            if (t % 90 == 1 && line < SPEECH.length) {
               if (k != null) {
                  String var10001 = SPEECH[line];
                  k.setCustomName(Component.literal("§f«" + var10001 + "»"));
                  k.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
               }

               for(ServerPlayer p : l.players()) {
                  if (inHall(p)) {
                     String var19 = SPEECH[line];
                     Msg.bar(p, "§6Король: §f" + var19);
                  }
               }

               if (SPEECH[line].contains("АПЧХИ")) {
                  l.playSound((Entity)null, hall.offset(8, 1, 2), KSounds.SNEEZE, SoundSource.MASTER, 2.0F, 1.0F);
               } else {
                  l.playSound((Entity)null, hall.offset(8, 1, 2), KSounds.LAUGH, SoundSource.MASTER, 0.8F, 0.9F + RNG.nextFloat() * 0.3F);
               }
            }

            if (t == 90 * SPEECH.length) {
               pits(l, true);
               l.playSound((Entity)null, hall.offset(8, 0, 10), SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 2.0F, 0.6F);

               for(int side = 0; side < 2; ++side) {
                  l.sendParticles(ParticleTypes.LARGE_SMOKE, (double)(hall.getX() + (side == 0 ? 4 : 13)), (double)hall.getY(), (double)(hall.getZ() + 10), 30, 0.6, 0.3, 0.6, 0.02);
               }

               for(ServerPlayer p : l.players()) {
                  if (inHall(p)) {
                     Msg.title(p, "§c§lВЫБИРАЙТЕ ЯМУ", "§fЯма №1 или Яма №2?", 80);
                  }
               }

               if (k != null) {
                  k.setYRot(180.0F);
                  k.setYBodyRot(180.0F);
                  k.setYHeadRot(180.0F);
                  k.setCustomName(Component.literal("§f«Я отвернулся. Прыгайте!»"));
               }

               stage = 3;
               t = 0;
            }
         }

         if (stage == 3) {
            boolean anyone = false;

            for(ServerPlayer p : new ArrayList(l.players())) {
               if (modes.containsKey(p.getUUID()) && !p.isDeadOrDying()) {
                  if (p.getY() > (double)(hall.getY() - 2) && inHall(p)) {
                     anyone = true;
                  } else if (!(p.getY() > (double)(hall.getY() - 2))) {
                     int side = p.getX() < (double)(hall.getX() + 8) ? 0 : 1;
                     if (side == good) {
                        crown(s, l, p);
                     } else {
                        wrong(p);
                     }

                     if (winner != null) {
                        break;
                     }
                  }
               }
            }

            if (winner == null && !anyone && t > 40) {
               cleanup(s, false);
               stage = 0;
            }

            if (t % 200 == 100 && winner == null && k != null) {
               k.setCustomName(Component.literal("§f«" + (RNG.nextBoolean() ? "Ну? Я жду. У меня пенсия стынет" : "Можно побыстрее? Мне ещё чихать") + "»"));
            }
         }

         if (stage == 4) {
            if (k != null && t < 60) {
               k.setPos(k.getX(), k.getY() - 0.4, k.getZ());
               if (t % 10 == 0) {
                  l.sendParticles(ParticleTypes.CLOUD, k.getX(), k.getY() + (double)1.0F, k.getZ(), 5, 0.3, 0.3, 0.3, 0.01);
               }
            }

            if (t == 60 && k != null) {
               k.discard();
               king = null;
            }

            if (t % 15 == 0 && t < 200) {
               for(int i = 0; i < 4; ++i) {
                  l.sendParticles(ParticleTypes.FIREWORK, (double)(hall.getX() + 2 + RNG.nextInt(13)), (double)(hall.getY() + 4 + RNG.nextInt(4)), (double)(hall.getZ() + 3 + RNG.nextInt(15)), 25, 0.3, 0.3, 0.3, 0.15);
               }

               l.playSound((Entity)null, hall.offset(8, 4, 10), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.MASTER, 2.0F, 1.0F);
            }

            if (t == 500) {
               cleanup(s, true);
               stage = 5;
            }
         }

      }
   }

   private static boolean inHall(ServerPlayer p) {
      return hall != null && p.getX() >= (double)(hall.getX() - 1) && p.getX() <= (double)(hall.getX() + 18) && p.getZ() >= (double)(hall.getZ() - 1) && p.getZ() <= (double)(hall.getZ() + 22) && p.getY() >= (double)(hall.getY() - 2) && p.getY() <= (double)(hall.getY() + 10);
   }

   private static void wrong(ServerPlayer p) {
      Msg.title(p, "§c§lНЕ ТА ЯМА", "§fКороль даже не обернулся", 60);
      Msg.sound(p, KSounds.SAD, 1.0F, 1.0F);
      modes.remove(p.getUUID());
      p.setGameMode(GameType.SURVIVAL);
      p.hurtServer(p.level(), p.level().damageSources().fellOutOfWorld(), 1000.0F);

      for(ServerPlayer o : p.level().players()) {
         if (o != p && inHall(o)) {
            Msg.bar(o, "§c" + p.getGameProfile().name() + " выбрал не ту яму. Значит, правильная — другая...");
         }
      }

   }

   private static void crown(MinecraftServer s, ServerLevel l, ServerPlayer p) {
      winner = p;
      stage = 4;
      t = 0;
      set(l, 8, 0, 2, Blocks.AIR.defaultBlockState());
      set(l, 8, -1, 2, Blocks.AIR.defaultBlockState());
      l.playSound((Entity)null, hall.offset(8, 1, 2), KSounds.SAD, SoundSource.MASTER, 2.0F, 0.9F);
      StaffEntity k = king(l);
      if (k != null) {
         k.setCustomName(Component.literal("§f«Ой. Это была моя яма»"));
      }

      p.teleportTo(l, (double)hall.getX() + (double)8.5F, (double)(hall.getY() + 1), (double)hall.getZ() + (double)3.5F, Set.of(), 180.0F, 0.0F, true);
      ItemStack crown = new ItemStack(Items.GOLDEN_HELMET);
      crown.set(DataComponents.CUSTOM_NAME, Component.literal("§6§lКорона Королевства"));
      crown.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
      crown.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
      ItemStack old = p.getItemBySlot(EquipmentSlot.HEAD);
      if (!old.isEmpty() && !p.getInventory().add(old.copy())) {
         p.drop(old.copy(), false, Prediction.SERVER_ONLY);
      }

      p.setItemSlot(EquipmentSlot.HEAD, crown);
      Korol.state.finaleDone = true;
      Korol.state.save();
      String name = p.getGameProfile().name();

      for(ServerPlayer o : s.getPlayerList().getPlayers()) {
         if (o == p) {
            KNet.announce(o, "Ты выбрал правильную яму!", "Теперь король — ТЫ!", 260, true);
         } else {
            KNet.announce(o, "Король Рахит Третий провалился. Буквально", "Новый король — " + name + "!", 260, true);
         }

         Msg.sound(o, KSounds.FANFARE, 1.0F, 1.0F);
      }

      Msg.chatAll(s, "§6§lДа здравствует Король " + name + " Первый!");
      KNet.syncHud(s);
   }

   private static void cleanup(MinecraftServer s, boolean done) {
      ServerLevel l = s.overworld();
      StaffEntity k = king(l);
      if (k != null && !done) {
         k.discard();
      }

      int[] c = Korol.state.castle;

      for(ServerPlayer p : s.getPlayerList().getPlayers()) {
         GameType m = (GameType)modes.remove(p.getUUID());
         if (m != null) {
            p.setGameMode(m);
         }

         if (inHall(p) && c != null) {
            int y = l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, c[0], c[2] + 11);
            p.teleportTo(l, (double)c[0] + (double)0.5F, (double)y, (double)c[2] + (double)11.5F, Set.of(), 0.0F, 0.0F, true);
         }
      }

      if (!done) {
         Korol.state.paused = false;
         Korol.state.save();

         for(ServerPlayer p : s.getPlayerList().getPlayers()) {
            Msg.bar(p, "§7Король ждёт снова. Позвоните в колокол ещё раз");
         }
      }

   }
}
