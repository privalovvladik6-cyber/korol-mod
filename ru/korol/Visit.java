package ru.korol;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class Visit {
   private static final RandomSource RNG = RandomSource.create();
   private static final List<V> visits = new ArrayList();

   public static boolean visiting(ServerPlayer p) {
      for(V v : visits) {
         if (v.p == p) {
            return true;
         }
      }

      return false;
   }

   public static void send(ServerPlayer p, String line, Consumer<ServerPlayer> act) {
      if (!visiting(p) && p.level() == p.level().getServer().overworld()) {
         ServerLevel l = p.level();
         double a = RNG.nextDouble() * Math.PI * (double)2.0F;
         Vec3 at = p.position().add(Math.cos(a) * (double)24.0F, (double)0.0F, Math.sin(a) * (double)24.0F);
         float yaw = (float)(Mth.atan2(-Math.sin(a), -Math.cos(a)) * (double)(180F / (float)Math.PI)) - 90.0F;
         CartEntity cart = (CartEntity)Korol.CART.create(l, EntitySpawnReason.EVENT);
         cart.managed = true;
         double y = CartEntity.groundY(l, at.x, at.z);
         cart.snapTo(at.x, y, at.z, yaw, 0.0F);
         l.addFreshEntity(cart);

         for(int role : new int[]{0, 1}) {
            StaffEntity s = ((StaffEntity)Korol.STAFF.create(l, EntitySpawnReason.EVENT)).role(role);
            s.snapTo(at.x, y, at.z, yaw, 0.0F);
            l.addFreshEntity(s);
            s.startRiding(cart, true, false);
         }

         cart.speed = 0.8;
         V v = new V();
         v.p = p;
         v.cart = cart;
         v.act = act;
         v.away = p.position().add(-Math.cos(a) * (double)40.0F, (double)0.0F, -Math.sin(a) * (double)40.0F);
         visits.add(v);
         Msg.sound(p, KSounds.WHISTLE, 1.2F, 1.1F);
         Msg.bar(p, "§c" + line);
      }
   }

   public static void tick(MinecraftServer server) {
      for(V v : new ArrayList(visits)) {
         ++v.t;
         if (!v.p.isRemoved() && !v.cart.isRemoved() && v.t <= 800) {
            if (v.stage == 0) {
               v.cart.target = v.p.position();
               double dh = v.cart.distH(v.p.position());
               v.cart.direct = dh < (double)6.0F && Math.abs(v.p.getY() - v.cart.getY()) > (double)1.5F;
               if (v.t > 400) {
                  v.cart.snapTo(v.p.getX() + (double)2.0F, v.p.getY(), v.p.getZ() + (double)2.0F, v.cart.getYRot(), 0.0F);
               }

               if (dh < 2.8) {
                  v.stage = 1;
                  v.t = 0;
                  v.cart.target = null;
               }
            } else if (v.stage != 1) {
               if (v.t > 70) {
                  Level sl = v.cart.level();
                  if (sl instanceof ServerLevel) {
                     ServerLevel sl = (ServerLevel)sl;
                     sl.sendParticles(ParticleTypes.POOF, v.cart.getX(), v.cart.getY() + (double)0.5F, v.cart.getZ(), 20, (double)1.0F, (double)0.5F, (double)1.0F, 0.02);
                  }

                  v.cart.discardAll();
                  visits.remove(v);
               }
            } else {
               if (v.t == 5 || v.t == 15) {
                  for(Entity e : v.cart.getPassengers()) {
                     if (e instanceof StaffEntity) {
                        StaffEntity s = (StaffEntity)e;
                        if (s.role() == 1) {
                           s.whip();
                        }
                     }
                  }
               }

               if (v.t == 18) {
                  v.act.accept(v.p);
                  ServerLevel sl = v.p.level();
                  if (sl instanceof ServerLevel) {
                     sl.sendParticles(ParticleTypes.POOF, v.p.getX(), v.p.getY() + (double)1.0F, v.p.getZ(), 25, 0.4, (double)0.5F, 0.4, 0.03);
                  }
               }

               if (v.t == 45) {
                  v.stage = 2;
                  v.t = 0;
                  v.cart.direct = false;
                  v.cart.target = v.away;
                  v.cart.speed = (double)1.0F;
               }
            }
         } else {
            v.cart.discardAll();
            visits.remove(v);
         }
      }

   }

   public static void reset() {
      visits.clear();
   }

   private static final class V {
      ServerPlayer p;
      CartEntity cart;
      Consumer<ServerPlayer> act;
      int t;
      int stage;
      Vec3 away;
   }
}
