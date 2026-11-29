package ru.korol;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Team.Visibility;

public final class Decrees4 {
   private static final RandomSource RNG = RandomSource.create();
   private static final Map<UUID, Object[]> followers = new HashMap();

   private static boolean on(String id) {
      return Korol.state.isActive(id);
   }

   private static void mod(ServerPlayer p, Holder<Attribute> attr, String key, double v, AttributeModifier.Operation op) {
      AttributeInstance a = p.getAttribute(attr);
      if (a != null) {
         a.removeModifier(Korol.id(key));
         if (v != (double)0.0F) {
            a.addTransientModifier(new AttributeModifier(Korol.id(key), v, op));
         }

      }
   }

   static ArmorStand label(ServerPlayer p, String text) {
      ServerLevel l = p.level();
      ArmorStand a = (ArmorStand)EntityTypes.ARMOR_STAND.create(l, EntitySpawnReason.EVENT);
      a.snapTo(p.getX(), p.getY() + (double)2.0F, p.getZ(), 0.0F, 0.0F);
      a.setInvisible(true);
      a.setNoGravity(true);
      a.setPermanentlyInvulnerable(true);
      a.setCustomName(Component.literal(text));
      a.setCustomNameVisible(true);
      a.addTag("korol_label");
      AttributeInstance sc = a.getAttribute(Attributes.SCALE);
      if (sc != null) {
         sc.setBaseValue((double)0.0625F);
      }

      l.addFreshEntity(a);
      follow(a, p, 2.05);
      return a;
   }

   static void hideName(ServerPlayer p, boolean hide) {
      ServerScoreboard sb = p.level().getServer().getScoreboard();
      PlayerTeam team = sb.getPlayerTeam("korol_noname");
      if (team == null) {
         team = sb.addPlayerTeam("korol_noname");
         team.setNameTagVisibility(Visibility.NEVER);
      }

      String n = p.getScoreboardName();
      if (hide) {
         if (sb.getPlayersTeam(n) != team) {
            sb.addPlayerToTeam(n, team);
         }
      } else if (sb.getPlayersTeam(n) == team) {
         sb.removePlayerFromTeam(n, team);
      }

   }

   static void register() {
      Decrees.add(new Decree("tiny", "Рост по указу", "Король любит маленьких граждан. С этой минуты все — ростом с курицу") {
         boolean big;

         public void start(MinecraftServer s) {
            this.big = false;
            Korol.later(1600, () -> {
               if (Decrees4.on("tiny")) {
                  this.big = true;

                  for(ServerPlayer p : s.getPlayerList().getPlayers()) {
                     KNet.announce(p, "Поправка к указу", "Король передумал. Теперь он любит больших граждан", 140, false);
                  }

               }
            });
         }

         public void tick(ServerPlayer p, long t) {
            if (t % 20L == 0L) {
               Decrees4.mod(p, Attributes.SCALE, "size", this.big ? (double)1.0F : -0.6, Operation.ADD_MULTIPLIED_TOTAL);
            }
         }

         public void end(MinecraftServer s) {
            for(ServerPlayer p : s.getPlayerList().getPlayers()) {
               Decrees4.mod(p, Attributes.SCALE, "size", (double)0.0F, (AttributeModifier.Operation)null);
            }

         }
      });
      Decrees.add(new Decree("portrait", "Портрет Короля", "Все граждане обязаны всегда видеть портрет Короля. Перед глазами. Всегда"));
      Decrees.add(new Decree("sun", "Солнце устало", "Солнце устало и больше не может решить, день сейчас или ночь. Король разрешил ему не решать") {
         int phase;

         public void tick(ServerPlayer p, long t) {
         }

         public void start(MinecraftServer s) {
            this.phase = 0;
            this.loop(s);
         }

         void loop(MinecraftServer s) {
            if (Decrees4.on("sun")) {
               ++this.phase;
               Decrees2.cmd(s, "time set " + (this.phase % 2 == 0 ? "1000" : "14000"));

               for(ServerPlayer p : s.getPlayerList().getPlayers()) {
                  Msg.sound(p, this.phase % 2 == 0 ? SoundEvents.CHICKEN_EGG : SoundEvents.BELL_BLOCK, 0.6F, 1.0F);
               }

               Korol.later(160, () -> this.loop(s));
            }
         }

         public void end(MinecraftServer s) {
            Decrees2.cmd(s, "time set 1000");
         }
      });
      Decrees.add(new Decree("music", "Танцы по фанфаре", "Король заказал музыку. Каждый раз, когда звучит фанфара, все обязаны подпрыгнуть") {
         final Map<UUID, Integer> base = new HashMap();

         public void start(MinecraftServer s) {
            Korol.later(300, () -> this.round(s));
         }

         void round(MinecraftServer s) {
            if (Decrees4.on("music")) {
               this.base.clear();

               for(ServerPlayer p : s.getPlayerList().getPlayers()) {
                  if (!Arrest.busy(p)) {
                     this.base.put(p.getUUID(), p.getStats().getValue(Stats.CUSTOM.get(Stats.JUMP)));
                     Msg.sound(p, KSounds.FANFARE, 1.0F, 1.2F);
                     Msg.title(p, "§6§lПРЫГАЙ!", "§fКороль танцует", 25);
                  }
               }

               Korol.later(60, () -> {
                  if (Decrees4.on("music")) {
                     for(ServerPlayer p : s.getPlayerList().getPlayers()) {
                        Integer b = (Integer)this.base.get(p.getUUID());
                        if (b != null && !Arrest.busy(p)) {
                           if (p.getStats().getValue(Stats.CUSTOM.get(Stats.JUMP)) <= b) {
                              Law.violate(p, "Не подпрыгнул под королевскую музыку");
                           } else {
                              Msg.bar(p, "§aКороль доволен вашим танцем");
                           }
                        }
                     }

                  }
               });
               Korol.later(20 * (18 + Decrees4.RNG.nextInt(10)), () -> this.round(s));
            }
         }
      });
      Decrees.add(new Carpet());
      Decrees.add(new Decree("pig_boss", "Свинья — начальник", "Свиньи назначены начальниками. Каждому гражданину выдан личный начальник. Не отходите от него") {
         final Map<UUID, UUID> boss = new HashMap();
         final Map<UUID, Integer> far = new HashMap();

         public void start(MinecraftServer s) {
            this.boss.clear();
            this.far.clear();
         }

         public void tick(ServerPlayer p, long t) {
            ServerLevel l = p.level();
            Entity b = this.boss.containsKey(p.getUUID()) ? l.getEntity((UUID)this.boss.get(p.getUUID())) : null;
            if (b == null) {
               Mob pig = (Mob)EntityTypes.PIG.create(l, EntitySpawnReason.EVENT);
               Vec3 at = p.position().add(p.getLookAngle().multiply((double)1.0F, (double)0.0F, (double)1.0F).normalize().scale((double)2.0F));
               pig.snapTo(at.x, p.getY(), at.z, 0.0F, 0.0F);
               pig.setCustomName(Component.literal("§6Начальник Свин"));
               pig.setCustomNameVisible(true);
               pig.setPermanentlyInvulnerable(true);
               pig.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
               pig.addTag("korol_boss");
               AttributeInstance sp = pig.getAttribute(Attributes.MOVEMENT_SPEED);
               if (sp != null) {
                  sp.setBaseValue(0.3);
               }

               l.addFreshEntity(pig);
               this.boss.put(p.getUUID(), pig.getUUID());
               Msg.bar(p, "§6Ваш начальник: Свин. Он всё видит. Хрю");
            } else {
               if (t % 10L == 0L && b instanceof Mob) {
                  Mob m = (Mob)b;
                  if (m.getNavigation().isDone() || t % 200L == 0L) {
                     Vec3 to = m.position().add((double)(Decrees4.RNG.nextInt(17) - 8), (double)0.0F, (double)(Decrees4.RNG.nextInt(17) - 8));
                     m.getNavigation().moveTo(to.x, to.y, to.z, (double)1.0F);
                  }
               }

               int f = b.distanceTo(p) > 9.0F ? (Integer)this.far.getOrDefault(p.getUUID(), 0) + 1 : 0;
               this.far.put(p.getUUID(), f);
               if (f == 20) {
                  Msg.bar(p, "§cВы отошли от начальника! Хрю недоволен");
               }

               if (f == 100) {
                  this.far.put(p.getUUID(), 0);
                  Law.violate(p, "Бросил начальника-свинью");
               }

               if (t % 120L == 0L) {
                  l.playSound((Entity)null, b.blockPosition(), KSounds.SNORE, SoundSource.NEUTRAL, 1.0F, 1.8F);
               }

            }
         }

         public void end(MinecraftServer s) {
            for(UUID u : this.boss.values()) {
               Entity e = s.overworld().getEntity(u);
               if (e != null) {
                  e.discard();
               }
            }

            this.boss.clear();
         }
      });
      Decrees.add(new Decree("cows_fly", "Коровы летают", "Король отменил гравитацию. Но только для коров") {
         public void start(MinecraftServer s) {
            for(ServerPlayer p : s.getPlayerList().getPlayers()) {
               if (!Arrest.busy(p)) {
                  for(int i = 0; i < 4; ++i) {
                     Mob c = (Mob)EntityTypes.COW.create(p.level(), EntitySpawnReason.EVENT);
                     Vec3 f = p.getLookAngle().multiply((double)1.0F, (double)0.0F, (double)1.0F).normalize();
                     Vec3 at = p.position().add(f.scale((double)(5 + i))).add((double)(Decrees4.RNG.nextInt(5) - 2), (double)0.0F, (double)(Decrees4.RNG.nextInt(5) - 2));
                     int y = p.level().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z));
                     c.snapTo(at.x, (double)y, at.z, Decrees4.RNG.nextFloat() * 360.0F, 0.0F);
                     p.level().addFreshEntity(c);
                  }
               }
            }

         }

         public void tick(ServerPlayer p, long t) {
            if (t % 40L == 0L) {
               for(Cow c : p.level().getEntitiesOfClass(Cow.class, p.getBoundingBox().inflate((double)48.0F))) {
                  c.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 60, 0, false, false));
                  if (Decrees4.RNG.nextInt(4) == 0) {
                     p.level().playSound((Entity)null, c.blockPosition(), (SoundEvent)SoundEvents.NOTE_BLOCK_COW_BELL.value(), SoundSource.NEUTRAL, 2.0F, 0.8F);
                  }
               }

               if (t % 400L == 0L && p.level().getEntitiesOfClass(Cow.class, p.getBoundingBox().inflate((double)48.0F)).size() < 4) {
                  for(int i = 0; i < 3; ++i) {
                     Mob c = (Mob)EntityTypes.COW.create(p.level(), EntitySpawnReason.EVENT);
                     Vec3 at = p.position().add((double)(Decrees4.RNG.nextInt(13) - 6), (double)0.0F, (double)(Decrees4.RNG.nextInt(13) - 6));
                     c.snapTo(at.x, p.getY(), at.z, 0.0F, 0.0F);
                     p.level().addFreshEntity(c);
                  }
               }

            }
         }

         public void end(MinecraftServer s) {
            for(ServerPlayer p : s.getPlayerList().getPlayers()) {
               for(Cow c : p.level().getEntitiesOfClass(Cow.class, p.getBoundingBox().inflate((double)80.0F))) {
                  c.removeEffect(MobEffects.LEVITATION);
                  c.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0, false, false));
               }
            }

         }
      });
      Decrees.add(new Decree("loud_joy", "Радоваться громко", "Граждане обязаны радоваться. Громко. Каждые 15 секунд") {
         public void tick(ServerPlayer p, long t) {
            if ((t + (long)(p.getId() * 7)) % 300L == 0L) {
               p.level().playSound((Entity)null, p.getX(), p.getY(), p.getZ(), KSounds.LAUGH, SoundSource.PLAYERS, 1.5F, 1.2F + Decrees4.RNG.nextFloat() * 0.5F);
               p.level().sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + (double)2.0F, p.getZ(), 10, 0.4, 0.3, 0.4, (double)0.0F);
               Msg.bar(p, "§eВы радуетесь! §7(обязательно)");
            }
         }
      });
      Decrees.add(new Decree("numbers", "Налог на имя", "Введён налог на имена. Имена сданы Королю, граждане теперь — номера") {
         final Map<UUID, UUID> labels = new HashMap();
         final Map<UUID, Integer> num = new HashMap();

         public void tick(ServerPlayer p, long t) {
            if (t % 20L == 0L) {
               int n = (Integer)this.num.computeIfAbsent(p.getUUID(), (k) -> 1000 + Decrees4.RNG.nextInt(9000));
               Entity e = this.labels.containsKey(p.getUUID()) ? p.level().getEntity((UUID)this.labels.get(p.getUUID())) : null;
               if (e == null) {
                  if (e != null) {
                     e.discard();
                  }

                  this.labels.put(p.getUUID(), Decrees4.label(p, "§7Гражданин №" + n).getUUID());
                  Decrees4.hideName(p, true);
                  Msg.title(p, "§7Вы теперь", "§fГражданин №" + n, 50);
               }

            }
         }

         public void end(MinecraftServer s) {
            for(UUID u : this.labels.values()) {
               Entity e = s.overworld().getEntity(u);
               if (e != null) {
                  e.discard();
               }
            }

            for(ServerPlayer p : s.getPlayerList().getPlayers()) {
               Decrees4.hideName(p, false);
            }

            this.labels.clear();
            this.num.clear();
         }
      });
      Decrees.add(new Decree("snail", "Ходим медленно", "Король не любит спешку. Все ходят как улитки. Быстро можно только задом наперёд") {
         public void tick(ServerPlayer p, long t) {
            Input in = p.getLastClientInput();
            boolean back = in.backward() && !in.forward();
            Decrees4.mod(p, Attributes.MOVEMENT_SPEED, "snail", back ? 0.6 : -0.8, Operation.ADD_MULTIPLIED_TOTAL);
         }

         public void end(MinecraftServer s) {
            for(ServerPlayer p : s.getPlayerList().getPlayers()) {
               Decrees4.mod(p, Attributes.MOVEMENT_SPEED, "snail", (double)0.0F, (AttributeModifier.Operation)null);
            }

         }
      });
      Decrees.add(new Decree("swap", "Обмен местами", "Король решил, что граждане слишком привязались к своим местам. Каждые 30 секунд — обмен") {
         public void start(MinecraftServer s) {
            Korol.later(400, () -> this.loop(s));
         }

         void loop(MinecraftServer s) {
            if (Decrees4.on("swap")) {
               List<ServerPlayer> ps = new ArrayList();

               for(ServerPlayer p : s.getPlayerList().getPlayers()) {
                  if (!Arrest.busy(p) && p.level() == s.overworld() && !p.isSpectator()) {
                     ps.add(p);
                  }
               }

               if (ps.size() >= 2) {
                  ServerPlayer a = (ServerPlayer)ps.get(0);
                  ServerPlayer b = (ServerPlayer)ps.get(1);
                  Vec3 pa = a.position();
                  Vec3 pb = b.position();
                  float ya = a.getYRot();
                  float yb = b.getYRot();
                  a.teleportTo(s.overworld(), pb.x, pb.y, pb.z, Set.of(), yb, a.getXRot(), true);
                  b.teleportTo(s.overworld(), pa.x, pa.y, pa.z, Set.of(), ya, b.getXRot(), true);

                  for(ServerPlayer p : ps) {
                     Msg.title(p, "§d§lОБМЕН!", "§fВы поменялись местами", 30);
                     Msg.sound(p, KSounds.POP, 1.2F, 1.0F);
                  }
               } else if (ps.size() == 1) {
                  ServerPlayer p = (ServerPlayer)ps.get(0);
                  List<LivingEntity> near = p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate((double)40.0F), (ex) -> (ex instanceof Cow || ex instanceof Pig || ex instanceof Sheep) && ex.distanceTo(p) > 8.0F);
                  if (!near.isEmpty()) {
                     LivingEntity e = (LivingEntity)near.get(Decrees4.RNG.nextInt(near.size()));
                     Vec3 pp = p.position();
                     Vec3 pe = e.position();
                     p.teleportTo(s.overworld(), pe.x, pe.y, pe.z, Set.of(), p.getYRot(), p.getXRot(), true);
                     e.teleportTo(pp.x, pp.y, pp.z);
                     Msg.title(p, "§d§lОБМЕН!", "§fВы поменялись местами с " + e.getName().getString().toLowerCase(), 40);
                     Msg.sound(p, KSounds.POP, 1.2F, 1.0F);
                  }
               }

               Korol.later(600, () -> this.loop(s));
            }
         }
      });
      Decrees.add(new Commentator());
      Decrees.add(new Decree("sugar_food", "Еда — сахар", "Вся еда в королевстве должна быть королевской. Королевская еда — это сахар") {
         public void tick(ServerPlayer p, long t) {
            if (t % 10L == 0L) {
               Inventory inv = p.getInventory();

               for(int i = 0; i < inv.getContainerSize(); ++i) {
                  ItemStack st = inv.getItem(i);
                  if (Decrees.isFood(st) && !st.is(Items.SUGAR) && (!p.isUsingItem() || p.getUseItem() != st)) {
                     int n = st.getCount();
                     inv.setItem(i, Decrees.govFood(Items.SUGAR, n, "Королевская " + st.getHoverName().getString().toLowerCase() + " (сахар)", Math.max(1, ((FoodProperties)st.get(DataComponents.FOOD)).nutrition())));
                     Msg.bar(p, "§fЕда стала королевской. §7То есть сахаром");
                     Msg.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.5F);
                  }
               }

            }
         }
      });
      Decrees.add(new SkyMail());
      Decrees.add(new Favorite());
   }

   public static void follow(Entity e, ServerPlayer p, double off) {
      followers.put(e.getUUID(), new Object[]{p.getUUID(), off});
      e.setNoGravity(true);
   }

   public static void tick(MinecraftServer s) {
      if (!followers.isEmpty()) {
         ServerLevel l = s.overworld();
         Iterator<Map.Entry<UUID, Object[]>> it = followers.entrySet().iterator();

         while(it.hasNext()) {
            Map.Entry<UUID, Object[]> en = (Map.Entry)it.next();
            Entity e = null;

            for(ServerLevel lv : s.getAllLevels()) {
               e = lv.getEntity((UUID)en.getKey());
               if (e != null) {
                  break;
               }
            }

            ServerPlayer p = s.getPlayerList().getPlayer((UUID)((Object[])en.getValue())[0]);
            if (e != null && p != null && !e.isRemoved()) {
               if (e.level() != p.level()) {
                  e.discard();
                  it.remove();
               } else {
                  double off = (Double)((Object[])en.getValue())[1] * ((double)p.getBbHeight() / 1.8);
                  e.setPos(p.getX(), p.getY() + off, p.getZ());
                  e.setDeltaMovement(p.getDeltaMovement());
                  e.setYRot(p.getYRot());
                  if (e instanceof LivingEntity) {
                     LivingEntity le = (LivingEntity)e;
                     le.setYBodyRot(p.getYRot());
                     le.setYHeadRot(p.getYHeadRot());
                  }
               }
            } else {
               it.remove();
            }
         }
      }

      Decree d = (Decree)Decrees.ALL.get("sky_mail");
      if (d instanceof SkyMail m) {
         m.tickDrops(s);
      }

   }

   static final class Carpet extends Decree {
      private final List<BlockPos> placed = new ArrayList();
      private final Set<Long> path = new HashSet();
      private final Map<UUID, Integer> off = new HashMap();

      Carpet() {
         super("carpet", "Только по дорожке", "Траву топтать запрещено. Ходить разрешается только по королевской дорожке");
      }

      public void start(MinecraftServer s) {
         this.placed.clear();
         this.path.clear();
         this.off.clear();
         ServerLevel l = s.overworld();

         for(ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (!Arrest.busy(p) && p.level() == l) {
               double a = Math.atan2(p.getLookAngle().z, p.getLookAngle().x);
               Vec3 pos = p.position();

               for(int dir : new int[]{1, -1}) {
                  Vec3 c = pos;
                  double ang = a + (dir < 0 ? Math.PI : (double)0.0F);

                  for(int i = 0; i < 70; ++i) {
                     ang += (Decrees4.RNG.nextDouble() - (double)0.5F) * 0.35;
                     c = c.add(Math.cos(ang) * 0.9, (double)0.0F, Math.sin(ang) * 0.9);
                     int x = Mth.floor(c.x);
                     int z = Mth.floor(c.z);
                     int y = l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                     BlockPos b = new BlockPos(x, y, z);
                     if (this.path.add(BlockPos.asLong(x, 0, z)) && (l.getBlockState(b).isAir() || l.getBlockState(b).canBeReplaced()) && l.getFluidState(b).isEmpty() && l.getBlockState(b.below()).isSolid()) {
                        l.setBlock(b, ((Block)Blocks.CARPET.red()).defaultBlockState(), 3);
                        this.placed.add(b);
                     }
                  }
               }
            }
         }

      }

      private boolean onPath(ServerPlayer p) {
         int x = Mth.floor(p.getX());
         int z = Mth.floor(p.getZ());

         for(int dx = -1; dx <= 1; ++dx) {
            for(int dz = -1; dz <= 1; ++dz) {
               if (this.path.contains(BlockPos.asLong(x + dx, 0, z + dz))) {
                  return true;
               }
            }
         }

         return false;
      }

      public void tick(ServerPlayer p, long t) {
         if (!this.path.isEmpty()) {
            int o = this.onPath(p) ? 0 : (Integer)this.off.getOrDefault(p.getUUID(), 0) + 1;
            this.off.put(p.getUUID(), o);
            if (o == 10) {
               Msg.bar(p, "§cВы сошли с королевской дорожки! Немедленно вернитесь");
               Msg.sound(p, KSounds.WHISTLE, 0.6F, 1.6F);
            }

            if (o == 80) {
               this.off.put(p.getUUID(), 0);
               Law.violate(p, "Топтал королевскую траву");
            }

         }
      }

      public void end(MinecraftServer s) {
         ServerLevel l = s.overworld();

         for(BlockPos b : this.placed) {
            if (l.isLoaded(b) && l.getBlockState(b).is((Block)Blocks.CARPET.red())) {
               l.setBlock(b, Blocks.AIR.defaultBlockState(), 3);
            }
         }

         this.placed.clear();
         this.path.clear();
      }
   }

   static final class Commentator extends Decree {
      private final Map<UUID, UUID> hens = new HashMap();
      private final Map<UUID, Integer> jumps = new HashMap();
      private final Map<UUID, Long> lastSay = new HashMap();

      Commentator() {
         super("commentator", "Курица-комментатор", "День королевской курицы! Каждому выдана курица, которая громко комментирует всё, что вы делаете");
      }

      private Chicken hen(ServerPlayer p) {
         Entity e = this.hens.containsKey(p.getUUID()) ? p.level().getEntity((UUID)this.hens.get(p.getUUID())) : null;
         if (e instanceof Chicken c) {
            if (c.isAlive()) {
               return c;
            }
         }

         Chicken c = (Chicken)EntityTypes.CHICKEN.create(p.level(), EntitySpawnReason.EVENT);
         c.snapTo(p.getX() + (double)1.0F, p.getY(), p.getZ() + (double)1.0F, 0.0F, 0.0F);
         c.setCustomName(Component.literal("§eКурица-комментатор"));
         c.setCustomNameVisible(true);
         c.setPermanentlyInvulnerable(true);
         c.addTag("korol_hen");
         p.level().addFreshEntity(c);
         this.hens.put(p.getUUID(), c.getUUID());
         return c;
      }

      void say(ServerPlayer p, String text) {
         long now = (long)p.level().getServer().getTickCount();
         Long last = (Long)this.lastSay.get(p.getUUID());
         if (last == null || now - last >= 30L) {
            this.lastSay.put(p.getUUID(), now);
            Chicken c = this.hen(p);
            c.setCustomName(Component.literal("§e" + text));
            c.level().playSound((Entity)null, c.blockPosition(), (SoundEvent)SoundEvents.CHICKEN_AMBIENT_BABY.value(), SoundSource.NEUTRAL, 1.6F, 1.3F + Decrees4.RNG.nextFloat() * 0.6F);

            for(ServerPlayer o : p.level().players()) {
               if (o.distanceTo(c) < 24.0F) {
                  Msg.bar(o, "§eКурица: §f" + text);
               }
            }

         }
      }

      public void tick(ServerPlayer p, long t) {
         Chicken c = this.hen(p);
         if (t % 10L == 0L) {
            if (c.distanceTo(p) > 14.0F) {
               c.teleportTo(p.getX() + (double)1.0F, p.getY(), p.getZ() + (double)1.0F);
            } else if (c.distanceTo(p) > 3.0F) {
               c.getNavigation().moveTo(p, 1.4);
            }
         }

         int j = p.getStats().getValue(Stats.CUSTOM.get(Stats.JUMP));
         Integer pj = (Integer)this.jumps.put(p.getUUID(), j);
         if (pj != null && j > pj) {
            this.say(p, pick("ОН ПРЫГНУЛ! Вы видели?!", "Прыжок! Высота — средняя!", "Опять прыгает..."));
         }

         if (t % 200L == 100L) {
            if (p.isSprinting()) {
               this.say(p, "Бежит! Куда бежит?! ОТ КОГО?!");
            } else if (p.isInWater()) {
               this.say(p, "Он в воде! Мокрый гражданин!");
            } else {
               this.say(p, pick("Стоит. Думает. Подозрительно", "Смотрит по сторонам. Ищет, что украсть", "Ничего не делает. Запишу", "Гражданин дышит. Отмечаю"));
            }
         }

         Long last = (Long)this.lastSay.get(p.getUUID());
         if (last != null && t - last == 60L) {
            c.setCustomName(Component.literal("§eКурица-комментатор"));
         }

      }

      public void onBreak(ServerPlayer p, BlockPos pos, BlockState st) {
         this.say(p, pick("Он КОПАЕТ! Он копает!!", "Ломает! Королевское имущество ломает!", "Блок! Ещё блок! Остановите его!"));
      }

      public boolean onUseBlock(ServerPlayer p, ItemStack held, BlockHitResult hit) {
         if (!held.isEmpty() && held.getItem() instanceof BlockItem) {
            this.say(p, pick("Строит! Без разрешения строит!", "Ставит блок! Кривовато!", "Стройка века! Ну почти"));
         }

         return false;
      }

      public void onKill(ServerPlayer p, LivingEntity victim) {
         this.say(p, victim instanceof Chicken ? "ОН УБИЛ КУРИЦУ!!! Я ВСЁ ВИДЕЛА!!!" : "Убийство! Прямо на моих глазах!");
      }

      private static String pick(String... s) {
         return s[Decrees4.RNG.nextInt(s.length)];
      }

      public void end(MinecraftServer s) {
         for(UUID u : this.hens.values()) {
            Entity e = s.overworld().getEntity(u);
            if (e != null) {
               e.discard();
            }
         }

         this.hens.clear();
         this.jumps.clear();
         this.lastSay.clear();
      }
   }

   static final class SkyMail extends Decree {
      private final List<Drop> drops = new ArrayList();

      SkyMail() {
         super("sky_mail", "Почта с неба", "Королевская почта теперь летает! Посылки от Короля падают с неба на курицах-парашютах");
      }

      public void start(MinecraftServer s) {
         Korol.later(100, () -> this.loop(s));
      }

      void loop(MinecraftServer s) {
         if (Decrees4.on("sky_mail")) {
            for(ServerPlayer p : s.getPlayerList().getPlayers()) {
               if (!Arrest.busy(p) && p.level() == s.overworld()) {
                  this.send(p);
               }
            }

            Korol.later(20 * (25 + Decrees4.RNG.nextInt(15)), () -> this.loop(s));
         }
      }

      void send(ServerPlayer p) {
         ServerLevel l = p.level();
         Vec3 at = p.position().add(p.getLookAngle().multiply((double)1.0F, (double)0.0F, (double)1.0F).normalize().scale((double)6.0F)).add((double)(Decrees4.RNG.nextInt(5) - 2), (double)0.0F, (double)(Decrees4.RNG.nextInt(5) - 2));
         int top = l.getHeight(Types.MOTION_BLOCKING, Mth.floor(at.x), Mth.floor(at.z));
         BlockPos start = new BlockPos(Mth.floor(at.x), Math.max(top, (int)p.getY()) + 22, Mth.floor(at.z));
         if (l.getBlockState(start).isAir()) {
            FallingBlockEntity box = FallingBlockEntity.fall(l, start, Blocks.CHEST.defaultBlockState());
            box.setNoGravity(true);
            Chicken chute = (Chicken)EntityTypes.CHICKEN.create(l, EntitySpawnReason.EVENT);
            chute.snapTo((double)start.getX() + (double)0.5F, (double)start.getY() + 1.1, (double)start.getZ() + (double)0.5F, 0.0F, 0.0F);
            chute.setNoAi(true);
            chute.setNoGravity(true);
            chute.setCustomName(Component.literal("§bКурица-парашют"));
            chute.setCustomNameVisible(true);
            chute.setPermanentlyInvulnerable(true);
            l.addFreshEntity(chute);
            this.drops.add(new Drop(box, chute, p.getUUID()));
            Msg.bar(p, "§bСмотрите вверх! Посылка от Короля!");
         }
      }

      public void tick(ServerPlayer p, long t) {
      }

      void tickDrops(MinecraftServer s) {
         for(Drop d : new ArrayList(this.drops)) {
            FallingBlockEntity b = d.box;
            if (b.isRemoved()) {
               this.drops.remove(d);
               this.land(s, d);
            } else {
               BlockPos below = BlockPos.containing(b.getX(), b.getY() - 0.2, b.getZ());
               if (!b.level().getBlockState(below).isAir() && !b.level().getBlockState(below).canBeReplaced()) {
                  BlockPos at = BlockPos.containing(b.position());
                  b.discard();
                  b.level().setBlock(at, Blocks.CHEST.defaultBlockState(), 3);
                  this.drops.remove(d);
                  this.land(s, d);
               } else {
                  b.setPos(b.getX(), b.getY() - 0.12, b.getZ());
                  b.setDeltaMovement((double)0.0F, -0.12, (double)0.0F);
                  d.chute.setPos(b.getX(), b.getY() + (double)1.0F, b.getZ());
                  if (b.tickCount % 10 == 0) {
                     b.level().playSound((Entity)null, d.chute.blockPosition(), (SoundEvent)SoundEvents.CHICKEN_AMBIENT_BABY.value(), SoundSource.NEUTRAL, 1.0F, 1.6F);
                  }
               }
            }
         }

      }

      void land(MinecraftServer s, Drop d) {
         ServerLevel l = (ServerLevel)d.chute.level();
         BlockPos at = BlockPos.containing(d.chute.getX(), d.chute.getY() - (double)1.0F, d.chute.getZ());
         BlockPos chest = null;

         for(BlockPos q : BlockPos.betweenClosed(at.offset(-1, -2, -1), at.offset(1, 1, 1))) {
            if (l.getBlockState(q).is(Blocks.CHEST)) {
               chest = q.immutable();
               break;
            }
         }

         d.chute.setNoAi(false);
         d.chute.setNoGravity(false);
         Korol.later(100, () -> d.chute.discard());
         if (chest != null) {
            BlockEntity r = l.getBlockEntity(chest);
            if (r instanceof ChestBlockEntity) {
               ChestBlockEntity cb = (ChestBlockEntity)r;
               int r = Decrees4.RNG.nextInt(10);
               ItemStack note = new ItemStack(Items.PAPER);
               note.set(DataComponents.CUSTOM_NAME, Component.literal("§fЗаписка: «Это тебе от меня. Король»"));
               cb.setItem(13, note);
               if (r < 2) {
                  cb.setItem(4, new ItemStack(Items.DIAMOND));
               } else if (r < 5) {
                  cb.setItem(4, new ItemStack(Items.COAL));
               } else if (r < 7) {
                  cb.setItem(4, new ItemStack(Items.BREAD, 3));
               } else if (r < 9) {
                  cb.setItem(4, new ItemStack(Items.ROTTEN_FLESH, 8));
               } else {
                  cb.setItem(4, new ItemStack(Items.GOLDEN_APPLE));
               }

               l.sendParticles(ParticleTypes.CLOUD, (double)chest.getX() + (double)0.5F, (double)(chest.getY() + 1), (double)chest.getZ() + (double)0.5F, 15, 0.4, 0.2, 0.4, 0.02);
            }
         }

      }

      public void end(MinecraftServer s) {
         for(Drop d : this.drops) {
            d.box.discard();
            d.chute.discard();
         }

         this.drops.clear();
      }

      private static record Drop(FallingBlockEntity box, Chicken chute, UUID owner) {
      }
   }

   static final class Favorite extends Decree {
      UUID fav;
      UUID labelId;
      ItemStack savedHelmet;
      private static final String[] CRIMES = new String[]{"Косо посмотрел на любимчика", "Дышал громче любимчика", "Стоял не так красиво, как любимчик", "Завидовал любимчику", "Был не любимчиком", "Подозрительно молчал при любимчике"};

      Favorite() {
         super("favorite", "Любимчик Короля", "Король выбрал любимчика. Любимчику можно всё. Остальным — ничего. Особенно смотреть на любимчика");
         this.savedHelmet = ItemStack.EMPTY;
      }

      public void start(MinecraftServer s) {
         List<ServerPlayer> ps = s.getPlayerList().getPlayers();
         if (!ps.isEmpty()) {
            this.choose(s, (ServerPlayer)ps.get(Decrees4.RNG.nextInt(ps.size())));
            Korol.later(1600, () -> {
               if (Decrees4.on("favorite")) {
                  ServerPlayer other = null;

                  for(ServerPlayer p : s.getPlayerList().getPlayers()) {
                     if (!p.getUUID().equals(this.fav)) {
                        other = p;
                     }
                  }

                  if (other != null) {
                     for(ServerPlayer p : s.getPlayerList().getPlayers()) {
                        KNet.announce(p, "Поправка к указу", "Король разлюбил старого любимчика. Новый любимчик — " + other.getGameProfile().name(), 140, false);
                     }

                     this.choose(s, other);
                  }

               }
            });
         }
      }

      void clear(MinecraftServer s) {
         if (this.fav != null) {
            ServerPlayer old = s.getPlayerList().getPlayer(this.fav);
            if (old != null) {
               old.setItemSlot(EquipmentSlot.HEAD, this.savedHelmet);
            }
         }

         if (this.labelId != null) {
            Entity e = s.overworld().getEntity(this.labelId);
            if (e != null) {
               e.discard();
            }
         }

         this.fav = null;
         this.labelId = null;
         this.savedHelmet = ItemStack.EMPTY;
      }

      void choose(MinecraftServer s, ServerPlayer p) {
         this.clear(s);
         this.fav = p.getUUID();
         this.savedHelmet = p.getItemBySlot(EquipmentSlot.HEAD).copy();
         ItemStack crown = new ItemStack(Items.GOLDEN_HELMET);
         crown.set(DataComponents.CUSTOM_NAME, Component.literal("§6Корона любимчика"));
         crown.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
         crown.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
         p.setItemSlot(EquipmentSlot.HEAD, crown);
         this.labelId = Decrees4.label(p, "§6§l♛ ЛЮБИМЧИК КОРОЛЯ ♛").getUUID();
         Msg.title(p, "§6§lВы — любимчик!", "§fВам можно всё", 50);
         Msg.sound(p, KSounds.FANFARE, 1.0F, 1.3F);
      }

      public void tick(ServerPlayer p, long t) {
         if (this.fav != null) {
            if (p.getUUID().equals(this.fav)) {
               if (t % 20L == 0L) {
                  p.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, 0, true, false));
               }

               if (t % 40L == 0L) {
                  p.level().sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 2.2, p.getZ(), 3, 0.3, 0.2, 0.3, (double)0.0F);
               }

            } else {
               if ((t + 600L) % 900L == 0L) {
                  Law.violate(p, CRIMES[Decrees4.RNG.nextInt(CRIMES.length)]);
               }

            }
         }
      }

      public void end(MinecraftServer s) {
         this.clear(s);
      }
   }
}
