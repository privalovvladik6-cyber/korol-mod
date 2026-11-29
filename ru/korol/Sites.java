package ru.korol;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Sites {
   private static final RandomSource RNG = RandomSource.create();
   public static final int W = 64;
   public static final int D = 40;
   private static final Map<Kind, UUID[]> slots = new HashMap();
   private static final Map<UUID, List<Entity>> crowds = new HashMap();
   private static final List<int[]> forcedChunks = new ArrayList();
   private static boolean preparing;
   static final int QX0 = 4;
   static final int QX1 = 15;
   static final int QZ0 = 4;
   static final int QZ1 = 15;
   static final int QDEPTH = 6;
   static final int PX0 = 22;
   static final int PX1 = 42;
   static final int PZ0 = 2;
   static final int PZ1 = 14;
   static final int[] CELLS = new int[]{24, 28, 32, 36};
   static final int[] STOCKS = new int[]{50, 57};
   static final int[] WHEELS = new int[]{22, 26};
   static final int WZ = 27;
   static final int WR = 3;
   private static final boolean[] lampOn = new boolean[2];
   private static final double[][] GUARDS = new double[][]{{(double)9.5F, (double)0.0F, (double)18.5F, (double)180.0F}, {(double)30.5F, (double)0.0F, (double)10.5F, (double)180.0F}, {(double)53.5F, (double)1.0F, (double)9.5F, (double)180.0F}, {(double)32.5F, (double)0.0F, (double)36.5F, (double)180.0F}, {(double)12.5F, (double)0.0F, (double)34.5F, (double)180.0F}, {(double)24.5F, (double)0.0F, (double)34.0F, (double)180.0F}, {(double)54.5F, (double)0.0F, (double)37.5F, (double)180.0F}};
   private static final String[] CROWD_NAMES = new String[]{"Добропорядочный гражданин", "Тётя Зина", "Просто прохожий", "Сосед с яйцами", "Бабушка", "Мальчик-зевака"};
   private static final String[] CROWD_LINES = new String[]{"Позор!", "Фу таким быть!", "Мама, смотри, преступник!", "Так ему и надо!", "Слава Королю!", "Я тоже прыгал, но меня не поймали", "У него лицо преступное", "Это же он свинью обидел!", "Билеты на завтра ещё есть?", "А снежки бесплатные?", "Я бы на его месте не нарушал"};
   private static final String[] POTATO_LINES = new String[]{"Картошка — второй хлеб. Первый — Королю", "Не ешь! Она посчитана", "Быстрее, урожай не ждёт", "Король любит пюре. Ты будешь любить картошку", "Одна картошка — одна улыбка Короля"};
   private static final String[] QUARRY_LINES = new String[]{"Быстрее копай! Король ждёт свой камень!", "Это не камень, это вклад в светлое будущее", "Кирку не ломать — она казённая", "Перерыв будет в следующей жизни", "Мой дед тут копал. И я копаю. Традиция!", "Камень пойдёт на новый трон"};
   private static final String[] PRISON_LINES = new String[]{"Не скучай, свинья вон пять лет сидит", "Подкоп делать бесполезно, пол бетонный. Ну, каменный", "Хорошее поведение сокращает срок. Шучу", "Курица тоже говорила, что невиновна", "Ужин? Сахар. Завтрак? Тоже сахар"};

   private static int[] T() {
      return Korol.state.territory;
   }

   public static BlockPos at(int lx, int ly, int lz) {
      int[] t = T();
      return new BlockPos(t[0] + lx, t[1] + ly, t[2] + lz);
   }

   public static Vec3 atv(double lx, double ly, double lz) {
      int[] t = T();
      return new Vec3((double)t[0] + lx, (double)t[1] + ly, (double)t[2] + lz);
   }

   public static Vec3 gate(Kind k) {
      return atv((double)32.0F, (double)0.0F, (double)44.5F);
   }

   public static Kind pick(ServerPlayer p) {
      if (!Arrest.forced.isEmpty()) {
         return (Kind)Arrest.forced.poll();
      } else {
         List<Kind> free = new ArrayList();

         for(Kind k : Sites.Kind.values()) {
            if (freeSlot(k) >= 0) {
               free.add(k);
            }
         }

         if (free.isEmpty()) {
            return Sites.Kind.QUARRY;
         } else {
            return (Kind)free.get(RNG.nextInt(free.size()));
         }
      }
   }

   private static int freeSlot(Kind k) {
      UUID[] s = (UUID[])slots.computeIfAbsent(k, (x) -> new UUID[2]);

      for(int i = 0; i < s.length; ++i) {
         if (s[i] == null) {
            return i;
         }
      }

      return -1;
   }

   public static void prepare(ServerLevel level, Vec3 near) {
      if (!Korol.state.built && !preparing) {
         if (Korol.state.territory == null) {
            double a = (double)RNG.nextInt(4) * Math.PI / (double)2.0F;
            int cx = Mth.floor(near.x + Math.cos(a) * (double)Korol.config.territoryDistance);
            int cz = Mth.floor(near.z + Math.sin(a) * (double)Korol.config.territoryDistance);
            Korol.state.territory = new int[]{cx - 32, level.getSeaLevel() + 1, cz - 20};
            Korol.state.built = false;
            Korol.state.save();
         }

         int[] t = T();
         forcedChunks.clear();

         for(int cx = t[0] - 4 >> 4; cx <= t[0] + 64 + 4 >> 4; ++cx) {
            for(int cz = t[2] - 4 >> 4; cz <= t[2] + 40 + 10 >> 4; ++cz) {
               level.setChunkForced(cx, cz, true);
               forcedChunks.add(new int[]{cx, cz});
            }
         }

         preparing = true;
         Korol.LOG.info("[Король] готовим место под исправительную территорию у {} {}", t[0], t[2]);
      }
   }

   public static void ensure(ServerLevel level, ServerPlayer near) {
      if (Korol.state.built && Korol.state.sitesVersion < 2) {
         buildStage2(level);
         spawnGuards(level);
         Korol.state.sitesVersion = 2;
         Korol.state.save();
      }

      if (!Korol.state.built) {
         if (!preparing) {
            prepare(level, near.position());
         }

         finishBuild(level);
      }
   }

   private static void finishBuild(ServerLevel level) {
      if (!Korol.state.built) {
         long t0 = System.currentTimeMillis();
         int[] t = T();
         int[] hs = new int[9];
         int i = 0;

         for(int dx = 0; dx <= 2; ++dx) {
            for(int dz = 0; dz <= 2; ++dz) {
               hs[i++] = level.getHeight(Types.OCEAN_FLOOR, t[0] + dx * 32, t[2] + dz * 20);
            }
         }

         Arrays.sort(hs);
         t[1] = Mth.clamp(hs[4], level.getSeaLevel() + 1, 150);
         build(level);
         Korol.state.built = true;
         Korol.state.sitesVersion = 2;
         Korol.state.save();

         for(int[] c : forcedChunks) {
            level.setChunkForced(c[0], c[1], false);
         }

         forcedChunks.clear();
         preparing = false;
         Korol.LOG.info("[Король] исправительная территория построена у {} за {} мс", at(0, 0, 0).toShortString(), System.currentTimeMillis() - t0);
      }
   }

   private static void set(ServerLevel l, BlockPos p, BlockState s) {
      l.setBlock(p, s, 2);
   }

   private static void set(ServerLevel l, int x, int y, int z, BlockState s) {
      set(l, at(x, y, z), s);
   }

   private static void box(ServerLevel l, int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
      for(int x = x0; x <= x1; ++x) {
         for(int y = y0; y <= y1; ++y) {
            for(int z = z0; z <= z1; ++z) {
               set(l, x, y, z, s);
            }
         }
      }

   }

   private static void build(ServerLevel l) {
      BlockState air = Blocks.AIR.defaultBlockState();

      for(int x = -3; x < 67; ++x) {
         for(int z = -3; z < 49; ++z) {
            boolean inside = x >= 0 && x < 64 && z >= 0 && z < 40;
            boolean road = x >= 29 && x <= 35 && z >= 40;

            for(int y = 1; y <= 16; ++y) {
               set(l, x, y, z, air);
            }

            set(l, x, 0, z, air);
            BlockState top = inside ? Blocks.STONE_BRICKS.defaultBlockState() : (road ? Blocks.DIRT_PATH.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState());
            if (inside && (x + z) % 7 == 0) {
               top = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
            }

            if (inside && (x * 3 + z * 5) % 11 == 0) {
               top = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
            }

            set(l, x, -1, z, top);

            for(int y = -5; y <= -2; ++y) {
               set(l, x, y, z, y > -3 ? Blocks.DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState());
            }
         }
      }

      for(int x = 0; x < 64; ++x) {
         for(int z = 0; z < 40; ++z) {
            boolean edge = x == 0 || z == 0 || x == 63 || z == 39;
            if (edge && (z != 39 || x < 30 || x > 34)) {
               box(l, x, 0, z, x, 2, z, Blocks.STONE_BRICKS.defaultBlockState());
               set(l, x, 3, z, Blocks.IRON_BARS.defaultBlockState());
            }
         }
      }

      for(int x : new int[]{29, 35}) {
         box(l, x, 0, 39, x, 4, 39, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
         set(l, x, 5, 39, Blocks.LANTERN.defaultBlockState());
      }

      box(l, 29, 5, 39, 35, 5, 39, Blocks.DARK_OAK_PLANKS.defaultBlockState());
      set(l, 29, 6, 39, Blocks.LANTERN.defaultBlockState());
      set(l, 35, 6, 39, Blocks.LANTERN.defaultBlockState());
      wallSign(l, 31, 4, 40, Direction.SOUTH, "ИСПРАВИТЕЛЬНАЯ", "ТЕРРИТОРИЯ", "Его Величества", "");
      wallSign(l, 32, 4, 40, Direction.SOUTH, "", "Добро", "пожаловать!", "");
      wallSign(l, 33, 4, 40, Direction.SOUTH, "Выход", "не", "предусмотрен", "");
      buildQuarry(l);
      buildPrison(l);
      buildShame(l);
      buildStage2(l);
      spawnGuards(l);
   }

   private static void wallSign(ServerLevel l, int x, int y, int z, Direction facing, String... lines) {
      BlockPos p = at(x, y, z);
      set(l, p, (BlockState)Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, facing));
      text(l, p, lines);
   }

   private static void standSign(ServerLevel l, int x, int y, int z, int rot, String... lines) {
      BlockPos p = at(x, y, z);
      set(l, p, (BlockState)Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, rot));
      text(l, p, lines);
   }

   static void text(ServerLevel l, BlockPos p, String... lines) {
      BlockEntity var4 = l.getBlockEntity(p);
      if (var4 instanceof SignBlockEntity sign) {
         Component[] m = new Component[4];

         for(int i = 0; i < 4; ++i) {
            m[i] = Component.literal(i < lines.length ? lines[i] : "");
         }

         SignText t = new SignText(List.of(m), List.of(m), DyeColor.BLACK, false);
         sign.setText(t, SignTextSlot.FRONT);
         sign.setText(t, SignTextSlot.BACK);
         sign.setChanged();
         l.sendBlockUpdated(p, sign.getBlockState(), sign.getBlockState(), 3);
      }

   }

   private static void buildQuarry(ServerLevel l) {
      for(int x = 3; x <= 16; ++x) {
         for(int z = 3; z <= 16; ++z) {
            boolean edge = x == 3 || x == 16 || z == 3 || z == 16;
            if (edge && (z != 16 || x < 9 || x > 10)) {
               set(l, x, 0, z, Blocks.OAK_FENCE.defaultBlockState());
            }
         }
      }

      refillQuarry(l);
      standSign(l, 8, 0, 17, 0, "КАМЕНОЛОМНЯ", "им. Короля", "Рахита III", "");
      standSign(l, 11, 0, 17, 0, "Норма:", "сколько скажут", "Обед:", "не положен");
   }

   static void refillQuarry(ServerLevel l) {
      for(int x = 4; x <= 15; ++x) {
         for(int z = 4; z <= 15; ++z) {
            for(int y = -6; y <= -1; ++y) {
               int r = RNG.nextInt(100);
               BlockState s = r < 70 ? Blocks.STONE.defaultBlockState() : (r < 85 ? Blocks.ANDESITE.defaultBlockState() : (r < 95 ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.COAL_ORE.defaultBlockState()));
               set(l, x, y, z, s);
            }
         }
      }

      box(l, 4, 0, 4, 15, 4, 15, Blocks.AIR.defaultBlockState());
      box(l, 3, -7, 3, 16, -7, 16, Blocks.BEDROCK.defaultBlockState());

      for(int y = -6; y <= -2; ++y) {
         for(int x = 3; x <= 16; ++x) {
            set(l, x, y, 3, Blocks.BEDROCK.defaultBlockState());
            set(l, x, y, 16, Blocks.BEDROCK.defaultBlockState());
         }

         for(int z = 3; z <= 16; ++z) {
            set(l, 3, y, z, Blocks.BEDROCK.defaultBlockState());
            set(l, 16, y, z, Blocks.BEDROCK.defaultBlockState());
         }
      }

   }

   private static void buildPrison(ServerLevel l) {
      BlockState wall = Blocks.STONE_BRICKS.defaultBlockState();
      box(l, 22, 0, 2, 42, 4, 14, wall);
      box(l, 23, 0, 3, 41, 3, 13, Blocks.AIR.defaultBlockState());
      box(l, 22, 5, 2, 42, 5, 14, Blocks.DEEPSLATE_TILES.defaultBlockState());
      box(l, 23, -1, 3, 41, -1, 13, Blocks.POLISHED_ANDESITE.defaultBlockState());

      for(int cx : CELLS) {
         box(l, cx - 1, 0, 3, cx - 1, 3, 7, wall);
         box(l, cx + 3, 0, 3, cx + 3, 3, 7, wall);
         box(l, cx, 0, 7, cx + 2, 3, 7, Blocks.IRON_BARS.defaultBlockState());
         set(l, cx + 1, 3, 4, (BlockState)Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
      }

      set(l, CELLS[0], 0, 4, Blocks.COMPOSTER.defaultBlockState());
      set(l, CELLS[1] + 2, 0, 4, Blocks.CAULDRON.defaultBlockState());
      set(l, 32, 0, 14, (BlockState)Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH));
      set(l, 32, 1, 14, (BlockState)((BlockState)Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH)).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
      wallSign(l, 31, 2, 15, Direction.SOUTH, "ТЮРЬМА", "(уютная)", "", "Отзывы: 5 звёзд");
      wallSign(l, 33, 2, 15, Direction.SOUTH, "Свидания", "запрещены", "Побеги", "тоже");
      set(l, 34, 2, 9, Blocks.LANTERN.defaultBlockState());
      set(l, 26, 2, 9, Blocks.LANTERN.defaultBlockState());
      wallSign(l, CELLS[2] + 1, 2, 8, Direction.SOUTH, "Свинья", "Срок: 5 лет", "За неуплату", "налога");
      wallSign(l, CELLS[3] + 1, 2, 8, Direction.SOUTH, "Курица", "Срок: пожизненно", "Ложный донос", "(на Короля)");
   }

   private static void buildShame(ServerLevel l) {
      box(l, 46, -1, 3, 61, -1, 20, Blocks.SMOOTH_STONE.defaultBlockState());
      box(l, 47, 0, 5, 60, 0, 9, Blocks.SPRUCE_PLANKS.defaultBlockState());

      for(int sx : STOCKS) {
         box(l, sx - 2, 1, 7, sx - 2, 2, 7, Blocks.DARK_OAK_FENCE.defaultBlockState());
         box(l, sx + 2, 1, 7, sx + 2, 2, 7, Blocks.DARK_OAK_FENCE.defaultBlockState());
         BlockState board = (BlockState)Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
         set(l, sx - 1, 2, 7, board);
         set(l, sx + 1, 2, 7, board);
         box(l, sx - 2, 3, 7, sx + 2, 3, 7, board);
         set(l, sx, 3, 6, (BlockState)Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.NORTH));
         set(l, sx, 3, 8, (BlockState)Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.SOUTH));
         shameSign(l, sx, "(свободно)");
      }

      for(int z : new int[]{14, 17}) {
         for(int x = 48; x <= 59; ++x) {
            if (x != 53 && x != 54) {
               set(l, x, 0, z, (BlockState)Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
            }
         }
      }

      standSign(l, 53, 0, 11, 8, "ПЛОЩАДЬ", "ПОЗОРА", "Вход для", "зрителей бесплатный");
      standSign(l, 54, 0, 11, 8, "Снежки и яйца", "выдаются", "на входе", "");
   }

   private static void shameSign(ServerLevel l, int sx, String reason) {
      String[] w = wrap(reason, 15, 3);
      text(l, at(sx, 3, 8), "§4ПОЗОР", w[0], w[1], w[2]);
      text(l, at(sx, 3, 6), "§4ПОЗОР", w[0], w[1], w[2]);
   }

   static String[] wrap(String s, int width, int lines) {
      String[] out = new String[lines];
      Arrays.fill(out, "");
      int li = 0;

      for(String word : s.split(" ")) {
         if (li >= lines) {
            break;
         }

         if (out[li].isEmpty()) {
            out[li] = word;
         } else if (out[li].length() + 1 + word.length() <= width) {
            out[li] = out[li] + " " + word;
         } else {
            ++li;
            if (li < lines) {
               out[li] = word;
            }
         }
      }

      return out;
   }

   static Vec3 wheelSpot(int slot) {
      return atv((double)WHEELS[slot] + (double)0.5F, (double)1.0F, (double)27.5F);
   }

   static Vec3 parkourStart() {
      return atv((double)48.0F, (double)0.0F, (double)35.0F);
   }

   static Vec3 potatoSpot(int slot) {
      return atv((double)6.5F + (double)(slot * 6), (double)0.0F, (double)24.0F);
   }

   private static void buildStage2(ServerLevel l) {
      BlockState air = Blocks.AIR.defaultBlockState();
      box(l, 2, 0, 22, 17, 0, 33, Blocks.OAK_FENCE.defaultBlockState());
      box(l, 3, 0, 23, 16, 0, 32, air);
      box(l, 3, -2, 23, 16, -2, 32, Blocks.STONE.defaultBlockState());
      box(l, 3, -1, 28, 16, -1, 28, Blocks.WATER.defaultBlockState());
      set(l, 9, 0, 33, air);
      set(l, 10, 0, 33, air);
      replant(l);
      standSign(l, 8, 0, 34, 0, "КАРТОФЕЛЬНОЕ", "ПОЛЕ", "Урожай — Королю", "Вам — опыт");

      for(int i = 0; i < WHEELS.length; ++i) {
         int wx = WHEELS[i];
         box(l, wx - 1, 0, 23, wx + 1, 7, 31, air);
         paintWheel(l, i, 0);

         for(int dy = 1; dy <= 2; ++dy) {
            for(int d : new int[]{-1, 1}) {
               if (l.getBlockState(at(wx + d, dy, 27)).isAir()) {
                  set(l, wx + d, dy, 27, Blocks.BARRIER.defaultBlockState());
               }

               if (l.getBlockState(at(wx, dy, 27 + d)).isAir()) {
                  set(l, wx, dy, 27 + d, Blocks.BARRIER.defaultBlockState());
               }
            }
         }

         set(l, wx, 3, 27, Blocks.BARRIER.defaultBlockState());
         box(l, wx, 0, 32, wx, 1, 32, Blocks.SPRUCE_FENCE.defaultBlockState());
         set(l, wx, 2, 32, Blocks.REDSTONE_LAMP.defaultBlockState());
      }

      standSign(l, 24, 0, 33, 0, "КОЛЁСА", "Энергия — Королю", "Свет — тоже", "");
      box(l, 46, 0, 23, 61, 0, 36, Blocks.NETHER_BRICK_FENCE.defaultBlockState());
      box(l, 47, 0, 24, 60, 0, 35, air);
      box(l, 47, -1, 24, 60, -1, 35, air);
      box(l, 47, -2, 24, 60, -2, 35, Blocks.LAVA.defaultBlockState());
      box(l, 47, -3, 24, 60, -3, 35, Blocks.STONE.defaultBlockState());
      set(l, 53, 0, 36, air);
      box(l, 47, -1, 34, 48, -1, 35, Blocks.STONE_BRICKS.defaultBlockState());
      int[][] path = new int[][]{{50, 34, 0}, {52, 33, 0}, {54, 34, 1}, {56, 33, 0}, {58, 32, 0}, {58, 30, 1}, {56, 29, 0}, {54, 30, 0}, {52, 29, 1}, {50, 28, 0}, {50, 26, 0}, {52, 25, 1}, {54, 26, 0}, {56, 25, 0}, {57, 27, 1}};

      for(int[] s : path) {
         set(l, s[0], -1, s[1], Blocks.POLISHED_BLACKSTONE.defaultBlockState());
         if (s[2] == 1) {
            set(l, s[0], 0, s[1], Blocks.POLISHED_BLACKSTONE.defaultBlockState());
         }
      }

      box(l, 59, -1, 24, 60, -1, 25, Blocks.GOLD_BLOCK.defaultBlockState());
      standSign(l, 52, 0, 37, 0, "ПАРКУР", "над лавой", "Падать запрещено", "указом");
   }

   private static void replant(ServerLevel l) {
      BlockState ripe = (BlockState)Blocks.POTATOES.defaultBlockState().setValue(CropBlock.AGE, 7);
      BlockState farm = (BlockState)Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7);

      for(int x = 3; x <= 16; ++x) {
         for(int z = 23; z <= 32; ++z) {
            if (z != 28) {
               set(l, x, -1, z, farm);
               set(l, x, 0, z, ripe);
            }
         }
      }

   }

   static void paintWheel(ServerLevel l, int slot, int phase) {
      int wx = WHEELS[slot];
      int n = 28;

      for(int i = 0; i < n; ++i) {
         double a = (double)i * Math.PI * (double)2.0F / (double)n;
         int dz = (int)Math.round(Math.cos(a) * (double)3.0F);
         int dy = (int)Math.round(Math.sin(a) * (double)3.0F);
         boolean dark = (i + phase) / 3 % 2 == 0;
         set(l, wx, 3 + dy, 27 + dz, dark ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : Blocks.BIRCH_PLANKS.defaultBlockState());
      }

      BlockState axle = (BlockState)Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.X);
      set(l, wx - 1, 3, 27, axle);
      set(l, wx + 1, 3, 27, axle);
   }

   static void setLamp(ServerLevel l, int slot, boolean on) {
      if (lampOn[slot] != on) {
         lampOn[slot] = on;
         l.setBlock(at(WHEELS[slot], 2, 32), (BlockState)Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, on), 2);
      }
   }

   private static void spawnGuards(ServerLevel l) {
      for(double[] g : GUARDS) {
         guardAt(l, atv(g[0], g[1], g[2]), (float)g[3]);
      }

   }

   private static StaffEntity guardAt(ServerLevel l, Vec3 v, float yaw) {
      Iterator var3 = l.getEntitiesOfClass(StaffEntity.class, (new AABB(v, v)).inflate((double)1.5F), (ex) -> ex.role() == 2).iterator();
      if (var3.hasNext()) {
         StaffEntity e = (StaffEntity)var3.next();
         return e;
      } else {
         StaffEntity g = ((StaffEntity)Korol.STAFF.create(l, EntitySpawnReason.EVENT)).role(2);
         g.snapTo(v.x, v.y, v.z, yaw, 0.0F);
         g.setYHeadRot(yaw);
         g.setYBodyRot(yaw);
         l.addFreshEntity(g);
         return g;
      }
   }

   private static StaffEntity guardNear(ServerLevel l, Vec3 v) {
      StaffEntity best = null;
      double bd = (double)900.0F;

      for(StaffEntity e : l.getEntitiesOfClass(StaffEntity.class, (new AABB(v, v)).inflate((double)30.0F), (ex) -> ex.role() == 2)) {
         double d = e.distanceToSqr(v);
         if (d < bd) {
            bd = d;
            best = e;
         }
      }

      return best;
   }

   private static void tp(ServerPlayer p, Vec3 v, float yaw) {
      p.teleportTo(p.level().getServer().overworld(), v.x, v.y, v.z, Set.of(), yaw, 0.0F, true);
   }

   private static int sentence() {
      int a = Korol.config.sentenceSecMin;
      int b = Korol.config.sentenceSecMax;
      return 20 * (a + RNG.nextInt(Math.max(1, b - a + 1)));
   }

   private static boolean dev() {
      return Boolean.getBoolean("korol.devtest");
   }

   public static void begin(ServerPlayer p, Arrest.Case c) {
      ServerLevel l = p.level().getServer().overworld();
      ensure(l, p);
      int slot = freeSlot(c.site);
      if (slot < 0) {
         c.site = Sites.Kind.QUARRY;
         slot = Math.max(0, freeSlot(Sites.Kind.QUARRY));
      }

      c.slot = slot;
      ((UUID[])slots.computeIfAbsent(c.site, (k) -> new UUID[2]))[slot] = p.getUUID();
      c.left = sentence();
      c.done = 0;
      KState.PlayerRec rec = Korol.state.rec(p.getUUID().toString());
      switch (c.site.ordinal()) {
         case 0:
            ++rec.quarryVisits;
            c.norm = dev() ? 3 : Math.min(45, 15 + 5 * (rec.quarryVisits - 1));
            p.setGameMode(GameType.SURVIVAL);
            tp(p, atv((double)7.5F + (double)(slot * 5), (double)0.0F, (double)9.5F), 180.0F);
            giveToHand(p, govItem(Items.WOODEN_PICKAXE, "§6Казённая кирка"));
            Msg.title(p, "§6§lКАМЕНОЛОМНЯ", "§fНорма: " + c.norm + " блоков. Кирка казённая", 60);
            break;
         case 1:
            p.setGameMode(GameType.ADVENTURE);
            c.left = 20 * (25 + RNG.nextInt(11));
            tp(p, atv((double)CELLS[slot] + (double)1.5F, (double)0.0F, (double)5.0F), 0.0F);
            Msg.title(p, "§7§lТЮРЬМА", "§fСрок: " + c.left / 20 + " секунд", 60);
            Korol.later(80, () -> Msg.bar(p, "§7Соседи по камерам: свинья (неуплата налога) и курица (ложный донос)"));
            ensureCellmates(l);
            break;
         case 2:
            p.setGameMode(GameType.ADVENTURE);
            c.left = 20 * (25 + RNG.nextInt(11));
            tp(p, shameSpot(slot), 0.0F);
            shameSign(l, STOCKS[slot], c.reason);
            spawnCrowd(l, p, slot);
            Msg.title(p, "§4§lПЛОЩАДЬ ПОЗОРА", "§fГраждане пришли посмотреть на вас", 60);
            break;
         case 3:
            p.setGameMode(GameType.ADVENTURE);
            c.norm = dev() ? 30 : 280;
            tp(p, wheelSpot(slot), 0.0F);
            Msg.title(p, "§e§lКОЛЕСО", "§fЖмите вперёд — у Короля свет", 60);
            Korol.later(70, () -> Msg.bar(p, "§eЗажмите W, чтобы крутить колесо. Король смотрит телевизор"));
            break;
         case 4:
            p.setGameMode(GameType.SURVIVAL);
            c.norm = dev() ? 2 : 14;
            tp(p, potatoSpot(slot), 0.0F);
            Msg.title(p, "§6§lКАРТОШКА", "§fСобрать " + c.norm + " кустов", 60);
            Korol.later(70, () -> Msg.bar(p, "§6Вся собранная картошка уйдёт Королю"));
            break;
         case 5:
            p.setGameMode(GameType.ADVENTURE);
            tp(p, parkourStart(), 90.0F);
            Msg.title(p, "§c§lПАРКУР", "§fНад лавой. Добежать до золота", 60);
      }

      Msg.sound(p, SoundEvents.IRON_DOOR_CLOSE, 1.0F, 0.8F);
   }

   private static ItemStack govItem(Item item, String name) {
      ItemStack st = new ItemStack(item);
      st.set(DataComponents.CUSTOM_NAME, Component.literal(name));
      CompoundTag tag = new CompoundTag();
      tag.putBoolean("korol_gov", true);
      st.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
      return st;
   }

   private static Vec3 shameSpot(int slot) {
      return atv((double)STOCKS[slot] + (double)0.5F, (double)1.0F, (double)7.5F);
   }

   private static void giveToHand(ServerPlayer p, ItemStack st) {
      Inventory inv = p.getInventory();
      int sel = inv.getSelectedSlot();
      ItemStack old = inv.getItem(sel);
      if (!old.isEmpty() && !inv.add(old.copy())) {
         p.drop(old.copy(), false, Prediction.SERVER_ONLY);
      }

      inv.setItem(sel, st);
   }

   private static void ensureCellmates(ServerLevel l) {
      Vec3 pig = atv((double)CELLS[2] + (double)1.5F, (double)0.0F, (double)5.0F);
      Vec3 hen = atv((double)CELLS[3] + (double)1.5F, (double)0.0F, (double)5.0F);
      if (l.getEntitiesOfClass(Pig.class, (new AABB(pig, pig)).inflate((double)2.0F)).isEmpty()) {
         Mob m = (Mob)EntityTypes.PIG.create(l, EntitySpawnReason.EVENT);
         m.snapTo(pig.x, pig.y, pig.z, 0.0F, 0.0F);
         m.setCustomName(Component.literal("Заключённая Свинья"));
         m.setPersistenceRequired();
         l.addFreshEntity(m);
      }

      if (l.getEntitiesOfClass(Chicken.class, (new AABB(hen, hen)).inflate((double)2.0F)).isEmpty()) {
         Mob m = (Mob)EntityTypes.CHICKEN.create(l, EntitySpawnReason.EVENT);
         m.snapTo(hen.x, hen.y, hen.z, 0.0F, 0.0F);
         m.setCustomName(Component.literal("Бывшая доносчица"));
         m.setPersistenceRequired();
         l.addFreshEntity(m);
      }

   }

   private static void spawnCrowd(ServerLevel l, ServerPlayer p, int slot) {
      List<Entity> list = new ArrayList();
      int sx = STOCKS[slot];

      for(int i = 0; i < 4; ++i) {
         Villager v = (Villager)EntityTypes.VILLAGER.create(l, EntitySpawnReason.EVENT);
         double x = (double)sx - (double)2.5F + (double)i * 1.7 + (double)0.5F;
         double z = (double)13.5F + (double)(i % 2) * (double)2.5F;
         Vec3 at = atv(x, (double)0.0F, z);
         v.snapTo(at.x, at.y, at.z, 180.0F, 0.0F);
         v.setYHeadRot(180.0F);
         v.setYBodyRot(180.0F);
         v.setNoAi(true);
         v.setPermanentlyInvulnerable(true);
         v.addTag("korol_npc");
         v.setCustomName(Component.literal(CROWD_NAMES[RNG.nextInt(CROWD_NAMES.length)]));
         l.addFreshEntity(v);
         list.add(v);
      }

      crowds.put(p.getUUID(), list);
   }

   public static boolean serve(ServerPlayer p, Arrest.Case c) {
      ServerLevel l = p.level();
      --c.left;
      int sec = Math.max(0, c.left / 20);
      switch (c.site.ordinal()) {
         case 0:
            AABB zone = (new AABB(Vec3.atCenterOf(at(3, -7, 3)), Vec3.atCenterOf(at(16, 5, 16)))).inflate((double)1.0F);
            if (!zone.contains(p.position())) {
               Vec3 back = atv((double)7.5F + (double)(c.slot * 5), (double)0.0F, (double)9.5F);
               int y = l.getHeight(Types.MOTION_BLOCKING, Mth.floor(back.x), Mth.floor(back.z));
               tp(p, new Vec3(back.x, (double)Math.max(y, Korol.state.territory[1] - 6), back.z), p.getYRot());
               Msg.bar(p, "§cКуда? Норма не выполнена!");
            }

            if (c.t % 20 == 0) {
               Msg.bar(p, "§6Каменоломня: §f" + c.done + "/" + c.norm + " §7· осталось " + sec + " с");
            }

            if (c.t % 120 == 60) {
               StaffEntity g = guardNear(l, p.position());
               if (g != null) {
                  lookAt(g, p.position());
                  g.whip();
                  Msg.bar(p, "§6Надсмотрщик: §f" + Arrest.pick(QUARRY_LINES));
               }
            }

            if (c.done >= c.norm) {
               Msg.title(p, "§aНорма выполнена!", "§7Король доволен. Камень оставим себе", 40);
               return true;
            }

            if (c.left <= 0) {
               Msg.title(p, "§cНе выполнено", "§7Король устал ждать. Иди уже", 40);
               return true;
            }
            break;
         case 1:
            Vec3 spot = atv((double)CELLS[c.slot] + (double)1.5F, (double)0.0F, (double)5.0F);
            if (p.position().distanceToSqr(spot) > (double)9.0F) {
               tp(p, spot, p.getYRot());
            }

            if (c.t % 20 == 0) {
               Msg.bar(p, "§7Тюрьма: осталось §f" + sec + " с");
            }

            if (c.t == 240) {
               ItemStack meal = Decrees.ration(1);
               meal.set(DataComponents.CUSTOM_NAME, Component.literal("§fТюремный обед"));
               if (!p.getInventory().add(meal)) {
                  p.drop(meal, false, Prediction.SERVER_ONLY);
               }

               Msg.bar(p, "§fОбед! Сегодня в меню: сахар");
            }

            if (c.t % 160 == 80) {
               StaffEntity g = guardNear(l, p.position());
               if (g != null) {
                  lookAt(g, p.position());
               }

               Msg.bar(p, "§6Охранник: §f" + Arrest.pick(PRISON_LINES));
            }

            if (c.left <= 0) {
               return true;
            }
            break;
         case 2:
            Vec3 spot = shameSpot(c.slot);
            if (p.position().distanceToSqr(spot) > 0.15) {
               tp(p, spot, p.getYRot());
            }

            if (c.t % 20 == 0 && c.t % 60 != 0) {
               Msg.bar(p, "§4Позор: §fосталось " + sec + " с");
            }

            List<Entity> crowd = (List)crowds.get(p.getUUID());
            if (crowd != null && !crowd.isEmpty() && c.t % 14 == 0) {
               throwAt(l, (Entity)crowd.get(RNG.nextInt(crowd.size())), p);
            }

            if (crowd != null && !crowd.isEmpty() && c.t % 60 == 30) {
               Entity v = (Entity)crowd.get(RNG.nextInt(crowd.size()));
               String var10001 = v.getName().getString();
               Msg.bar(p, "§e" + var10001 + ": §f" + Arrest.pick(CROWD_LINES));
               l.playSound((Entity)null, v.getX(), v.getY(), v.getZ(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }

            if (c.left <= 0) {
               return true;
            }
            break;
         case 3:
            Vec3 spot = wheelSpot(c.slot);
            if (p.position().distanceToSqr(spot) > (double)1.0F) {
               tp(p, spot, p.getYRot());
            }

            Input in = p.getLastClientInput();
            boolean run = in.forward() || in.backward();
            if (run) {
               ++c.done;
               if (c.done % 3 == 0) {
                  paintWheel(l, c.slot, c.done / 3);
               }

               if (c.t % 8 == 0) {
                  l.playSound((Entity)null, spot.x, spot.y, spot.z, SoundEvents.WOOD_STEP, SoundSource.BLOCKS, 0.8F, 0.7F + RNG.nextFloat() * 0.3F);
               }
            }

            setLamp(l, c.slot, run);
            if (c.t % 10 == 0) {
               int pct = Math.min(100, c.done * 100 / Math.max(1, c.norm));
               Msg.bar(p, (run ? "§a" : "§c") + "Колесо: " + pct + "% §7· " + (run ? "Король смотрит телевизор" : "СВЕТ ПОГАС! Король недоволен! Жми W!"));
            }

            if (c.t % 140 == 70) {
               StaffEntity g = guardNear(l, p.position());
               if (g != null) {
                  lookAt(g, p.position());
                  if (!run) {
                     g.whip();
                  }
               }
            }

            if (c.done >= c.norm) {
               Msg.title(p, "§aГотово!", "§7Король досмотрел сериал", 40);
               return true;
            }

            if (c.left <= 0) {
               return true;
            }
            break;
         case 4:
            AABB zone = (new AABB(Vec3.atCenterOf(at(2, -2, 22)), Vec3.atCenterOf(at(17, 4, 33)))).inflate((double)0.5F);
            if (!zone.contains(p.position())) {
               tp(p, potatoSpot(c.slot), p.getYRot());
               Msg.bar(p, "§cКартошка сама себя не соберёт!");
            }

            if (c.t % 20 == 0) {
               Msg.bar(p, "§6Картошка: §f" + c.done + "/" + c.norm + " §7· осталось " + sec + " с");
            }

            if (c.t % 200 == 100) {
               StaffEntity g = guardNear(l, p.position());
               if (g != null) {
                  lookAt(g, p.position());
                  g.whip();
                  Msg.bar(p, "§6Надсмотрщик: §f" + Arrest.pick(POTATO_LINES));
               }
            }

            if (c.done >= c.norm) {
               Msg.title(p, "§aУрожай собран!", "§7Весь — в пользу Короля", 40);
               return true;
            }

            if (c.left <= 0) {
               return true;
            }
            break;
         case 5:
            p.clearFire();
            AABB zone = new AABB(Vec3.atCenterOf(at(45, -3, 22)), Vec3.atCenterOf(at(62, 6, 37)));
            if (p.getY() < (double)Korol.state.territory[1] - (double)0.5F || !zone.contains(p.position())) {
               tp(p, parkourStart(), 90.0F);
               ++c.done;
               Msg.title(p, "§cЗа шкирку!", "§fПадать запрещено указом. Попытка " + (c.done + 1), 30);
               Msg.sound(p, KSounds.WHIP, 1.0F, 1.0F);
            }

            if (c.t % 20 == 0) {
               Msg.bar(p, "§cПаркур: §fдобегите до золота §7· осталось " + sec + " с");
            }

            if (p.onGround() && l.getBlockState(p.blockPosition().below()).is(Blocks.GOLD_BLOCK)) {
               Msg.title(p, "§aПройдено!", "§7Король аплодирует. Одной рукой", 40);
               return true;
            }

            if (c.left <= 0) {
               Msg.title(p, "§cВремя вышло", "§7Король заскучал и ушёл", 40);
               return true;
            }
      }

      return false;
   }

   private static void throwAt(ServerLevel l, Entity from, ServerPlayer p) {
      if (from instanceof Villager v) {
         boolean egg = RNG.nextInt(3) == 0;
         Projectile pr = (Projectile)(egg ? new ThrownEgg(l, v, new ItemStack(Items.EGG)) : new Snowball(l, v, new ItemStack(Items.SNOWBALL)));
         double dx = p.getX() - v.getX();
         double dy = p.getEyeY() - 0.3 - v.getEyeY();
         double dz = p.getZ() - v.getZ();
         double dist = Math.sqrt(dx * dx + dz * dz);
         pr.shoot(dx, dy + dist * 0.18, dz, 1.1F, 3.0F);
         l.addFreshEntity(pr);
         v.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
         l.playSound((Entity)null, v.getX(), v.getY(), v.getZ(), egg ? SoundEvents.EGG_THROW : SoundEvents.SNOWBALL_THROW, SoundSource.NEUTRAL, 0.6F, 1.0F);
      }
   }

   public static void finish(ServerPlayer p, Arrest.Case c) {
      UUID[] s = (UUID[])slots.get(c.site);
      if (s != null && c.slot < s.length && p.getUUID().equals(s[c.slot])) {
         s[c.slot] = null;
      }

      ServerLevel l = p.level().getServer().overworld();
      Inventory inv = p.getInventory();

      for(int i = 0; i < inv.getContainerSize(); ++i) {
         CustomData cd = (CustomData)inv.getItem(i).get(DataComponents.CUSTOM_DATA);
         if (cd != null && cd.copyTag().contains("korol_gov")) {
            inv.setItem(i, ItemStack.EMPTY);
         }
      }

      switch (c.site.ordinal()) {
         case 0:
            if (!anyone(Sites.Kind.QUARRY)) {
               refillQuarry(l);
            }
         case 1:
         default:
            break;
         case 2:
            List<Entity> crowd = (List)crowds.remove(p.getUUID());
            if (crowd != null) {
               for(Entity e : crowd) {
                  e.discard();
               }
            }

            shameSign(l, STOCKS[c.slot], "(свободно)");

            for(Entity e : l.getEntitiesOfClass(Chicken.class, new AABB(Vec3.atCenterOf(at(44, -1, 0)), Vec3.atCenterOf(at(63, 6, 22))), (ch) -> ch.isBaby())) {
               e.discard();
            }
            break;
         case 3:
            setLamp(l, c.slot, false);
            break;
         case 4:
            int n = Decrees2.count(p, Items.POTATO) + Decrees2.count(p, Items.POISONOUS_POTATO);
            Decrees2.take(p, Items.POTATO, 9999);
            Decrees2.take(p, Items.POISONOUS_POTATO, 9999);
            if (n > 0) {
               Korol.later(50, () -> Msg.bar(p, "§6Сдано картошки в пользу Короля: " + n));
            }

            if (!anyone(Sites.Kind.POTATO)) {
               replant(l);
            }
      }

   }

   private static boolean anyone(Kind k) {
      UUID[] s = (UUID[])slots.get(k);
      if (s == null) {
         return false;
      } else {
         for(UUID u : s) {
            if (u != null) {
               return true;
            }
         }

         return false;
      }
   }

   public static void onBreak(ServerPlayer p, BlockPos pos, BlockState st) {
      Arrest.Case c = Arrest.get(p);
      if (c != null && c.stage == Arrest.Stage.SERVING) {
         if (c.site == Sites.Kind.POTATO) {
            if (st.is(Blocks.POTATOES)) {
               ++c.done;
               if (c.done < c.norm) {
                  Msg.bar(p, "§6Картошка: §f" + c.done + "/" + c.norm);
               }
            }

         } else if (c.site == Sites.Kind.QUARRY) {
            BlockPos a = at(4, -6, 4);
            BlockPos b = at(15, -1, 15);
            if (pos.getX() >= a.getX() && pos.getX() <= b.getX() && pos.getZ() >= a.getZ() && pos.getZ() <= b.getZ() && pos.getY() >= a.getY() && pos.getY() <= b.getY()) {
               ++c.done;
               if (c.done < c.norm) {
                  Msg.bar(p, "§6Каменоломня: §f" + c.done + "/" + c.norm);
               }

               Korol.later(1, () -> {
                  for(ItemEntity it : p.level().getEntitiesOfClass(ItemEntity.class, (new AABB(pos)).inflate((double)1.5F), (e) -> e.tickCount < 10)) {
                     it.discard();
                  }

               });
            }

         }
      }
   }

   private static void lookAt(Mob m, Vec3 at) {
      double dx = at.x - m.getX();
      double dz = at.z - m.getZ();
      float yaw = (float)(Mth.atan2(dz, dx) * (double)(180F / (float)Math.PI)) - 90.0F;
      m.setYRot(yaw);
      m.setYHeadRot(yaw);
      m.setYBodyRot(yaw);
   }

   public static void tick(MinecraftServer s) {
      if (preparing && s.getTickCount() % 10 == 0) {
         ServerLevel l = s.overworld();

         for(int[] c : forcedChunks) {
            if (!l.getChunkSource().hasChunk(c[0], c[1])) {
               return;
            }
         }

         finishBuild(l);
      }
   }

   public static void reset() {
      preparing = false;
      forcedChunks.clear();
      slots.clear();
      crowds.clear();
   }

   public static enum Kind {
      QUARRY("Каменоломня"),
      PRISON("Тюрьма"),
      SHAME("Площадь позора"),
      WHEEL("Колесо"),
      POTATO("Картофельное поле"),
      PARKOUR("Паркур над лавой");

      public final String title;

      private Kind(String t) {
         this.title = t;
      }

      // $FF: synthetic method
      private static Kind[] $values() {
         return new Kind[]{QUARRY, PRISON, SHAME, WHEEL, POTATO, PARKOUR};
      }
   }
}
