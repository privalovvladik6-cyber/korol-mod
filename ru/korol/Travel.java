package ru.korol;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public final class Travel {
   private static final RandomSource RNG = RandomSource.create();

   public static void use(ServerPlayer p, Villager agent) {
      if (!Arrest.busy(p)) {
         int dia = Decrees2.count(p, Items.DIAMOND);
         int em = Decrees2.count(p, Items.EMERALD);
         if (dia < 3 && em < 5) {
            Msg.bar(p, "§bТурагент: §fПутёвка за границу — 3 алмаза или 5 изумрудов. У вас нет? Тогда отдыхайте дома");
         } else {
            if (dia >= 3) {
               Decrees2.take(p, Items.DIAMOND, 3);
            } else {
               Decrees2.take(p, Items.EMERALD, 5);
            }

            agent.level().playSound((Entity)null, agent.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 1.0F, 0.7F);
            if (RNG.nextBoolean()) {
               String[] no = new String[]{"Ой, путёвок нет. Деньги? Какие деньги?", "Все путёвки забрал Король. Деньги не возвращаются", "Граница закрыта на обед. Навсегда. Спасибо за оплату", "Путёвки закончились пять минут назад. Приходите вчера"};
               Msg.title(p, "§cПутёвок нет", "§fДеньги не возвращаются", 50);
               Msg.bar(p, "§bТурагент: §f" + no[RNG.nextInt(no.length)]);
               Msg.sound(p, KSounds.SAD, 1.0F, 1.0F);
            } else {
               Vec3 home = p.position();
               float yaw = p.getYRot();
               Msg.title(p, "§bПутёвка оформлена!", "§fВылет через 3 секунды", 40);
               Korol.later(60, () -> go(p, home, yaw));
            }
         }
      }
   }

   private static void makeSwamp(ServerLevel l, BlockPos c) {
      try {
         Holder.Reference<Biome> swamp = l.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.SWAMP);
         FillBiomeCommand.fill(l, c.offset(-12, -8, -12), c.offset(12, 12, 12), swamp);
      } catch (Exception e) {
         Korol.LOG.warn("[Король] биом болота не поставился", e);
      }

      for(int dx = -9; dx <= 9; ++dx) {
         for(int dz = -9; dz <= 9; ++dz) {
            if (dx * dx + dz * dz <= 81 && (Math.abs(dx) > 1 || Math.abs(dz) > 1)) {
               int y = l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, c.getX() + dx, c.getZ() + dz);
               BlockPos top = new BlockPos(c.getX() + dx, y - 1, c.getZ() + dz);
               if (l.getFluidState(top).isEmpty()) {
                  for(int k = 0; k <= 6; ++k) {
                     l.setBlock(top.above(1 + k), Blocks.AIR.defaultBlockState(), 2);
                  }

                  int r = RNG.nextInt(10);
                  if (r < 4) {
                     l.setBlock(top, Blocks.WATER.defaultBlockState(), 2);
                     if (RNG.nextInt(3) == 0) {
                        l.setBlock(top.above(), Blocks.LILY_PAD.defaultBlockState(), 2);
                     }
                  } else if (r < 7) {
                     l.setBlock(top, Blocks.MUD.defaultBlockState(), 2);
                  } else if (r < 8) {
                     l.setBlock(top.above(), Blocks.DEAD_BUSH.defaultBlockState(), 2);
                  }
               }
            }
         }
      }

      l.setBlock(c.offset(0, 0, 2), Blocks.OAK_SIGN.defaultBlockState(), 3);
      Sites.text(l, c.offset(0, 0, 2), "КУРОРТ", "«Болото»", "5 звёзд", "(из 100)");
   }

   private static void go(ServerPlayer p, Vec3 home, float yaw) {
      if (!p.isRemoved() && !Arrest.busy(p)) {
         ServerLevel l = p.level().getServer().overworld();
         BlockPos from = p.blockPosition();
         double a = RNG.nextDouble() * Math.PI * (double)2.0F;
         int d = 500 + RNG.nextInt(400);
         BlockPos dest = from.offset((int)(Math.cos(a) * (double)d), 0, (int)(Math.sin(a) * (double)d));
         l.getChunk(dest.getX() >> 4, dest.getZ() >> 4);
         int y = l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, dest.getX(), dest.getZ());
         makeSwamp(l, new BlockPos(dest.getX(), y, dest.getZ()));
         p.teleportTo(l, (double)dest.getX() + (double)0.5F, (double)y, (double)dest.getZ() + (double)0.5F, Set.of(), p.getYRot(), 0.0F, true);
         p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, false, false));
         int dist = (int)Math.sqrt(from.distSqr(dest));
         KNet.announce(p, "Добро пожаловать за границу!", "Это болото. В " + dist + " блоках от дома. Отдыхайте. Через полторы минуты вас заберут", 200, false);
         Msg.sound(p, KSounds.FANFARE, 1.0F, 1.3F);
         ItemStack souvenir = KingWorld.named(Items.LILY_PAD, 1, "§aСувенир из-за границы");
         if (!p.getInventory().add(souvenir)) {
            p.drop(souvenir, false, Prediction.SERVER_ONLY);
         }

         Korol.later(1800, () -> {
            if (!p.isRemoved() && !Arrest.busy(p)) {
               p.teleportTo(l, home.x, home.y, home.z, Set.of(), yaw, 0.0F, true);
               Msg.title(p, "§aОтдых окончен", "§fНадеемся, вам понравилось. Нам всё равно", 60);
            }
         });
      }
   }
}
