package ru.korol;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Law {
   private static final RandomSource RNG = RandomSource.create();
   private static final List<Snitch> snitches = new ArrayList();
   private static final Map<UUID, Long> lastKillReport = new HashMap();
   private static final String[] KING = new String[]{"корол", "рахит", "величеств", "king", "монарх", "ваше величество"};
   private static final String[] BAD = new String[]{"дурак", "дура", "тупой", "тупая", "тупо ", "тупиц", "лох", "плох", "урод", "ненавиж", "отстой", "козел", "козёл", "идиот", "бесит", "дебил", "жирн", "чмо", "нуб", "кринж", "бездар", "тиран", "диктатор", "клоун", "слабак", "старый", "старик", "лыс", "бред", "худш", "мерзк", "противн", "гадкий", "сволоч", "крыс", "даун", "придур", "фигн", "нафиг", "достал", "задолбал", "бля", "хуй", "хуе", "хуё", "пизд", "ебан", "ебал", "сука", "говн", "дерьм", "жоп", "срал", "сдох", "свергн", "долой", "не люблю", "не нравится", "надоел", "уйди", "пошёл", "пошел", "stupid", "idiot", "hate", "bad", "loser", "noob"};
   private static final String[] GOOD = new String[]{"слава корол", "люблю корол", "король лучш", "король крут", "да здравствует", "слава рахит"};

   public static void violate(ServerPlayer p, String reason) {
      violate(p, reason, p.position());
   }

   public static void violate(ServerPlayer p, String reason, Vec3 at) {
      if (!p.isSpectator() && (!p.isCreative() || Boolean.getBoolean("korol.devtest"))) {
         if (KingWorld.inQueue(p)) {
            Msg.bar(p, "§7" + reason + "... но в очереди не арестовывают. Это святое");
         } else if (!Arrest.busy(p) && !pending(p) && KingWorld.usePardon(p)) {
            Msg.title(p, "§aИндульгенция!", "§fПрощено: " + reason, 50);
         } else if (!Arrest.busy(p) && !Arrest.immune(p) && !pending(p)) {
            if (p.level().dimension() != Level.OVERWORLD) {
               Msg.bar(p, "§7" + reason + "... но повозка туда не ездит. Повезло");
            } else {
               Chicken c = nearestChicken(p.level(), at, (double)22.0F);
               if (c != null) {
                  snitch(p, c, reason);
               } else {
                  Msg.title(p, "§c§lНАРУШЕНИЕ!", "§f" + reason, 50);
                  Msg.sound(p, KSounds.WHISTLE, 1.2F, 1.0F);
                  Arrest.dispatch(p, reason, 50);
               }
            }
         } else {
            if (!Arrest.busy(p)) {
               Msg.bar(p, "§6" + reason + " §7— записано в личное дело");
            }

         }
      } else {
         Msg.bar(p, "§7(" + reason + " — но вы в творческом режиме, Король не видит)");
      }
   }

   public static boolean pending(ServerPlayer p) {
      for(Snitch s : snitches) {
         if (s.player.equals(p.getUUID())) {
            return true;
         }
      }

      return false;
   }

   public static void onKill(ServerPlayer p, LivingEntity victim) {
      if (victim instanceof Animal && !(victim instanceof Chicken)) {
         if (!Arrest.busy(p) && !Arrest.immune(p) && !pending(p)) {
            Long last = (Long)lastKillReport.get(p.getUUID());
            long t = (long)p.level().getServer().getTickCount();
            if (last == null || t - last >= 1200L) {
               Chicken c = nearestChicken(p.level(), victim.position(), (double)14.0F);
               if (c != null && !(RNG.nextFloat() > 0.6F)) {
                  lastKillReport.put(p.getUUID(), t);
                  snitch(p, c, "Убийство на глазах у курицы");
               }
            }
         }
      }
   }

   private static Chicken nearestChicken(ServerLevel level, Vec3 at, double r) {
      Chicken best = null;
      double bd = r * r;

      for(Chicken c : level.getEntitiesOfClass(Chicken.class, (new AABB(at, at)).inflate(r), LivingEntity::isAlive)) {
         if (!c.isBaby() && !c.hasCustomName()) {
            double d = c.distanceToSqr(at);
            if (d < bd) {
               bd = d;
               best = c;
            }
         }
      }

      return best;
   }

   public static void snitch(ServerPlayer p, Chicken c, String reason) {
      Snitch s = new Snitch();
      s.chicken = c;
      s.player = p.getUUID();
      s.reason = reason;
      Vec3 d = c.position().subtract(p.position()).multiply((double)1.0F, (double)0.0F, (double)1.0F);
      if (d.lengthSqr() < 0.01) {
         d = new Vec3((double)1.0F, (double)0.0F, (double)0.0F);
      }

      s.away = d.normalize();
      snitches.add(s);
      c.setCustomName(Component.literal("§c§lКурица-доносчица"));
      AttributeInstance sc = c.getAttribute(Attributes.SCALE);
      if (sc != null) {
         sc.setBaseValue(1.6);
      }

      c.setCustomNameVisible(true);
      c.setGlowingTag(true);
      c.setPermanentlyInvulnerable(true);
      c.setNoAi(true);
      c.level().playSound((Entity)null, c.blockPosition(), (SoundEvent)SoundEvents.CHICKEN_HURT_BABY.value(), SoundSource.NEUTRAL, 1.6F, 1.5F);
      Msg.title(p, "§e§lКУРИЦА ВСЁ ВИДЕЛА!", "§fОна полетела доносить Королю", 50);
   }

   public static void tick(MinecraftServer server) {
      for(Snitch s : new ArrayList(snitches)) {
         ++s.t;
         Chicken c = s.chicken;
         ServerPlayer p = server.getPlayerList().getPlayer(s.player);
         if (p != null && c != null && c.isAlive()) {
            if (s.t < 70) {
               c.noPhysics = true;
               double lift = s.t < 45 ? 0.055 : (double)0.0F;
               c.setPos(c.getX(), c.getY() + lift, c.getZ());
               c.setDeltaMovement((double)0.0F, (double)0.0F, (double)0.0F);
               double dx = p.getX() - c.getX();
               double dz = p.getZ() - c.getZ();
               float yaw = (float)(Mth.atan2(dz, dx) * (double)(180F / (float)Math.PI)) - 90.0F + (s.t > 45 ? Mth.sin((double)((float)s.t * 0.9F)) * 25.0F : 0.0F);
               c.setYRot(yaw);
               c.setYBodyRot(yaw);
               c.setYHeadRot(yaw);
               if (s.t % 7 == 0) {
                  c.level().playSound((Entity)null, c.blockPosition(), (SoundEvent)SoundEvents.CHICKEN_AMBIENT_BABY.value(), SoundSource.NEUTRAL, 2.0F, 1.4F + c.getRandom().nextFloat() * 0.5F);
               }

               if (s.t % 8 == 0) {
                  Level var13 = c.level();
                  if (var13 instanceof ServerLevel) {
                     ServerLevel sl = (ServerLevel)var13;
                     sl.sendParticles(ParticleTypes.ANGRY_VILLAGER, c.getX(), c.getY() + 1.2, c.getZ(), 1, 0.2, 0.1, 0.2, (double)0.0F);
                  }
               }

               if (s.t == 50) {
                  Msg.bar(p, "§eКурица-доносчица: §fКО-КО-КО! Я ВСЁ РАССКАЖУ КОРОЛЮ!");
               }
            } else if (s.t < 110) {
               Vec3 dir = s.away;
               c.setPos(c.getX() + dir.x * 0.7, c.getY() + 0.18, c.getZ() + dir.z * 0.7);
               float yaw = (float)(Mth.atan2(dir.z, dir.x) * (double)(180F / (float)Math.PI)) - 90.0F;
               c.setYRot(yaw);
               c.setYBodyRot(yaw);
               c.setYHeadRot(yaw);
               if (s.t % 3 == 0) {
                  Level var8 = c.level();
                  if (var8 instanceof ServerLevel) {
                     ServerLevel sl = (ServerLevel)var8;
                     sl.sendParticles(ParticleTypes.CLOUD, c.getX(), c.getY(), c.getZ(), 2, 0.1, 0.1, 0.1, (double)0.0F);
                  }
               }

               if (s.t % 6 == 0) {
                  c.level().playSound((Entity)null, c.blockPosition(), (SoundEvent)SoundEvents.CHICKEN_AMBIENT_BABY.value(), SoundSource.NEUTRAL, 1.5F, 1.9F);
               }
            } else {
               Level var16 = c.level();
               if (var16 instanceof ServerLevel) {
                  ServerLevel sl = (ServerLevel)var16;
                  sl.sendParticles(ParticleTypes.POOF, c.getX(), c.getY() + 0.4, c.getZ(), 20, 0.3, 0.3, 0.3, 0.02);
               }

               c.discard();
               snitches.remove(s);
               Msg.title(p, "§c§lКурица донесла!", "§f" + s.reason, 50);
               Msg.sound(p, KSounds.WHISTLE, 1.2F, 1.0F);
               Arrest.dispatch(p, s.reason, 30);
            }
         } else {
            snitches.remove(s);
         }
      }

   }

   public static void onChat(ServerPlayer p, String raw) {
      String m = raw.toLowerCase(Locale.ROOT);
      boolean king = false;

      for(String k : KING) {
         if (m.contains(k)) {
            king = true;
            break;
         }
      }

      if (king) {
         for(String g : GOOD) {
            if (m.contains(g)) {
               Korol.later(20, () -> {
                  Msg.bar(p, "§aКороль доволен. Вам выдана награда: 1 сахар");
                  if (!p.getInventory().add(Decrees.ration(1))) {
                     p.drop(Decrees.ration(1), false, Prediction.SERVER_ONLY);
                  }

               });
               return;
            }
         }

         m = m.replace("неплох", "").replace("не плох", "");

         for(String b : BAD) {
            if (m.contains(b)) {
               Korol.later(30, () -> {
                  if (!p.isRemoved()) {
                     Msg.chatAll(p.level().getServer(), "§4[Тайная канцелярия] §cСообщение гражданина " + p.getGameProfile().name() + " изучено. Выезжаем.");
                     Arrest.clearImmunity(p);
                     violate(p, "Оскорбление Его Величества в чате");
                  }
               });
               return;
            }
         }

      }
   }

   public static void reset() {
      snitches.clear();
   }

   static void glowBriefly(LivingEntity e) {
      e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false));
   }

   private static final class Snitch {
      Chicken chicken;
      UUID player;
      String reason;
      int t;
      Vec3 away;
   }
}
