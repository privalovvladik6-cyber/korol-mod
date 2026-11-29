package ru.korol;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public final class Decrees5 {
   private static final RandomSource RNG = RandomSource.create();

   private static boolean on(String id) {
      return Korol.state.isActive(id);
   }

   static BlockPos home(ServerPlayer p) {
      ServerPlayer.RespawnConfig rc = p.getRespawnConfig();
      return rc != null && rc.respawnData() != null && rc.respawnData().globalPos().dimension() == Level.OVERWORLD ? rc.respawnData().globalPos().pos() : p.blockPosition();
   }

   static void register() {
      Decrees.add(new PigFarm());
      Decrees.add(new Vacation());
      Decrees.add(new Decree("salute", "Королевский салют", "Король празднует! В честь праздника — салют. Прямо рядом с вами") {
         public void tick(ServerPlayer p, long t) {
            if ((t + (long)(p.getId() * 13)) % 260L == 0L) {
               ServerLevel l = p.level();
               double a = Decrees5.RNG.nextDouble() * Math.PI * (double)2.0F;
               double d = (double)3.0F + Decrees5.RNG.nextDouble() * (double)3.0F;
               double x = p.getX() + Math.cos(a) * d;
               double z = p.getZ() + Math.sin(a) * d;
               double y = p.getY() + (double)0.5F;
               l.sendParticles(ParticleTypes.FIREWORK, x, y + (double)2.0F, z, 60, 0.6, 0.6, 0.6, (double)0.25F);
               l.explode((Entity)null, x, y, z, 1.8F, ExplosionInteraction.NONE);
               Msg.title(p, "§c§lБАХ!", "§fС праздником! (каким — не сказали)", 25);
            }
         }
      });
      Decrees.add(new Decree("horse_neck", "Лошадь на шее", "Лошади устали возить граждан. Теперь граждане возят лошадей. На себе") {
         final Map<UUID, UUID> horses = new HashMap();

         public void tick(ServerPlayer p, long t) {
            if (t % 20L == 0L) {
               Entity h = this.horses.containsKey(p.getUUID()) ? p.level().getEntity((UUID)this.horses.get(p.getUUID())) : null;
               if (h == null) {
                  if (h != null) {
                     h.discard();
                  }

                  AbstractHorse horse = (AbstractHorse)EntityTypes.HORSE.create(p.level(), EntitySpawnReason.EVENT);
                  horse.snapTo(p.getX(), p.getY() + (double)2.0F, p.getZ(), p.getYRot(), 0.0F);
                  horse.setCustomName(Component.literal("§6Лошадь (едет на " + p.getGameProfile().name() + ")"));
                  horse.setCustomNameVisible(true);
                  horse.setPermanentlyInvulnerable(true);
                  horse.setNoAi(true);
                  AttributeInstance sc = horse.getAttribute(Attributes.SCALE);
                  if (sc != null) {
                     sc.setBaseValue(0.55);
                  }

                  p.level().addFreshEntity(horse);
                  Decrees4.follow(horse, p, 1.9);
                  this.horses.put(p.getUUID(), horse.getUUID());
                  Msg.title(p, "§6§lИГО-ГО!", "§fЛошадь села вам на шею", 40);
               }

               p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1, true, false));
               if (t % 120L == 0L) {
                  p.level().playSound((Entity)null, p.blockPosition(), SoundEvents.HORSE_AMBIENT, SoundSource.NEUTRAL, 1.0F, 1.0F);
               }

            }
         }

         public void end(MinecraftServer s) {
            for(UUID u : this.horses.values()) {
               Entity e = s.overworld().getEntity(u);
               if (e instanceof AbstractHorse h) {
                  h.setNoGravity(false);
                  AttributeInstance sc = h.getAttribute(Attributes.SCALE);
                  if (sc != null) {
                     sc.setBaseValue((double)1.0F);
                  }

                  h.setNoAi(false);
                  h.setTamed(true);
                  h.setCustomName(Component.literal("§6Лошадь (теперь ваша, она устала)"));
               }
            }

            this.horses.clear();
         }
      });
   }

   static final class PigFarm extends Decree {
      private final Map<UUID, List<UUID>> pigs = new HashMap();
      private final Map<UUID, Long> hungrySince = new HashMap();
      private final List<BlockPos> fences = new ArrayList();

      PigFarm() {
         super("pig_farm", "Пять свиней", "Каждый гражданин обязан ухаживать минимум за пятью королевскими свиньями. Свиньи уже у вас дома");
      }

      public void start(MinecraftServer s) {
         this.pigs.clear();
         this.hungrySince.clear();
         this.fences.clear();

         for(ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (p.level() == s.overworld()) {
               ServerLevel l = p.level();
               BlockPos h = Decrees5.home(p);
               BlockPos c = new BlockPos(h.getX() + 5, 0, h.getZ() + 5);
               int y = l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ());
               c = new BlockPos(c.getX(), y, c.getZ());

               for(int dx = -3; dx <= 3; ++dx) {
                  for(int dz = -3; dz <= 3; ++dz) {
                     if (Math.abs(dx) == 3 || Math.abs(dz) == 3) {
                        int fy = l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, c.getX() + dx, c.getZ() + dz);
                        BlockPos f = new BlockPos(c.getX() + dx, fy, c.getZ() + dz);
                        if (l.getBlockState(f).isAir() || l.getBlockState(f).canBeReplaced()) {
                           l.setBlock(f, Blocks.OAK_FENCE.defaultBlockState(), 3);
                           this.fences.add(f);
                        }
                     }
                  }
               }

               BlockPos sign = c.offset(0, 0, 0);
               List<UUID> list = new ArrayList();

               for(int i = 1; i <= 5; ++i) {
                  Mob pig = (Mob)EntityTypes.PIG.create(l, EntitySpawnReason.EVENT);
                  pig.snapTo((double)c.getX() + (double)0.5F + (double)Decrees5.RNG.nextInt(5) - (double)2.0F, (double)c.getY(), (double)c.getZ() + (double)0.5F + (double)Decrees5.RNG.nextInt(5) - (double)2.0F, Decrees5.RNG.nextFloat() * 360.0F, 0.0F);
                  pig.setCustomName(Component.literal("§dСвинья Его Величества №" + i));
                  pig.setCustomNameVisible(true);
                  pig.setPersistenceRequired();
                  pig.addTag("korol_farm");
                  l.addFreshEntity(pig);
                  list.add(pig.getUUID());
               }

               this.pigs.put(p.getUUID(), list);
               ItemStack food = new ItemStack(Items.CARROT, 12);
               if (!p.getInventory().add(food)) {
                  p.drop(food, false, Prediction.SERVER_ONLY);
               }

               Msg.bar(p, "§dУ вашей кровати — 5 королевских свиней. Кормите морковкой, когда проголодаются. Морковь выдана");
            }
         }

      }

      public void tick(ServerPlayer p, long t) {
         List<UUID> list = (List)this.pigs.get(p.getUUID());
         if (list != null) {
            ServerLevel l = p.level();

            for(UUID u : list) {
               Entity e = l.getEntity(u);
               if (e != null) {
                  Long since = (Long)this.hungrySince.get(u);
                  if (since == null && t % 20L == 0L && Decrees5.RNG.nextInt(45) == 0) {
                     this.hungrySince.put(u, t);
                     if (e instanceof Mob) {
                        Mob m = (Mob)e;
                        m.setGlowingTag(true);
                        m.setCustomName(Component.literal("§c§l" + name(m) + " ГОЛОДНА!"));
                     }

                     Msg.title(p, "§c§lСВИНЬЯ ГОЛОДНА!", "§f" + name(e) + " — бегом домой с морковкой", 50);
                     l.playSound((Entity)null, e.blockPosition(), KSounds.SNORE, SoundSource.NEUTRAL, 2.0F, 1.9F);
                  } else if (since != null && t - since > 1200L) {
                     this.hungrySince.remove(u);
                     if (e instanceof Mob) {
                        Mob m = (Mob)e;
                        m.setGlowingTag(false);
                        m.setCustomName(Component.literal("§d" + name(m)));
                     }

                     Law.violate(p, "Королевская свинья голодала");
                  } else if (since != null && (t - since) % 400L == 200L) {
                     Msg.bar(p, "§c" + name(e) + " всё ещё голодна!");
                  }
               }
            }

         }
      }

      private static String name(Entity e) {
         String n = e.getCustomName() == null ? "Свинья" : e.getCustomName().getString();
         return n.replace(" ГОЛОДНА!", "").replaceAll("§.", "");
      }

      public boolean onUseEntity(ServerPlayer p, Entity e) {
         if (!e.entityTags().contains("korol_farm")) {
            return false;
         } else {
            ItemStack held = p.getMainHandItem();
            if (!held.is(Items.CARROT) && !held.is(Items.POTATO) && !held.is(Items.BEETROOT)) {
               Msg.bar(p, "§dСвинья смотрит на вас с надеждой. Нужна морковка");
               return true;
            } else {
               held.shrink(1);
               this.hungrySince.remove(e.getUUID());
               if (e instanceof Mob) {
                  Mob m = (Mob)e;
                  m.setGlowingTag(false);
                  m.setCustomName(Component.literal("§d" + name(m)));
               }

               e.level().playSound((Entity)null, e.blockPosition(), (SoundEvent)SoundEvents.GENERIC_EAT.value(), SoundSource.NEUTRAL, 1.0F, 1.0F);
               ((ServerLevel)e.level()).sendParticles(ParticleTypes.HEART, e.getX(), e.getY() + (double)1.0F, e.getZ(), 5, 0.3, 0.3, 0.3, (double)0.0F);
               Msg.bar(p, "§d" + name(e) + " довольна. Король доволен. Вы — нет, но это неважно");
               return true;
            }
         }
      }

      public void onKill(ServerPlayer p, LivingEntity victim) {
         if (victim.entityTags().contains("korol_farm")) {
            Law.violate(p, "Убийство королевской свиньи");
         }

      }

      public void end(MinecraftServer s) {
         ServerLevel l = s.overworld();

         for(List<UUID> list : this.pigs.values()) {
            for(UUID u : list) {
               Entity e = l.getEntity(u);
               if (e != null) {
                  e.discard();
               }
            }
         }

         for(BlockPos f : this.fences) {
            if (l.isLoaded(f) && l.getBlockState(f).is(Blocks.OAK_FENCE)) {
               l.setBlock(f, Blocks.AIR.defaultBlockState(), 3);
            }
         }

         this.pigs.clear();
         this.hungrySince.clear();
         this.fences.clear();

         for(ServerPlayer p : s.getPlayerList().getPlayers()) {
            Msg.bar(p, "§dКоролевские свиньи вернулись во дворец. Скучать запрещено");
         }

      }
   }

   static final class Vacation extends Decree {
      private final Map<UUID, Vec3> back = new HashMap();

      Vacation() {
         super("vacation", "Отпуск", "Король отправляет всех граждан в отпуск. За свой счёт. Принудительно");
      }

      public void start(MinecraftServer s) {
         this.back.clear();
         ServerLevel l = s.overworld();
         List<ServerPlayer> ps = new ArrayList();

         for(ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (p.level() == l && !Arrest.busy(p) && !p.isSpectator()) {
               ps.add(p);
            }
         }

         if (!ps.isEmpty()) {
            ServerPlayer first = (ServerPlayer)ps.get(0);
            double a = Decrees5.RNG.nextDouble() * Math.PI * (double)2.0F;
            int d = 450 + Decrees5.RNG.nextInt(300);
            int x = Mth.floor(first.getX() + Math.cos(a) * (double)d);
            int z = Mth.floor(first.getZ() + Math.sin(a) * (double)d);
            l.getChunk(x >> 4, z >> 4);
            int y = l.getHeight(Types.MOTION_BLOCKING, x, z);
            BlockState under = l.getBlockState(new BlockPos(x, y - 1, z));
            if (!under.getFluidState().isEmpty()) {
               for(int dx = -2; dx <= 2; ++dx) {
                  for(int dz = -2; dz <= 2; ++dz) {
                     l.setBlock(new BlockPos(x + dx, y - 1, z + dz), Blocks.OAK_PLANKS.defaultBlockState(), 3);
                  }
               }
            }

            int i = 0;

            for(ServerPlayer p : ps) {
               this.back.put(p.getUUID(), p.position());
               p.teleportTo(l, (double)x + (double)0.5F + (double)i, (double)y, (double)z + (double)0.5F, Set.of(), p.getYRot(), 0.0F, true);
               p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, false, false));
               KNet.announce(p, "Отпуск за счёт Короля!", "Вы в " + d + " блоках от дома. Отдыхайте. Это приказ. Домой вернут, когда отпуск кончится", 200, false);
               ItemStack ticket = KingWorld.named(Items.PAPER, 1, "§bПутёвка «Всё включено (кроме еды)»");
               if (!p.getInventory().add(ticket)) {
                  p.drop(ticket, false, Prediction.SERVER_ONLY);
               }

               Msg.sound(p, KSounds.FANFARE, 1.0F, 1.3F);
               ++i;
            }

         }
      }

      public void end(MinecraftServer s) {
         ServerLevel l = s.overworld();

         for(ServerPlayer p : s.getPlayerList().getPlayers()) {
            Vec3 v = (Vec3)this.back.get(p.getUUID());
            if (v != null && !Arrest.busy(p)) {
               p.teleportTo(l, v.x, v.y, v.z, Set.of(), p.getYRot(), 0.0F, true);
               Msg.title(p, "§aОтпуск окончен", "§fКороль скучал (нет)", 50);
            }
         }

         this.back.clear();
      }
   }
}
