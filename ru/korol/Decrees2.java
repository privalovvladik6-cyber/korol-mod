package ru.korol;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;

public final class Decrees2 {
   private static final RandomSource RNG = RandomSource.create();

   private static boolean active(String id) {
      return Korol.state.isActive(id);
   }

   static void register() {
      Decrees.add(new Decree("backwards", "Ходить задом", "Отныне все ходят только задом наперёд. Так делает Король, когда уходит от ответственности") {
         final Map<UUID, Vec3> prev = new HashMap();
         final Map<UUID, Integer> fwd = new HashMap();

         public void forget(ServerPlayer p) {
            this.prev.remove(p.getUUID());
            this.fwd.remove(p.getUUID());
         }

         public void start(MinecraftServer s) {
            for(ServerPlayer p : s.getPlayerList().getPlayers()) {
               Korol.later(60, () -> Msg.bar(p, "§eПодсказка: зажмите S"));
            }

         }

         public void tick(ServerPlayer p, long t) {
            Vec3 now = p.position();
            Vec3 was = (Vec3)this.prev.put(p.getUUID(), now);
            if (was != null && !p.isPassenger() && !p.getAbilities().flying) {
               Vec3 d = now.subtract(was).multiply((double)1.0F, (double)0.0F, (double)1.0F);
               int f = (Integer)this.fwd.getOrDefault(p.getUUID(), 0);
               if (d.length() > 0.08) {
                  Vec3 look = p.getLookAngle().multiply((double)1.0F, (double)0.0F, (double)1.0F).normalize();
                  f = d.normalize().dot(look) > (double)0.5F ? f + 1 : Math.max(0, f - 2);
               } else {
                  f = Math.max(0, f - 1);
               }

               this.fwd.put(p.getUUID(), f);
               if (f == 25) {
                  Msg.bar(p, "§cЭй! Задом, задом!");
               }

               if (f == 60) {
                  this.fwd.put(p.getUUID(), 0);
                  Law.violate(p, "Ходьба лицом вперёд");
               }

            }
         }
      });
      Decrees.add(new Decree("no_torches", "Факелы запрещены", "Король отменил темноту. Факелы больше не нужны и запрещены") {
         boolean isLight(ItemStack s) {
            String id = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
            return id.contains("torch") || id.contains("lantern");
         }

         public boolean onUseBlock(ServerPlayer p, ItemStack held, BlockHitResult hit) {
            if (!this.isLight(held)) {
               return false;
            } else {
               Law.violate(p, "Попытка зажечь свет при отменённой темноте");
               return true;
            }
         }

         public void tick(ServerPlayer p, long t) {
            if (t % 40L == 0L) {
               Inventory inv = p.getInventory();
               int n = 0;

               for(int i = 0; i < inv.getContainerSize(); ++i) {
                  if (this.isLight(inv.getItem(i))) {
                     n += inv.getItem(i).getCount();
                     inv.setItem(i, ItemStack.EMPTY);
                  }
               }

               if (n > 0) {
                  Msg.bar(p, "§6Изъято факелов: " + n + ". Темноты нет — Король сказал");
               }

            }
         }
      });
      Decrees.add(new Decree("no_roofs", "Крыши запрещены", "Крыши запрещены: Король должен видеть каждого гражданина. Под землёй — тоже крыша") {
         final Map<UUID, Integer> under = new HashMap();

         public void forget(ServerPlayer p) {
            this.under.remove(p.getUUID());
         }

         public void tick(ServerPlayer p, long t) {
            if (t % 10L == 0L) {
               boolean roof = !p.level().canSeeSky(BlockPos.containing(p.getEyePosition()).above());
               int u = roof ? (Integer)this.under.getOrDefault(p.getUUID(), 0) + 10 : 0;
               this.under.put(p.getUUID(), u);
               if (u == 100) {
                  Msg.bar(p, "§cВы под крышей! Срочно на улицу, Король вас не видит");
               }

               if (u >= 300) {
                  this.under.put(p.getUUID(), 0);
                  Law.violate(p, "Нахождение под крышей");
               }

            }
         }
      });
      Decrees.add(new Decree("no_dig", "Землю не копать", "Вся земля национализирована и принадлежит Королю. Копать землю запрещено") {
         public void onBreak(ServerPlayer p, BlockPos pos, BlockState st) {
            if (st.is(BlockTags.DIRT) || st.is(BlockTags.SAND) || st.is(Blocks.GRAVEL) || st.is(Blocks.CLAY) || st.is(Blocks.FARMLAND) || st.is(Blocks.DIRT_PATH)) {
               Law.violate(p, "Порча королевской земли");
            }

         }
      });
      Decrees.add(new Decree("diamonds", "Алмазы — Королю", "Все алмазы сдаются государству. Взамен каждый получает почётный орден") {
         public void tick(ServerPlayer p, long t) {
            if (t % 20L == 0L) {
               Inventory inv = p.getInventory();
               int n = 0;

               for(int i = 0; i < inv.getContainerSize(); ++i) {
                  ItemStack st = inv.getItem(i);
                  if (st.is(Items.DIAMOND)) {
                     n += st.getCount();
                  } else {
                     if (!st.is(Items.DIAMOND_BLOCK)) {
                        continue;
                     }

                     n += st.getCount() * 9;
                  }

                  inv.setItem(i, ItemStack.EMPTY);
               }

               if (n != 0) {
                  ItemStack order = new ItemStack(Items.GOLD_NUGGET, Math.min(64, n));
                  order.set(DataComponents.CUSTOM_NAME, Component.literal("§6Орден «За сданный алмаз»"));
                  if (!inv.add(order)) {
                     p.drop(order, false, Prediction.SERVER_ONLY);
                  }

                  Msg.title(p, "§6Поздравляем!", "§fВы награждены орденом. Алмазы — Королю", 50);
                  Msg.sound(p, SoundEvents.PLAYER_LEVELUP, 1.0F, 1.2F);
               }
            }
         }
      });
      Decrees.add(new Decree("five_year", "Пятилетка", "Пятилетка за пять минут! Каждый гражданин сдаёт Королю 64 булыжника") {
         public void start(MinecraftServer s) {
            Korol.later(4500, () -> {
               if (Decrees2.active("five_year")) {
                  for(ServerPlayer p : s.getPlayerList().getPlayers()) {
                     if (!Arrest.busy(p)) {
                        int have = Decrees2.count(p, Items.COBBLESTONE);
                        if (have >= 64) {
                           Decrees2.take(p, Items.COBBLESTONE, 64);
                           Msg.title(p, "§aПлан выполнен!", "§fПремия: один сахар", 50);
                           if (!p.getInventory().add(Decrees.ration(1))) {
                              p.drop(Decrees.ration(1), false, Prediction.SERVER_ONLY);
                           }
                        } else {
                           Law.violate(p, "Срыв пятилетки (" + have + " из 64)");
                        }
                     }
                  }

               }
            });
         }

         public void tick(ServerPlayer p, long t) {
            if (t % 200L == 0L) {
               Msg.bar(p, "§6Пятилетка: §f" + Math.min(64, Decrees2.count(p, Items.COBBLESTONE)) + "/64 булыжника");
            }

         }
      });
      Decrees.add(new Decree("trees", "Деревья — Королю", "Деревья — собственность Короля. За каждое срубленное бревно посадить два саженца") {
         final Map<UUID, int[]> debt = new HashMap();

         public void start(MinecraftServer s) {
            this.debt.clear();
         }

         public void onBreak(ServerPlayer p, BlockPos pos, BlockState st) {
            if (st.is(BlockTags.LOGS)) {
               int[] d = (int[])this.debt.computeIfAbsent(p.getUUID(), (k) -> new int[]{0, 0});
               if (d[0] == 0) {
                  d[1] = p.level().getServer().getTickCount();
               }

               d[0] += 2;
               Msg.bar(p, "§6Долг перед Королём: §f" + d[0] + " саженцев §7(у вас минута)");
            }
         }

         public boolean onUseBlock(ServerPlayer p, ItemStack held, BlockHitResult hit) {
            if (!held.is(ItemTags.SAPLINGS)) {
               return false;
            } else {
               int[] d = (int[])this.debt.get(p.getUUID());
               if (d != null && d[0] > 0) {
                  Korol.later(1, () -> {
                     d[0] = Math.max(0, d[0] - 1);
                     Msg.bar(p, d[0] == 0 ? "§aДолг перед Королём погашен" : "§6Осталось посадить: §f" + d[0]);
                  });
               }

               return false;
            }
         }

         public void tick(ServerPlayer p, long t) {
            int[] d = (int[])this.debt.get(p.getUUID());
            if (d != null && d[0] > 0 && t % 20L == 0L) {
               if (t - (long)d[1] > 1200L) {
                  d[0] = 0;
                  Law.violate(p, "Не посадил саженцы за срубленные деревья");
               }

            }
         }
      });
      Decrees.add(new Decree("height", "Не выше Короля", "Никто и ничто не может быть выше Короля. Всё, что выше четырёх блоков, будет снесено") {
         public void start(MinecraftServer s) {
            for(ServerPlayer p : s.getPlayerList().getPlayers()) {
               if (!Arrest.busy(p)) {
                  Decrees2.cut(p.level(), p.blockPosition(), 18);
               }
            }

         }

         public void tick(ServerPlayer p, long t) {
            if (t % 200L == 100L) {
               Decrees2.cut(p.level(), p.blockPosition(), 18);
            }

         }
      });
      Decrees.add(new Decree("joy", "Обязательная радость", "Обязательная радость! Стоять на месте и грустить запрещено. Двигайтесь!") {
         final Map<UUID, Vec3> prev = new HashMap();
         final Map<UUID, Integer> still = new HashMap();

         public void forget(ServerPlayer p) {
            this.prev.remove(p.getUUID());
            this.still.remove(p.getUUID());
         }

         public void tick(ServerPlayer p, long t) {
            Vec3 now = p.position();
            Vec3 was = (Vec3)this.prev.put(p.getUUID(), now);
            if (was != null && !p.isSleeping()) {
               boolean moving = now.distanceToSqr(was) > 4.0E-4 || p.isPassenger();
               int s = moving ? 0 : (Integer)this.still.getOrDefault(p.getUUID(), 0) + 1;
               this.still.put(p.getUUID(), s);
               if (s == 60) {
                  Msg.bar(p, "§eПочему не радуемся? Двигайтесь!");
               }

               if (s == 160) {
                  this.still.put(p.getUUID(), 0);
                  Law.violate(p, "Недостаточная радость");
               }

            }
         }
      });
      Decrees.add(new Decree("no_hugs", "Обниматься нельзя", "Объятия запрещены. Граждане держатся друг от друга не ближе трёх блоков") {
         final Map<UUID, Integer> close = new HashMap();

         public void forget(ServerPlayer p) {
            this.close.remove(p.getUUID());
         }

         public void tick(ServerPlayer p, long t) {
            boolean near = false;

            for(ServerPlayer o : p.level().players()) {
               if (o != p && !o.isSpectator() && o.distanceTo(p) < 3.0F && !Arrest.busy(o)) {
                  near = true;
               }
            }

            int c = near ? (Integer)this.close.getOrDefault(p.getUUID(), 0) + 1 : 0;
            this.close.put(p.getUUID(), c);
            if (c == 15) {
               Msg.bar(p, "§cСлишком близко! Это похоже на объятия");
            }

            if (c == 50) {
               this.close.put(p.getUUID(), 0);
               Law.violate(p, "Подозрение в объятиях");
            }

         }
      });
      Decrees.add(new Decree("weak", "Не сильнее Короля", "Никто не должен быть сильнее Короля. У всех граждан теперь по шесть сердечек") {
         public void tick(ServerPlayer p, long t) {
            if (t % 20L == 0L) {
               AttributeInstance a = p.getAttribute(Attributes.MAX_HEALTH);
               if (a != null && !a.hasModifier(Korol.id("weak"))) {
                  a.addTransientModifier(new AttributeModifier(Korol.id("weak"), (double)-8.0F, Operation.ADD_VALUE));
                  if (p.getHealth() > p.getMaxHealth()) {
                     p.setHealth(p.getMaxHealth());
                  }
               }

            }
         }

         public void end(MinecraftServer s) {
            for(ServerPlayer p : s.getPlayerList().getPlayers()) {
               AttributeInstance a = p.getAttribute(Attributes.MAX_HEALTH);
               if (a != null) {
                  a.removeModifier(Korol.id("weak"));
               }
            }

         }
      });
      Decrees.add(new Decree("no_medicine", "Медицина отменена", "Король отменил медицину. Здоровье само больше не восстанавливается. Не болейте") {
         public void start(MinecraftServer s) {
            Decrees2.cmd(s, "gamerule natural_health_regeneration false");
         }

         public void end(MinecraftServer s) {
            Decrees2.cmd(s, "gamerule natural_health_regeneration true");
         }
      });
      Decrees.add(new Decree("no_water", "Купаться нельзя", "Учёные Короля доказали: вода опасна для здоровья. Купаться запрещено") {
         final Map<UUID, Integer> wet = new HashMap();

         public void forget(ServerPlayer p) {
            this.wet.remove(p.getUUID());
         }

         public void tick(ServerPlayer p, long t) {
            int w = p.isInWater() ? (Integer)this.wet.getOrDefault(p.getUUID(), 0) + 1 : 0;
            this.wet.put(p.getUUID(), w);
            if (w == 20) {
               Msg.bar(p, "§cВылезайте из воды! Это опасно (для вас)");
            }

            if (w == 70) {
               this.wet.put(p.getUUID(), 0);
               Law.violate(p, "Незаконное купание");
            }

         }
      });
      Decrees.add(new Kiosk());
      Decrees.add(new Census());
      Decrees3.register();
      Decrees4.register();
      Decrees5.register();
      Decrees.add(new Decree("mail", "Королевская почта", "Все выигрыши Апгрейда теперь доставляет Королевская почта. Быстро и надёжно (нет)"));
   }

   static void cmd(MinecraftServer s, String c) {
      s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), c);
   }

   static int count(ServerPlayer p, Item item) {
      int n = 0;
      Inventory inv = p.getInventory();

      for(int i = 0; i < inv.getContainerSize(); ++i) {
         if (inv.getItem(i).is(item)) {
            n += inv.getItem(i).getCount();
         }
      }

      return n;
   }

   static void take(ServerPlayer p, Item item, int n) {
      Inventory inv = p.getInventory();

      for(int i = 0; i < inv.getContainerSize() && n > 0; ++i) {
         ItemStack st = inv.getItem(i);
         if (st.is(item)) {
            int k = Math.min(n, st.getCount());
            st.shrink(k);
            n -= k;
         }
      }

   }

   private static boolean natural(BlockState s) {
      return s.is(BlockTags.DIRT) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.SAND) || s.is(Blocks.GRAVEL) || s.is(BlockTags.SNOW) || s.is(BlockTags.ICE) || s.is(Blocks.WATER) || s.is(Blocks.LAVA) || s.is(BlockTags.TERRACOTTA) || s.is(Blocks.COAL_ORE) || s.is(BlockTags.IRON_ORES) || s.is(Blocks.CLAY) || s.is(Blocks.SANDSTONE) || s.is(Blocks.BEDROCK);
   }

   private static boolean ignore(BlockState s) {
      return s.isAir() || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.is(BlockTags.REPLACEABLE) || s.is(BlockTags.FLOWERS) || !s.getFluidState().isEmpty();
   }

   static void cut(ServerLevel l, BlockPos c, int r) {
      int removed = 0;
      BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

      for(int x = c.getX() - r; x <= c.getX() + r; ++x) {
         for(int z = c.getZ() - r; z <= c.getZ() + r; ++z) {
            int top = l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
            int ground = Integer.MIN_VALUE;

            for(int y = top; y > top - 40 && y > l.getMinY(); --y) {
               BlockState s = l.getBlockState(m.set(x, y, z));
               if (natural(s)) {
                  ground = y;
                  break;
               }
            }

            if (ground != Integer.MIN_VALUE && top - ground > 4) {
               for(int y = ground + 5; y <= top; ++y) {
                  BlockState s = l.getBlockState(m.set(x, y, z));
                  if (!ignore(s) && !natural(s) && !KingWorld.isProtected(m)) {
                     if (removed % 6 == 0) {
                        l.destroyBlock(m.immutable(), false);
                     } else {
                        l.setBlock(m, Blocks.AIR.defaultBlockState(), 3);
                     }

                     ++removed;
                  }
               }
            }
         }
      }

      if (removed > 0) {
         for(ServerPlayer p : l.players()) {
            if (p.blockPosition().closerThan(c, (double)(r + 16))) {
               Msg.bar(p, "§6Снесено блоков выше Короля: " + removed);
            }
         }

         Korol.LOG.info("[Король] снесено выше 4 блоков: {}", removed);
      }

   }

   static final class Kiosk extends Decree {
      private final List<Saved> saved = new ArrayList();
      private final List<UUID> vendors = new ArrayList();
      private final List<BlockPos> centers = new ArrayList();
      private static final String[][] MENU = new String[][]{{"sugar", "Паёк: сахар", "2"}, {"mushroom_stew", "Суп «Вода с намёком»", "2"}, {"rotten_flesh", "Колбаса «Народная»", "3"}, {"dried_kelp", "Королевские чипсы", "1"}, {"poisonous_potato", "Картошка (одна на семью)", "2"}, {"bread", "Хлеб позавчерашний", "4"}};
      private static final String[] VENDOR = new String[]{"Приятного аппетита. Жалобы — Королю", "Сегодня в меню: что дали", "Следующий!", "Добавки нет и не будет", "Это деликатес. Наверное", "Король ест то же самое. Почти"};

      Kiosk() {
         super("kiosk", "Еда по талонам", "Продовольственная программа: вся еда — государству. Питание — по талонам в киоске");
      }

      static ItemStack coupon(int n) {
         ItemStack st = new ItemStack(Items.PAPER, n);
         st.set(DataComponents.CUSTOM_NAME, Component.literal("§eТалон на питание"));
         CompoundTag tag = new CompoundTag();
         tag.putBoolean("korol_coupon", true);
         st.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
         return st;
      }

      static boolean isCoupon(ItemStack s) {
         CustomData cd = (CustomData)s.get(DataComponents.CUSTOM_DATA);
         return cd != null && cd.copyTag().contains("korol_coupon");
      }

      public void start(MinecraftServer s) {
         for(ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (!Arrest.busy(p) && p.level() == s.overworld()) {
               boolean near = false;

               for(BlockPos c : this.centers) {
                  if (c.closerThan(p.blockPosition(), (double)40.0F)) {
                     near = true;
                  }
               }

               if (!near) {
                  this.build(p);
               }

               this.give(p, 2);
            }
         }

      }

      private void give(ServerPlayer p, int n) {
         if (!p.getInventory().add(coupon(n))) {
            p.drop(coupon(n), false, Prediction.SERVER_ONLY);
         }

         Msg.bar(p, "§eВам выданы талоны на питание: " + n + " шт. Киоск — рядом");
      }

      private void set(ServerLevel l, BlockPos p, BlockState st) {
         this.saved.add(new Saved(p.immutable(), l.getBlockState(p)));
         l.setBlock(p, st, 3);
      }

      private void build(ServerPlayer p) {
         ServerLevel l = p.level();
         Vec3 f = p.getLookAngle().multiply((double)1.0F, (double)0.0F, (double)1.0F).normalize();
         int cx = Mth.floor(p.getX() + f.x * (double)7.0F);
         int cz = Mth.floor(p.getZ() + f.z * (double)7.0F);
         int y = l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, cx, cz);
         BlockPos c = new BlockPos(cx, y, cz);
         this.centers.add(c);
         Direction face = Direction.getApproximateNearest(-f.x, (double)0.0F, -f.z);
         Direction side = face.getClockWise();

         for(int dx = -1; dx <= 1; ++dx) {
            for(int dz = -1; dz <= 1; ++dz) {
               BlockPos b = c.offset(dx, -1, dz);
               this.set(l, b, Blocks.SMOOTH_STONE.defaultBlockState());

               for(int dy = 0; dy <= 3; ++dy) {
                  this.set(l, c.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
               }
            }
         }

         for(int sx : new int[]{-1, 1}) {
            for(int sz : new int[]{-1, 1}) {
               BlockPos post = c.offset(sx, 0, sz);
               this.set(l, post, Blocks.OAK_FENCE.defaultBlockState());
               this.set(l, post.above(), Blocks.OAK_FENCE.defaultBlockState());
            }
         }

         for(int dx = -1; dx <= 1; ++dx) {
            for(int dz = -1; dz <= 1; ++dz) {
               this.set(l, c.offset(dx, 2, dz), (dx + dz & 1) == 0 ? ((Block)Blocks.WOOL.yellow()).defaultBlockState() : ((Block)Blocks.WOOL.white()).defaultBlockState());
            }
         }

         BlockPos counter = c.relative(face);
         this.set(l, counter, Blocks.BARREL.defaultBlockState());
         BlockPos sign = counter.relative(face);
         if (l.getBlockState(sign).canBeReplaced()) {
            this.set(l, c.relative(face).above(2).relative(face), (BlockState)Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, face));
            Sites.text(l, c.relative(face).above(2).relative(face), "КИОСК", "«Сытый гражданин»", "Талоны — да", "Жалобы — нет");
         }

         Villager v = (Villager)EntityTypes.VILLAGER.create(l, EntitySpawnReason.EVENT);
         float yaw = face.toYRot();
         v.snapTo((double)c.getX() + (double)0.5F, (double)c.getY(), (double)c.getZ() + (double)0.5F, yaw, 0.0F);
         v.setYHeadRot(yaw);
         v.setYBodyRot(yaw);
         v.setNoAi(true);
         v.setPermanentlyInvulnerable(true);
         v.setCustomName(Component.literal("§eПродавец пайков"));
         v.setCustomNameVisible(true);
         v.addTag("korol_npc");
         l.addFreshEntity(v);
         this.vendors.add(v.getUUID());
         l.playSound((Entity)null, c, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.0F, 1.2F);
         Korol.LOG.info("[Король] киоск у {}", c.toShortString());
      }

      public void tick(ServerPlayer p, long t) {
         if (t % 20L == 0L) {
            Decrees.confiscateFood(p, "Талоны — в киоске");
         }

         if (t % 1200L == 600L) {
            this.give(p, 1);
         }

      }

      public boolean onUseEntity(ServerPlayer p, Entity e) {
         if (!this.vendors.contains(e.getUUID())) {
            return false;
         } else {
            ItemStack held = p.getMainHandItem();
            if (!isCoupon(held)) {
               Msg.bar(p, "§eПродавец: §fБез талона не положено!");
               e.level().playSound((Entity)null, e.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.0F, 1.0F);
               return true;
            } else {
               held.shrink(1);
               String[] m = MENU[Decrees2.RNG.nextInt(MENU.length)];
               Item item = (Item)BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(m[0]));
               ItemStack food = Decrees.govFood(item, 1, m[1], Integer.parseInt(m[2]));
               if (!p.getInventory().add(food)) {
                  p.drop(food, false, Prediction.SERVER_ONLY);
               }

               String var10001 = VENDOR[Decrees2.RNG.nextInt(VENDOR.length)];
               Msg.bar(p, "§eПродавец: §f" + var10001 + " §7(" + m[1] + ")");
               e.level().playSound((Entity)null, e.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 1.0F, 1.0F);
               return true;
            }
         }
      }

      public void end(MinecraftServer s) {
         ServerLevel l = s.overworld();

         for(UUID u : this.vendors) {
            Entity e = l.getEntity(u);
            if (e != null) {
               e.discard();
            }
         }

         this.vendors.clear();

         for(int i = this.saved.size() - 1; i >= 0; --i) {
            Saved sv = (Saved)this.saved.get(i);
            if (l.isLoaded(sv.pos)) {
               l.setBlock(sv.pos, sv.state, 3);
            }
         }

         this.saved.clear();
         this.centers.clear();
      }

      private static record Saved(BlockPos pos, BlockState state) {
      }
   }

   public static final class Census extends Decree {
      static final Map<UUID, Long> zero = new HashMap();
      private final List<UUID> scribes = new ArrayList();

      Census() {
         super("census", "Перепись", "Перепись населения! Через минуту писарь обойдёт все дома. Будьте у своей кровати");
      }

      public static boolean isZero(Player p) {
         Long u = (Long)zero.get(p.getUUID());
         return u != null && Korol.server != null && (long)Korol.server.getTickCount() < u;
      }

      public void start(MinecraftServer s) {
         Korol.later(1000, () -> {
            if (Decrees2.active("census")) {
               for(ServerPlayer p : s.getPlayerList().getPlayers()) {
                  Msg.bar(p, "§eПисарь уже идёт! 10 секунд до переписи");
               }
            }

         });
         Korol.later(1200, () -> {
            if (Decrees2.active("census")) {
               for(ServerPlayer p : s.getPlayerList().getPlayers()) {
                  this.visit(p);
               }
            }

         });
      }

      private static BlockPos home(ServerPlayer p) {
         ServerPlayer.RespawnConfig rc = p.getRespawnConfig();
         if (rc != null && rc.respawnData() != null) {
            GlobalPos gp = rc.respawnData().globalPos();
            return gp.dimension() != p.level().dimension() ? null : gp.pos();
         } else {
            return null;
         }
      }

      private void visit(ServerPlayer p) {
         if (!Arrest.busy(p)) {
            ServerLevel l = p.level();
            BlockPos home = home(p);
            boolean atHome = home != null && home.closerThan(p.blockPosition(), (double)10.0F);
            Vec3 at = atHome ? p.position().add(p.getLookAngle().multiply((double)1.0F, (double)0.0F, (double)1.0F).normalize().scale((double)2.0F)) : (home != null ? Vec3.atBottomCenterOf(home).add((double)1.0F, (double)0.0F, (double)0.0F) : null);
            if (at != null) {
               StaffEntity sc = ((StaffEntity)Korol.STAFF.create(l, EntitySpawnReason.EVENT)).role(3);
               double y = (double)l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z));
               if (atHome) {
                  y = p.getY();
               }

               sc.snapTo(at.x, y, at.z, 0.0F, 0.0F);
               double dx = p.getX() - at.x;
               double dz = p.getZ() - at.z;
               float yaw = (float)(Mth.atan2(dz, dx) * (double)(180F / (float)Math.PI)) - 90.0F;
               sc.setYRot(yaw);
               sc.setYHeadRot(yaw);
               sc.setYBodyRot(yaw);
               l.addFreshEntity(sc);
               this.scribes.add(sc.getUUID());
               l.sendParticles(ParticleTypes.POOF, at.x, y + (double)1.0F, at.z, 15, 0.3, (double)0.5F, 0.3, 0.02);
               UUID id = sc.getUUID();
               Korol.later(160, () -> {
                  Entity e = l.getEntity(id);
                  if (e != null) {
                     l.sendParticles(ParticleTypes.POOF, e.getX(), e.getY() + (double)1.0F, e.getZ(), 15, 0.3, (double)0.5F, 0.3, 0.02);
                     e.discard();
                  }

                  this.scribes.remove(id);
               });
            }

            if (atHome) {
               int n = 1000 + Decrees2.RNG.nextInt(9000);
               Msg.title(p, "§aВы переписаны", "§fГражданин №" + n + ". Спасибо за честность", 50);
               Msg.bar(p, "§ePисарь: §fВсё записал. Ваш номер — " + n + ". Не теряйте");
               Msg.sound(p, SoundEvents.BOOK_PAGE_TURN, 1.0F, 1.0F);
            } else {
               zero.put(p.getUUID(), (long)p.level().getServer().getTickCount() + 2400L);
               setTeam(p, true);
               Msg.title(p, "§cВас нет дома!", home == null ? "§fНет кровати — нет человека" : "§fПисарь не застал вас у кровати", 60);
               Korol.later(60, () -> KNet.announce(p, "По итогам переписи", "Вы теперь — Гражданин №0. Гражданин №0 не существует и не может поднимать предметы. Две минуты", 160, false));
               Msg.sound(p, KSounds.SAD, 1.0F, 1.0F);
            }

         }
      }

      static void setTeam(ServerPlayer p, boolean on) {
         ServerScoreboard sb = p.level().getServer().getScoreboard();
         PlayerTeam team = sb.getPlayerTeam("korol_zero");
         if (team == null) {
            team = sb.addPlayerTeam("korol_zero");
            team.setPlayerPrefix(Component.literal("§7[Гражданин №0] "));
         }

         String name = p.getScoreboardName();
         if (on) {
            sb.addPlayerToTeam(name, team);
         } else if (sb.getPlayersTeam(name) == team) {
            sb.removePlayerFromTeam(name, team);
         }

      }

      public void tick(ServerPlayer p, long t) {
         Long u = (Long)zero.get(p.getUUID());
         if (u != null) {
            if (t >= u) {
               zero.remove(p.getUUID());
               setTeam(p, false);
               Msg.title(p, "§aВы снова существуете", "§fПоздравляем с воскрешением", 40);
            } else if (t % 200L == 0L) {
               long var10001 = u - t;
               Msg.bar(p, "§7Гражданин №0 не может поднимать вещи. Ещё " + var10001 / 20L + " с");
            }

         }
      }

      public void end(MinecraftServer s) {
         for(ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (zero.containsKey(p.getUUID())) {
               setTeam(p, false);
            }
         }

         zero.clear();
      }
   }
}
