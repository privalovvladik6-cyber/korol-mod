package ru.korol;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

public final class Arrest {
   private static final RandomSource RNG = RandomSource.create();
   private static final Map<UUID, Case> cases = new HashMap();
   private static final Map<UUID, Long> immuneUntil = new HashMap();
   public static ArrayDeque<Sites.Kind> forced = new ArrayDeque();
   private static final String[] COMING_LINES = new String[]{"Стоять! Именем Короля!", "Бегать запрещено указом №... неважно каким!", "Н-но! Быстрее, лентяй!", "Не беги, повозка всё равно быстрее", "Гражданин, пройдёмте!"};
   private static final String[] RIDE_LINES = new String[]{"Быстрее, бездельник! Король не любит ждать!", "Н-но, пошёл!", "Сиди смирно, преступник", "Я бы тоже прыгал, но я на работе", "Не переживай, наказания у нас добрые. Почти", "Раньше у нас были лошади. Король их отменил", "Это не плётка. Это королевский стимулятор", "Он не раб, он доброволец. Просто очень послушный", "Тряско? Жалобы принимаются раз в сто лет"};
   private static final String[] HOME_LINES = new String[]{"Отбыл — молодец. Скоро увидимся", "В следующий раз будь законопослушнее. Или нет, нам за вас платят", "Король передаёт привет. Не тебе, вообще всем", "Н-но! Домой его!", "До встречи через пять минут"};

   public static void reset() {
      cases.clear();
      immuneUntil.clear();
   }

   public static boolean busy(ServerPlayer p) {
      return cases.containsKey(p.getUUID());
   }

   public static Case get(ServerPlayer p) {
      return (Case)cases.get(p.getUUID());
   }

   public static boolean protectedNow(ServerPlayer p) {
      Case c = (Case)cases.get(p.getUUID());
      return c != null && c.stage != Arrest.Stage.WAIT;
   }

   public static boolean lockedRider(ServerPlayer p) {
      Case c = (Case)cases.get(p.getUUID());
      return c != null && (c.stage == Arrest.Stage.TO_SITE || c.stage == Arrest.Stage.HOME || c.stage == Arrest.Stage.COMING);
   }

   public static boolean immune(ServerPlayer p) {
      Long u = (Long)immuneUntil.get(p.getUUID());
      return u != null && (long)p.level().getServer().getTickCount() < u;
   }

   public static void clearImmunity(ServerPlayer p) {
      immuneUntil.remove(p.getUUID());
   }

   public static void dispatch(ServerPlayer p, String reason, int delay) {
      if (!busy(p)) {
         Case c = new Case();
         c.id = p.getUUID();
         c.reason = reason;
         c.wait = delay;
         cases.put(c.id, c);
         Korol.LOG.info("[Король] арест {}: {}", p.getGameProfile().name(), reason);
      }
   }

   public static void tick(MinecraftServer server) {
      for(Case c : (Case[])cases.values().toArray(new Case[0])) {
         ServerPlayer p = server.getPlayerList().getPlayer(c.id);
         if (p == null) {
            cases.remove(c.id);
         } else {
            ++c.t;

            try {
               switch (c.stage.ordinal()) {
                  case 0:
                     if (c.t >= c.wait) {
                        send(p, c);
                     }
                     break;
                  case 1:
                     coming(p, c);
                     break;
                  case 2:
                     riding(p, c, true);
                     break;
                  case 3:
                     if (!p.isDeadOrDying() && Sites.serve(p, c)) {
                        goHome(p, c);
                     }
                     break;
                  case 4:
                     riding(p, c, false);
               }
            } catch (Exception e) {
               Korol.LOG.error("[Король] арест сломался — отпускаем", e);
               release(p, c, false);
            }
         }
      }

   }

   private static ServerLevel overworld(ServerPlayer p) {
      return p.level().getServer().overworld();
   }

   private static CartEntity spawnCart(ServerLevel level, Vec3 at, float yaw) {
      CartEntity cart = (CartEntity)Korol.CART.create(level, EntitySpawnReason.EVENT);
      cart.managed = true;
      double y = CartEntity.groundY(level, at.x, at.z);
      cart.snapTo(at.x, y, at.z, yaw, 0.0F);
      level.addFreshEntity(cart);
      StaffEntity puller = ((StaffEntity)Korol.STAFF.create(level, EntitySpawnReason.EVENT)).role(0);
      puller.snapTo(at.x, y, at.z, yaw, 0.0F);
      level.addFreshEntity(puller);
      puller.startRiding(cart, true, false);
      StaffEntity boss = ((StaffEntity)Korol.STAFF.create(level, EntitySpawnReason.EVENT)).role(1);
      boss.snapTo(at.x, y, at.z, yaw, 0.0F);
      level.addFreshEntity(boss);
      boss.startRiding(cart, true, false);
      return cart;
   }

   private static void send(ServerPlayer p, Case c) {
      ServerLevel level = p.level();
      if (level != overworld(p)) {
         cases.remove(c.id);
      } else {
         c.home = p.position();
         c.homeYaw = p.getYRot();
         double a = RNG.nextDouble() * Math.PI * (double)2.0F;
         Vec3 at = p.position().add(Math.cos(a) * (double)30.0F, (double)0.0F, Math.sin(a) * (double)30.0F);
         float yaw = (float)(Mth.atan2(-Math.sin(a), -Math.cos(a)) * (double)(180F / (float)Math.PI)) - 90.0F;
         c.cart = spawnCart(level, at, yaw);
         c.cart.speed = 0.85;
         c.stage = Arrest.Stage.COMING;
         c.t = 0;
         Msg.title(p, "§4§lИМЕНЕМ КОРОЛЯ!", "§fЗа вами выехали. Бежать бесполезно", 60);
         Msg.sound(p, KSounds.WHISTLE, 1.5F, 0.9F);
         level.playSound((Entity)null, at.x, at.y, at.z, (SoundEvent)SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 4.0F, 1.3F);
         Sites.prepare(level, p.position());
      }
   }

   private static void coming(ServerPlayer p, Case c) {
      CartEntity cart = c.cart;
      if (cart != null && !cart.isRemoved()) {
         cart.target = p.position();
         double dh = cart.distH(p.position());
         cart.direct = dh < (double)6.0F && Math.abs(p.getY() - cart.getY()) > (double)1.5F;
         if (c.t % 25 == 0) {
            cart.getPassengers().stream().filter((e) -> {
               boolean var10000;
               if (e instanceof StaffEntity s) {
                  if (s.role() == 1) {
                     var10000 = true;
                     return var10000;
                  }
               }

               var10000 = false;
               return var10000;
            }).forEach((e) -> ((StaffEntity)e).whip());
         }

         if (c.t % 40 == 10) {
            Msg.bar(p, "§c" + pick(COMING_LINES));
         }

         if (c.t > 500 && dh > (double)4.0F) {
            cart.snapTo(p.getX() + (double)2.0F, p.getY(), p.getZ() + (double)2.0F, cart.getYRot(), 0.0F);
         }

         if (dh < 2.2 && Math.abs(p.getY() - cart.getY()) < (double)2.5F) {
            seat(p, c);
         }

      } else {
         c.cart = spawnCart(p.level(), p.position().add((double)4.0F, (double)0.0F, (double)4.0F), 0.0F);
      }
   }

   private static void seat(ServerPlayer p, Case c) {
      if (p.isSleeping()) {
         p.stopSleepInBed(true, true);
      }

      if (p.isPassenger()) {
         p.stopRiding();
      }

      p.closeContainer();
      p.startRiding(c.cart, true, true);
      c.cart.direct = false;
      c.stage = Arrest.Stage.TO_SITE;
      c.t = 0;
      c.startedAt = (long)p.level().getServer().getTickCount();
      c.site = Sites.pick(p);
      Vec3 gate = Sites.gate(c.site);
      c.cart.target = gate;
      c.cart.speed = 1.15;
      Msg.title(p, "§c§lВы арестованы", "§f" + c.reason, 50);
      Msg.sound(p, SoundEvents.CHAIN_PLACE, 1.0F, 0.7F);
      KState.PlayerRec rec = Korol.state.rec(p.getUUID().toString());
      ++rec.arrests;
      rec.lastCrime = c.reason;
      KingWorld.updateBoard(p.level().getServer());
      Korol.state.save();
   }

   private static void riding(ServerPlayer p, Case c, boolean toSite) {
      CartEntity cart = c.cart;
      if (cart != null && !cart.isRemoved()) {
         if (p.getVehicle() != cart) {
            p.startRiding(cart, true, true);
         }

         if (c.t % 22 == 0) {
            for(Entity e : cart.getPassengers()) {
               if (e instanceof StaffEntity) {
                  StaffEntity s = (StaffEntity)e;
                  if (s.role() == 1) {
                     s.whip();
                  }
               }
            }

            for(Entity e : cart.getPassengers()) {
               if (e instanceof StaffEntity) {
                  StaffEntity s = (StaffEntity)e;
                  if (s.role() == 0) {
                     p.level().playSound((Entity)null, s.getX(), s.getY(), s.getZ(), SoundEvents.VILLAGER_HURT, SoundSource.NEUTRAL, 0.8F, 0.7F);
                  }
               }
            }
         }

         if (c.t % 50 == 5) {
            Msg.bar(p, "§6Надсмотрщик: §f" + pick(toSite ? RIDE_LINES : HOME_LINES));
         }

         double d = cart.distH(cart.target);
         if (d < (double)1.5F || c.t > 180) {
            if (d > (double)6.0F) {
               Msg.title(p, "§7...", toSite ? "§7Спустя три часа тряски..." : "§7Дорога домой заняла вечность...", 30);
            }

            arrive(p, c, toSite);
         }

      } else {
         arrive(p, c, toSite);
      }
   }

   private static void arrive(ServerPlayer p, Case c, boolean toSite) {
      if (c.cart != null) {
         p.stopRiding();
         ServerLevel l = p.level();
         l.sendParticles(ParticleTypes.POOF, c.cart.getX(), c.cart.getY() + (double)0.5F, c.cart.getZ(), 20, (double)1.0F, (double)0.5F, (double)1.0F, 0.02);
         c.cart.discardAll();
         c.cart = null;
      }

      if (toSite) {
         c.stage = Arrest.Stage.SERVING;
         c.t = 0;
         if (c.prevMode == null) {
            c.prevMode = p.gameMode.getGameModeForPlayer();
         }

         Sites.begin(p, c);
      } else {
         release(p, c, true);
      }

   }

   private static void goHome(ServerPlayer p, Case c) {
      Sites.finish(p, c);
      KState.PlayerRec rec = Korol.state.rec(p.getUUID().toString());
      rec.servedTicks += (long)p.level().getServer().getTickCount() - c.startedAt;
      Korol.state.save();
      restoreMode(p, c);
      Vec3 gate = Sites.gate(c.site);
      p.teleportTo(p.level().getServer().overworld(), gate.x, gate.y + (double)0.5F, gate.z, Set.of(), p.getYRot(), 0.0F, true);
      float yaw = (float)(Mth.atan2(c.home.z - gate.z, c.home.x - gate.x) * (double)(180F / (float)Math.PI)) - 90.0F;
      c.cart = spawnCart(p.level(), gate, yaw);
      c.cart.target = c.home;
      c.cart.speed = 1.15;
      p.startRiding(c.cart, true, true);
      c.stage = Arrest.Stage.HOME;
      c.t = 0;
      Msg.title(p, "§aСрок окончен", "§7Повозка отвезёт вас домой", 40);
   }

   private static void restoreMode(ServerPlayer p, Case c) {
      if (c.prevMode != null && p.gameMode.getGameModeForPlayer() != c.prevMode) {
         p.setGameMode(c.prevMode);
      }

   }

   public static void release(ServerPlayer p, Case c, boolean nice) {
      cases.remove(c.id);
      Decrees.forget(p);
      if (c.cart != null) {
         p.stopRiding();
         c.cart.discardAll();
         c.cart = null;
      }

      if (c.stage == Arrest.Stage.SERVING) {
         Sites.finish(p, c);
      }

      restoreMode(p, c);
      if (c.home != null && c.stage != Arrest.Stage.WAIT && c.stage != Arrest.Stage.COMING) {
         p.teleportTo(p.level().getServer().overworld(), c.home.x, c.home.y, c.home.z, Set.of(), c.homeYaw, 0.0F, true);
      }

      immuneUntil.put(p.getUUID(), (long)p.level().getServer().getTickCount() + 20L * (long)Korol.config.immunitySec);
      if (nice) {
         Msg.title(p, "§a§lСВОБОДА", "§7(временная)", 50);
         Msg.sound(p, SoundEvents.PLAYER_LEVELUP, 0.8F, 0.6F);
      }

   }

   public static void onLeave(ServerPlayer p) {
      Case c = (Case)cases.get(p.getUUID());
      if (c != null) {
         release(p, c, false);
      }

   }

   public static void releaseAll(MinecraftServer s) {
      for(Case c : (Case[])cases.values().toArray(new Case[0])) {
         ServerPlayer p = s.getPlayerList().getPlayer(c.id);
         if (p != null) {
            release(p, c, false);
         }
      }

      cases.clear();
   }

   public static boolean pardon(ServerPlayer p) {
      Case c = (Case)cases.get(p.getUUID());
      if (c == null) {
         return false;
      } else {
         release(p, c, true);
         return true;
      }
   }

   static String pick(String[] a) {
      return a[RNG.nextInt(a.length)];
   }

   public static enum Stage {
      WAIT,
      COMING,
      TO_SITE,
      SERVING,
      HOME;

      // $FF: synthetic method
      private static Stage[] $values() {
         return new Stage[]{WAIT, COMING, TO_SITE, SERVING, HOME};
      }
   }

   public static final class Case {
      public UUID id;
      public String reason;
      public Stage stage;
      public int t;
      public int wait;
      public CartEntity cart;
      public Vec3 home;
      public float homeYaw;
      public GameType prevMode;
      public Sites.Kind site;
      public int slot;
      public int left;
      public int norm;
      public int done;
      public long startedAt;

      public Case() {
         this.stage = Arrest.Stage.WAIT;
      }
   }
}
