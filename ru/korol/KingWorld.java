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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class KingWorld {
   private static final RandomSource RNG = RandomSource.create();
   public static final int TAX_ITEMS = 10;
   public static final int TAX_PERIOD = 12000;
   public static int queueTicks = 6000;
   private static final Map<UUID, Integer> queue = new HashMap();
   private static long joinedAt = -1L;
   private static final String[] QUEUE_NAMES = new String[]{"Мне только спросить", "Стою с прошлого года", "Занимал за вами", "Бабушка с пакетами", "Я по записи", "Тут вообще очередь?"};
   private static final String[] TAX_LINES = new String[]{"Спасибо. Это пойдёт на новую корону", "Мало, но Король не гордый", "Принято. Квитанции не будет", "О, а это что у вас? Тоже налог", "Король благодарит. Мысленно", "Следующий!"};
   private static final String[] QUEUE_TALK = new String[]{"«Мне только спросить»", "«Я тут с прошлого года»", "«Окно скоро закроется на обед»", "«А вы за кем?»", "«Говорят, сегодня дают алмазы»", "«Не толкайтесь, гражданин»"};

   public static void reset() {
      queue.clear();
      joinedAt = -1L;
   }

   static void protect(BlockPos a, BlockPos b) {
      Korol.state.protectedBoxes.add(new int[]{Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()), Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ())});
      Korol.state.save();
   }

   public static boolean isProtected(BlockPos p) {
      for(int[] b : Korol.state.protectedBoxes) {
         if (p.getX() >= b[0] && p.getX() <= b[3] && p.getY() >= b[1] && p.getY() <= b[4] && p.getZ() >= b[2] && p.getZ() <= b[5]) {
            return true;
         }
      }

      return false;
   }

   public static boolean onBreak(ServerPlayer p, BlockPos pos, BlockState st) {
      if (isProtected(pos) && !p.isCreative()) {
         p.level().setBlock(pos, st, 3);
         Law.violate(p, "Порча королевского имущества");
         return true;
      } else {
         return false;
      }
   }

   public static void tick(MinecraftServer s) {
      List<ServerPlayer> players = s.getPlayerList().getPlayers();
      if (!players.isEmpty()) {
         long now = (long)s.getTickCount();
         if (joinedAt < 0L) {
            joinedAt = now;
         }

         ServerLevel ow = s.overworld();
         if (Korol.state.square == null && now - joinedAt > 240L) {
            ServerPlayer p = (ServerPlayer)players.get(0);
            if (p.level() == ow && !Arrest.busy(p)) {
               try {
                  buildSquare(ow, p);
               } catch (Exception e) {
                  Korol.LOG.error("[Король] площадь не построилась", e);
                  Korol.state.square = new int[]{0, -999, 0};
               }

               try {
                  buildCastle(ow, p);
               } catch (Exception e) {
                  Korol.LOG.error("[Король] замок не построился", e);
               }

               Korol.state.save();
            }
         }

         if (Korol.state.square != null && now % 40L == 0L) {
            if (Korol.state.castle != null && Korol.state.plaza == null) {
               Korol.state.plaza = new int[]{0, -999, 0, 0, 0};

               try {
                  KingWorld2.buildPlaza(ow);
               } catch (Exception e) {
                  Korol.LOG.error("[Король] площадь у замка не построилась", e);
               }
            }

            if (!Korol.state.streetBuilt) {
               Korol.state.streetBuilt = true;

               try {
                  KingWorld2.buildStreet(ow);
               } catch (Exception e) {
                  Korol.LOG.error("[Король] улица не построилась", e);
               }
            }
         }

         if (Korol.state.square != null && Korol.state.square[1] != -999 && !Korol.state.travelConverted && now % 40L == 20L) {
            Korol.state.travelConverted = true;
            int[] sq = Korol.state.square;
            BlockPos o = new BlockPos(sq[0], sq[1], sq[2]);

            for(Villager v : ow.getEntitiesOfClass(Villager.class, new AABB(Vec3.atCenterOf(o), Vec3.atCenterOf(o.offset(10, 4, 10))), (x) -> x.entityTags().contains("korol_tax"))) {
               v.setCustomName(Component.literal("§bТурагент"));
               v.setCustomNameVisible(true);
            }

            if (ow.getBlockEntity(o.offset(5, 3, 9)) != null) {
               Sites.text(ow, o.offset(5, 3, 9), "ТУРАГЕНТСТВО", "«Королевский", "отдых»", "");
               Sites.text(ow, o.offset(3, 2, 9), "Путёвка", "за границу:", "3 алмаза", "(или 5 изумрудов)");
               Sites.text(ow, o.offset(7, 2, 9), "Возврат денег", "не предусмотрен", "Возврат туриста", "предусмотрен");
            }

            Korol.state.save();
         }

         long tt = Korol.state.totalTicks;
         if (!Korol.state.paused && !Korol.state.finaleDone) {
            if (Korol.state.castle != null && tt >= Korol.state.nextVoiceAt) {
               Korol.state.nextVoiceAt = tt + 20L * (long)(240 + RNG.nextInt(180));
               kingVoice(s);
            }

            if (tt >= Korol.state.nextStatueAt && Korol.state.statues < 6) {
               Korol.state.nextStatueAt = tt + 1200L * (long)(10 + RNG.nextInt(5));
               ServerPlayer p = (ServerPlayer)players.get(RNG.nextInt(players.size()));
               if (p.level() == ow && !Arrest.busy(p)) {
                  giftStatue(ow, p);
               }
            }
         }

         for(ServerPlayer p : players) {
            tickQueue(p);
         }

      }
   }

   static void kingVoice(MinecraftServer s) {
      int[] c = Korol.state.castle;
      int k = RNG.nextInt(3);
      SoundEvent ev = k == 0 ? KSounds.SNEEZE : (k == 1 ? KSounds.LAUGH : KSounds.SNORE);
      String msg = k == 0 ? "§7С горы донеслось: §f«АПЧХИ!» §7Король чихнул. Будьте здоровы, Ваше Величество!" : (k == 1 ? "§7С горы донеслось: §f«Хо-хо-хо!» §7Король над чем-то смеётся. Наверное, над вами" : "§7С горы донёсся храп. §fКороль спит. §7Ходите тише");
      ServerLevel ow = s.overworld();
      ow.playSound((Entity)null, (double)c[0] + (double)0.5F, (double)(c[1] + 12), (double)c[2] + (double)0.5F, ev, SoundSource.MASTER, 24.0F, 1.0F);

      for(ServerPlayer p : s.getPlayerList().getPlayers()) {
         if (p.distanceToSqr((double)c[0], (double)c[1], (double)c[2]) > (double)144400.0F) {
            p.playSound(ev, 0.35F, 1.0F);
         }

         Msg.bar(p, msg);
      }

   }

   private static void set(ServerLevel l, BlockPos p, BlockState s) {
      l.setBlock(p, s, 2);
   }

   private static void box(ServerLevel l, BlockPos o, int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
      for(int x = x0; x <= x1; ++x) {
         for(int y = y0; y <= y1; ++y) {
            for(int z = z0; z <= z1; ++z) {
               set(l, o.offset(x, y, z), s);
            }
         }
      }

   }

   private static void wallSign(ServerLevel l, BlockPos p, Direction facing, String... lines) {
      set(l, p, (BlockState)Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, facing));
      Sites.text(l, p, lines);
   }

   private static void standSign(ServerLevel l, BlockPos p, int rot, String... lines) {
      set(l, p, (BlockState)Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, rot));
      Sites.text(l, p, lines);
   }

   private static BlockPos findSquareSpot(ServerLevel l, ServerPlayer p) {
      BlockPos best = null;
      int bestScore = Integer.MAX_VALUE;

      for(int i = 0; i < 12; ++i) {
         double a = (double)i * Math.PI / (double)6.0F;
         int d = 22 + i % 3 * 8;
         int cx = Mth.floor(p.getX() + Math.cos(a) * (double)d);
         int cz = Mth.floor(p.getZ() + Math.sin(a) * (double)d);
         int min = Integer.MAX_VALUE;
         int max = Integer.MIN_VALUE;
         int sum = 0;
         int n = 0;
         boolean water = false;

         for(int dx = -16; dx <= 16; dx += 8) {
            for(int dz = -11; dz <= 11; dz += 5) {
               int x = cx + dx;
               int z = cz + dz;
               if (!l.getChunkSource().hasChunk(x >> 4, z >> 4)) {
                  min = -9999;
                  break;
               }

               int y = l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
               if (!l.getFluidState(new BlockPos(x, y - 1, z)).isEmpty()) {
                  water = true;
               }

               min = Math.min(min, y);
               max = Math.max(max, y);
               sum += y;
               ++n;
            }
         }

         if (min != -9999 && n != 0) {
            int score = (max - min) * 10 + (water ? 200 : 0);
            if (score < bestScore) {
               bestScore = score;
               best = new BlockPos(cx - 16, sum / n, cz - 11);
            }
         }
      }

      return best;
   }

   static void buildSquare(ServerLevel l, ServerPlayer p) {
      BlockPos o = findSquareSpot(l, p);
      if (o != null) {
         BlockState air = Blocks.AIR.defaultBlockState();

         for(int x = -1; x <= 32; ++x) {
            for(int z = -1; z <= 22; ++z) {
               for(int y = 0; y <= 14; ++y) {
                  set(l, o.offset(x, y, z), air);
               }

               boolean edge = x == -1 || x == 32 || z == -1 || z == 22;
               BlockState floor = edge ? Blocks.STONE_BRICKS.defaultBlockState() : ((x + z) % 2 == 0 ? Blocks.POLISHED_ANDESITE.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState());
               set(l, o.offset(x, -1, z), floor);

               for(int y = -4; y <= -2; ++y) {
                  BlockPos q = o.offset(x, y, z);
                  if (l.getBlockState(q).isAir() || !l.getFluidState(q).isEmpty() || l.getBlockState(q).is(BlockTags.LEAVES)) {
                     set(l, q, Blocks.DIRT.defaultBlockState());
                  }
               }
            }
         }

         for(int[] c : new int[][]{{-1, -1}, {32, -1}, {-1, 22}, {32, 22}, {15, 22}, {16, 22}}) {
            set(l, o.offset(c[0], 0, c[1]), Blocks.STONE_BRICK_WALL.defaultBlockState());
            set(l, o.offset(c[0], 1, c[1]), Blocks.LANTERN.defaultBlockState());
         }

         BlockState wall = Blocks.BRICKS.defaultBlockState();
         box(l, o, 1, 0, 1, 9, 4, 8, wall);
         box(l, o, 2, 0, 2, 8, 3, 7, air);
         box(l, o, 1, 5, 1, 9, 5, 8, Blocks.DARK_OAK_SLAB.defaultBlockState());
         box(l, o, 2, 0, 4, 8, 0, 4, Blocks.BARREL.defaultBlockState());
         set(l, o.offset(5, 0, 4), Blocks.SPRUCE_TRAPDOOR.defaultBlockState());
         box(l, o, 4, 0, 8, 6, 2, 8, air);
         box(l, o, 3, 2, 1, 7, 2, 1, Blocks.GLASS_PANE.defaultBlockState());
         set(l, o.offset(5, 3, 3), (BlockState)Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
         wallSign(l, o.offset(5, 3, 9), Direction.SOUTH, "ТУРАГЕНТСТВО", "«Королевский", "отдых»", "");
         wallSign(l, o.offset(3, 2, 9), Direction.SOUTH, "Путёвка", "за границу:", "3 алмаза", "(или 5 изумрудов)");
         wallSign(l, o.offset(7, 2, 9), Direction.SOUTH, "Возврат денег", "не предусмотрен", "Возврат туриста", "предусмотрен");
         npc(l, o.offset(5, 0, 2), 0.0F, "§bТурагент", "travel");
         box(l, o, 12, 0, 1, 30, 4, 8, Blocks.TERRACOTTA.defaultBlockState());
         box(l, o, 13, 0, 2, 29, 3, 7, air);
         box(l, o, 12, 5, 1, 30, 5, 8, Blocks.STONE_BRICK_SLAB.defaultBlockState());
         box(l, o, 15, 0, 3, 28, 0, 3, Blocks.OAK_FENCE.defaultBlockState());
         box(l, o, 15, 0, 5, 28, 0, 5, Blocks.OAK_FENCE.defaultBlockState());
         box(l, o, 30, 0, 4, 30, 1, 4, air);
         box(l, o, 14, 0, 3, 14, 0, 5, Blocks.BARREL.defaultBlockState());
         set(l, o.offset(14, 0, 4), Blocks.SPRUCE_TRAPDOOR.defaultBlockState());

         for(int x = 16; x <= 28; x += 4) {
            set(l, o.offset(x, 3, 6), (BlockState)Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
         }

         box(l, o, 16, 2, 8, 26, 2, 8, Blocks.GLASS_PANE.defaultBlockState());
         wallSign(l, o.offset(21, 3, 9), Direction.SOUTH, "МИНИСТЕРСТВО", "ОЧЕРЕДЕЙ", "", "");
         wallSign(l, o.offset(31, 2, 4), Direction.EAST, "Вход здесь", "Ожидание:", "5 минут", "(примерно)");
         wallSign(l, o.offset(18, 2, 9), Direction.SOUTH, "В конце очереди", "выдаём", "что-нибудь", "хорошее. Иногда");
         npc(l, o.offset(13, 0, 4), -90.0F, "§eСотрудник окна №1", "clerk");

         for(int i = 0; i < 6; ++i) {
            npc(l, o.offset(16 + i * 2, 0, 4), 90.0F, QUEUE_NAMES[i], "queue");
         }

         box(l, o, 1, 0, 19, 12, 3, 19, Blocks.DARK_OAK_PLANKS.defaultBlockState());
         box(l, o, 1, 4, 19, 12, 4, 19, Blocks.DARK_OAK_SLAB.defaultBlockState());
         wallSign(l, o.offset(3, 3, 18), Direction.NORTH, "§4ДОСКА", "§4ПОЗОРА", "", "");
         wallSign(l, o.offset(10, 3, 18), Direction.NORTH, "§2ДОСКА", "§2ПОЧЁТА", "", "");
         wallSign(l, o.offset(9, 2, 18), Direction.NORTH, "Свинья", "Ни одного", "нарушения", "(сидит)");
         wallSign(l, o.offset(10, 2, 18), Direction.NORTH, "Курица", "Лучший доносчик", "месяца", "");
         wallSign(l, o.offset(11, 2, 18), Direction.NORTH, "Раб из", "повозки", "Ни разу", "не отдыхал");
         wallSign(l, o.offset(10, 1, 18), Direction.NORTH, "Вы", "(нет)", "", "");
         Korol.state.square = new int[]{o.getX(), o.getY(), o.getZ()};
         updateBoard(l.getServer());
         statue(l, o.offset(22, 0, 15), Direction.NORTH);
         protect(o.offset(-1, -1, -1), o.offset(32, 14, 22));

         for(ItemEntity it : l.getEntitiesOfClass(ItemEntity.class, new AABB(Vec3.atCenterOf(o.offset(-3, -3, -3)), Vec3.atCenterOf(o.offset(35, 16, 25))))) {
            it.discard();
         }

         for(ServerPlayer pl : l.players()) {
            KNet.announce(pl, "Указ Его Величества Короля Рахита Третьего!", "Открыта Королевская площадь: турагентство, Министерство очередей, доска позора. Рядом — конюшня, Банк Короля и Королевская пушка", 220, false);
            KState.PlayerRec r = Korol.state.rec(pl.getUUID().toString());
            r.taxPaid = 0;
            r.taxDeadline = Korol.state.totalTicks + 12000L;
         }

         Korol.LOG.info("[Король] площадь у {}", o.toShortString());
      }
   }

   static Villager npc(ServerLevel l, BlockPos at, float yaw, String name, String kind) {
      Villager v = (Villager)EntityTypes.VILLAGER.create(l, EntitySpawnReason.EVENT);
      v.snapTo((double)at.getX() + (double)0.5F, (double)at.getY(), (double)at.getZ() + (double)0.5F, yaw, 0.0F);
      v.setYHeadRot(yaw);
      v.setYBodyRot(yaw);
      v.setNoAi(true);
      v.setPermanentlyInvulnerable(true);
      v.setPersistenceRequired();
      v.setCustomName(Component.literal(name));
      v.setCustomNameVisible(kind.equals("travel") || kind.equals("clerk"));
      v.addTag("korol_npc");
      v.addTag("korol_" + kind);
      l.addFreshEntity(v);
      return v;
   }

   static void statue(ServerLevel l, BlockPos b, Direction face) {
      Direction right = face.getClockWise();
      BlockState robe = ((Block)Blocks.WOOL.purple()).defaultBlockState();
      BlockState skin = Blocks.SMOOTH_SANDSTONE.defaultBlockState();
      BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState();

      for(int a = -1; a <= 1; ++a) {
         for(int c = -1; c <= 1; ++c) {
            BlockPos q = b.relative(right, a).relative(face, c);
            set(l, q, Blocks.POLISHED_ANDESITE.defaultBlockState());

            for(int y = 1; y <= 4; ++y) {
               set(l, q.above(y), robe);
            }

            set(l, q.above(5), skin);
            set(l, q.above(6), skin);
            set(l, q.above(7), gold);
         }
      }

      BlockPos front = b.relative(face, 1);
      set(l, front.above(4), gold);
      set(l, front.relative(right, -1).above(6), Blocks.COAL_BLOCK.defaultBlockState());
      set(l, front.relative(right, 1).above(6), Blocks.COAL_BLOCK.defaultBlockState());

      for(int a = -1; a <= 1; ++a) {
         set(l, front.relative(right, a).above(5), ((Block)Blocks.WOOL.white()).defaultBlockState());
      }

      set(l, b.relative(right, 2).above(3), robe);
      set(l, b.relative(right, -2).above(3), robe);
      set(l, b.relative(right, 2).above(4), Blocks.END_ROD.defaultBlockState());
      set(l, b.relative(right, 2).above(5), Blocks.GOLD_BLOCK.defaultBlockState());

      for(int a : new int[]{-1, 1}) {
         for(int c : new int[]{-1, 1}) {
            set(l, b.relative(right, a).relative(face, c).above(8), gold);
         }
      }

      BlockPos sign = b.relative(face, 2);
      if (l.getBlockState(sign).canBeReplaced()) {
         set(l, sign, (BlockState)Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, face));
         Sites.text(l, sign, "Его Величество", "Рахит III", "в натуральную", "величину");
      }

      protect(b.offset(-2, 0, -2), b.offset(2, 8, 2));
   }

   static void giftStatue(ServerLevel l, ServerPlayer p) {
      Vec3 look = p.getLookAngle().multiply((double)1.0F, (double)0.0F, (double)1.0F).normalize();
      double base = Math.atan2(look.z, look.x);
      BlockPos b = null;
      Vec3 fdir = look;

      label161:
      for(int i = 0; i < 16; ++i) {
         double a = base + (double)((i % 2 == 0 ? 1 : -1) * (i / 2)) * Math.PI / (double)8.0F;

         for(int d = 10; d <= 16; d += 3) {
            int x = Mth.floor(p.getX() + Math.cos(a) * (double)d);
            int z = Mth.floor(p.getZ() + Math.sin(a) * (double)d);
            int min = Integer.MAX_VALUE;
            int max = Integer.MIN_VALUE;

            for(int dx = -1; dx <= 1; ++dx) {
               for(int dz = -1; dz <= 1; ++dz) {
                  int y = l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz);
                  min = Math.min(min, y);
                  max = Math.max(max, y);
               }
            }

            if (max - min <= 1 && !(Math.abs((double)max - p.getY()) > (double)10.0F) && l.getFluidState(new BlockPos(x, min - 1, z)).isEmpty()) {
               BlockPos c = new BlockPos(x, max, z);
               boolean clear = true;

               for(int dx = -2; dx <= 2 && clear; ++dx) {
                  for(int dz = -2; dz <= 2 && clear; ++dz) {
                     for(int dy = 0; dy <= 9; ++dy) {
                        BlockState st = l.getBlockState(c.offset(dx, dy, dz));
                        if (!st.isAir() && !st.canBeReplaced() && !st.is(BlockTags.LEAVES) && !st.is(BlockTags.LOGS)) {
                           clear = false;
                           break;
                        }
                     }
                  }
               }

               if (isProtected(c)) {
                  clear = false;
               }

               if (clear) {
                  b = c;
                  fdir = (new Vec3(p.getX() - (double)x, (double)0.0F, p.getZ() - (double)z)).normalize();
                  break label161;
               }
            }
         }
      }

      if (b != null) {
         for(int dx = -2; dx <= 2; ++dx) {
            for(int dz = -2; dz <= 2; ++dz) {
               for(int dy = 0; dy <= 9; ++dy) {
                  set(l, b.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
               }

               if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                  for(int dy = -1; dy >= -3; --dy) {
                     BlockPos q = b.offset(dx, dy, dz);
                     if (l.getBlockState(q).canBeReplaced()) {
                        set(l, q, Blocks.STONE_BRICKS.defaultBlockState());
                     }
                  }
               }
            }
         }

         Direction face = Direction.getApproximateNearest(fdir.x, (double)0.0F, fdir.z);
         statue(l, b, face);
         ++Korol.state.statues;
         Korol.state.save();
         l.sendParticles(ParticleTypes.CLOUD, (double)b.getX() + (double)0.5F, (double)(b.getY() + 4), (double)b.getZ() + (double)0.5F, 60, (double)1.5F, (double)3.0F, (double)1.5F, 0.02);

         for(ServerPlayer pl : l.players()) {
            KNet.announce(pl, "Подарок от Короля!", "Рядом с " + p.getGameProfile().name() + " установлена статуя Его Величества. Повредите хоть блок — арест", 180, false);
            Msg.sound(pl, KSounds.FANFARE, 1.0F, 1.1F);
         }

         Korol.LOG.info("[Король] статуя у {}", b.toShortString());
      }
   }

   static void buildCastle(ServerLevel l, ServerPlayer p) {
      int bx = 0;
      int bz = 0;
      int by = Integer.MIN_VALUE;

      for(int dx = -160; dx <= 160; dx += 4) {
         for(int dz = -160; dz <= 160; dz += 4) {
            if (dx * dx + dz * dz >= 1600) {
               int x = Mth.floor(p.getX()) + dx;
               int z = Mth.floor(p.getZ()) + dz;
               if (l.getChunkSource().hasChunk(x >> 4, z >> 4)) {
                  int y = l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                  if (l.getFluidState(new BlockPos(x, y - 1, z)).isEmpty() && y > by) {
                     by = y;
                     bx = x;
                     bz = z;
                  }
               }
            }
         }
      }

      if (by != Integer.MIN_VALUE) {
         BlockPos c = new BlockPos(bx, by, bz);
         BlockState wall = Blocks.STONE_BRICKS.defaultBlockState();
         BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState();

         for(int x = -6; x <= 6; ++x) {
            for(int z = -6; z <= 6; ++z) {
               for(int y = -1; y >= -14; --y) {
                  BlockPos q = c.offset(x, y, z);
                  BlockState s = l.getBlockState(q);
                  if (!s.isAir() && !s.canBeReplaced() && !s.is(BlockTags.LEAVES) && s.getFluidState().isEmpty()) {
                     break;
                  }

                  set(l, q, wall);
               }

               boolean edge = Math.abs(x) == 6 || Math.abs(z) == 6;

               for(int y = 0; y <= 20; ++y) {
                  set(l, c.offset(x, y, z), Blocks.AIR.defaultBlockState());
               }

               set(l, c.offset(x, -1, z), Blocks.POLISHED_ANDESITE.defaultBlockState());
               if (edge) {
                  for(int y = 0; y <= 6; ++y) {
                     set(l, c.offset(x, y, z), wall);
                  }

                  if ((x + z) % 2 == 0) {
                     set(l, c.offset(x, 7, z), wall);
                  }
               }
            }
         }

         for(int sx : new int[]{-6, 6}) {
            for(int sz : new int[]{-6, 6}) {
               for(int x = -1; x <= 1; ++x) {
                  for(int z = -1; z <= 1; ++z) {
                     for(int y = 0; y <= 11; ++y) {
                        set(l, c.offset(sx + x, y, sz + z), wall);
                     }

                     set(l, c.offset(sx + x, 12, sz + z), gold);
                  }
               }

               set(l, c.offset(sx, 13, sz), gold);
            }
         }

         for(int x = -2; x <= 2; ++x) {
            for(int z = -2; z <= 2; ++z) {
               for(int y = 0; y <= 15; ++y) {
                  set(l, c.offset(x, y, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
               }

               set(l, c.offset(x, 16, z), gold);
            }
         }

         for(int y = 17; y <= 21; ++y) {
            set(l, c.offset(0, y, 0), Blocks.SPRUCE_FENCE.defaultBlockState());
         }

         for(int x = 1; x <= 3; ++x) {
            for(int y = 19; y <= 21; ++y) {
               set(l, c.offset(x, y, 0), ((Block)Blocks.WOOL.purple()).defaultBlockState());
            }
         }

         for(Direction d : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            BlockPos w = c.relative(d, 3).above(10);
            set(l, w, Blocks.GLOWSTONE.defaultBlockState());
            BlockPos gate = c.relative(d, 6);
            set(l, gate, Blocks.IRON_BARS.defaultBlockState());
            set(l, gate.above(), Blocks.IRON_BARS.defaultBlockState());
            BlockPos sign = c.relative(d, 7).above(2);
            set(l, sign, (BlockState)Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, d));
            Sites.text(l, sign, "ЗАМОК КОРОЛЯ", "Не стучать", "Король занят", "(всегда)");
         }

         for(int x = -5; x <= 5; ++x) {
            for(int z = -5; z <= 5; ++z) {
               for(int y = 0; y <= 6; ++y) {
                  BlockPos q = c.offset(x, y, z);
                  if (l.getBlockState(q).isAir()) {
                     set(l, q, Blocks.BARRIER.defaultBlockState());
                  }
               }
            }
         }

         Korol.state.castle = new int[]{c.getX(), c.getY(), c.getZ()};
         protect(c.offset(-7, -14, -7), c.offset(7, 22, 7));
         Korol.LOG.info("[Король] замок на горе у {}", c.toShortString());
      }
   }

   public static void updateBoard(MinecraftServer s) {
      int[] sq = Korol.state.square;
      if (sq != null && sq[1] != -999) {
         ServerLevel l = s.overworld();
         BlockPos o = new BlockPos(sq[0], sq[1], sq[2]);
         List<Map.Entry<String, KState.PlayerRec>> recs = new ArrayList(Korol.state.players.entrySet());
         recs.sort((a, b) -> Integer.compare(((KState.PlayerRec)b.getValue()).arrests, ((KState.PlayerRec)a.getValue()).arrests));
         int i = 0;

         for(Map.Entry<String, KState.PlayerRec> e : recs) {
            if (i >= 8) {
               break;
            }

            String name = nameOf(s, (String)e.getKey());
            if (name != null) {
               KState.PlayerRec r = (KState.PlayerRec)e.getValue();
               String[] crime = Sites.wrap(r.lastCrime == null ? "" : r.lastCrime, 15, 2);
               BlockPos sp = o.offset(2 + i % 4, 2 - i / 4, 18);
               set(l, sp, (BlockState)Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.NORTH));
               Sites.text(l, sp, "§4" + name, "Арестов: " + r.arrests, crime[0], crime[1]);
               ++i;
            }
         }

      }
   }

   private static String nameOf(MinecraftServer s, String uuid) {
      try {
         ServerPlayer p = s.getPlayerList().getPlayer(UUID.fromString(uuid));
         return p != null ? p.getGameProfile().name() : null;
      } catch (Exception var3) {
         return null;
      }
   }

   public static String taxLine(ServerPlayer p) {
      return null;
   }

   public static int taxSecondsLeft(ServerPlayer p) {
      KState.PlayerRec r = Korol.state.rec(p.getUUID().toString());
      return (int)Math.max(0L, (r.taxDeadline - Korol.state.totalTicks) / 20L);
   }

   private static void tickTax(ServerPlayer p, long tt) {
      if (Korol.state.square != null && Korol.state.square[1] != -999 && !Korol.state.paused && !Korol.state.finaleDone) {
         KState.PlayerRec r = Korol.state.rec(p.getUUID().toString());
         if (r.taxDeadline == 0L) {
            r.taxDeadline = tt + 12000L;
         } else {
            long left = r.taxDeadline - tt;
            if (r.taxPaid < 10 && (left == 2400L || left == 600L)) {
               int var10001 = 10 - r.taxPaid;
               Msg.bar(p, "§6Налоговая ждёт: сдайте инспектору ещё " + var10001 + " предметов. Осталось " + left / 20L + " с");
            }

            if (left <= 0L) {
               boolean paid = r.taxPaid >= 10;
               r.taxPaid = 0;
               r.taxDeadline = tt + 12000L;
               Korol.state.save();
               if (!paid && !Arrest.busy(p)) {
                  Law.violate(p, "Неуплата налога");
               } else if (paid) {
                  Msg.bar(p, "§aНалог за этот период уплачен. Новый период начался. Сдавайте ещё");
               }

               KNet.syncHud(p.level().getServer());
            }

         }
      }
   }

   public static boolean onUseEntity(ServerPlayer p, Entity e) {
      if (e instanceof Villager v) {
         if (!v.entityTags().contains("korol_tax") && !v.entityTags().contains("korol_travel")) {
            if (v.entityTags().contains("korol_clerk")) {
               Msg.bar(p, "§eСотрудник окна №1: §fВстаньте в очередь. В конец. Вход с другой стороны");
               return true;
            } else if (v.entityTags().contains("korol_queue")) {
               Msg.bar(p, "§e" + v.getName().getString() + ": §fЯ тут стою! Не пролезайте!");
               p.level().playSound((Entity)null, v.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.0F, 1.0F);
               return true;
            } else {
               return false;
            }
         } else {
            Travel.use(p, v);
            return true;
         }
      } else {
         return false;
      }
   }

   private static AABB queueZone() {
      int[] sq = Korol.state.square;
      return new AABB((double)(sq[0] + 14), (double)(sq[1] - 1), (double)(sq[2] + 3), (double)(sq[0] + 30), (double)(sq[1] + 3), (double)(sq[2] + 6));
   }

   public static boolean inQueue(ServerPlayer p) {
      Integer q = (Integer)queue.get(p.getUUID());
      return q != null && q > 0;
   }

   private static void tickQueue(ServerPlayer p) {
      int[] sq = Korol.state.square;
      if (sq != null && sq[1] != -999 && !Arrest.busy(p)) {
         boolean inside = queueZone().contains(p.position());
         Integer q = (Integer)queue.get(p.getUUID());
         if (!inside) {
            if (q != null && q > 40) {
               Msg.bar(p, "§cВы вышли из очереди. Теперь заново, в конец");
            }

            queue.remove(p.getUUID());
         } else {
            int t = q == null ? 0 : q;
            ++t;
            queue.put(p.getUUID(), t);
            int step = queueTicks / 6;
            int ahead = Math.max(0, 6 - t / step);
            if (t == 1) {
               Msg.title(p, "§eВы в очереди", "§fПеред вами: 6 человек", 40);
            }

            if (t % step == 0 && ahead > 0) {
               shuffleQueue(p.level());
               Msg.bar(p, "§eОчередь продвинулась! Перед вами: " + ahead);
            }

            if (t % 100 == 50 && ahead > 0) {
               Msg.bar(p, "§7Перед вами: " + ahead + " · " + QUEUE_TALK[RNG.nextInt(QUEUE_TALK.length)]);
            }

            if (t >= queueTicks) {
               queue.remove(p.getUUID());
               reward(p);
               Vec3 out = new Vec3((double)sq[0] + (double)31.5F, (double)sq[1], (double)sq[2] + (double)4.5F);
               p.teleportTo(p.level(), out.x, out.y, out.z, Set.of(), 90.0F, 0.0F, true);
            }

         }
      }
   }

   private static void shuffleQueue(ServerLevel l) {
      List<Villager> q = l.getEntitiesOfClass(Villager.class, queueZone().inflate((double)2.0F), (vx) -> vx.entityTags().contains("korol_queue"));
      if (!q.isEmpty()) {
         q.sort((a, b) -> Double.compare(a.getX(), b.getX()));
         Villager front = (Villager)q.get(0);
         l.sendParticles(ParticleTypes.POOF, front.getX(), front.getY() + (double)1.0F, front.getZ(), 10, 0.3, (double)0.5F, 0.3, 0.02);
         Vec3 tail = ((Villager)q.get(q.size() - 1)).position().add((double)2.0F, (double)0.0F, (double)0.0F);
         front.teleportTo(tail.x, tail.y, tail.z);

         for(Villager v : q) {
            if (v != front) {
               v.teleportTo(v.getX() - (double)2.0F, v.getY(), v.getZ());
            }
         }

         front.teleportTo(tail.x - (double)2.0F, tail.y, tail.z);
      }
   }

   static ItemStack named(Item item, int n, String name) {
      ItemStack st = new ItemStack(item, n);
      st.set(DataComponents.CUSTOM_NAME, Component.literal(name));
      return st;
   }

   public static ItemStack pardon() {
      ItemStack st = named(Items.PAPER, 1, "§aИндульгенция (прощает одно нарушение)");
      CompoundTag tag = new CompoundTag();
      tag.putBoolean("korol_pardon", true);
      st.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
      return st;
   }

   public static boolean usePardon(ServerPlayer p) {
      Inventory inv = p.getInventory();

      for(int i = 0; i < inv.getContainerSize(); ++i) {
         CustomData cd = (CustomData)inv.getItem(i).get(DataComponents.CUSTOM_DATA);
         if (cd != null && cd.copyTag().contains("korol_pardon")) {
            inv.getItem(i).shrink(1);
            return true;
         }
      }

      return false;
   }

   private static void reward(ServerPlayer p) {
      List<ItemStack> give = new ArrayList();
      give.add(named(Items.PAPER, 1, "§fСправка о том, что вы стояли в очереди"));
      int r = RNG.nextInt(100);
      String what;
      if (r < 25) {
         give.add(pardon());
         what = "Индульгенцию! Одно нарушение простят";
      } else if (r < 40) {
         give.add(named(Items.DIAMOND, 1, "§bАлмаз (выдан по ошибке)"));
         what = "алмаз. По ошибке. Не говорите Королю";
      } else if (r < 55) {
         give.add(named(Items.GOLDEN_APPLE, 1, "§6Яблоко за терпение"));
         what = "золотое яблоко за терпение";
      } else if (r < 70) {
         give.add(named(Items.IRON_INGOT, 8, "§fПенсия"));
         what = "пенсию: 8 железа";
      } else if (r < 85) {
         give.add(named(Items.EMERALD, 3, "§aКомпенсация морального ущерба"));
         what = "компенсацию морального ущерба";
      } else if (r < 95) {
         give.add(named(Items.EXPERIENCE_BOTTLE, 6, "§eОпыт стояния в очереди"));
         what = "опыт стояния в очереди";
      } else {
         give.add(named(Items.ENCHANTED_GOLDEN_APPLE, 1, "§dЯблоко из личного сада Короля"));
         what = "яблоко из личного сада Короля!";
      }

      for(ItemStack st : give) {
         if (!p.getInventory().add(st)) {
            p.drop(st, false, Prediction.SERVER_ONLY);
         }
      }

      Msg.title(p, "§aВаша очередь!", "§fВыдали: " + what, 70);
      Msg.sound(p, SoundEvents.PLAYER_LEVELUP, 1.0F, 1.0F);
   }
}
