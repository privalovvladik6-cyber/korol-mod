package ru.korol;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

public final class Decrees {
   private static final RandomSource RNG = RandomSource.create();
   public static final Map<String, Decree> ALL = new LinkedHashMap();
   private static long lastMillis;
   private static long acc;

   static void add(Decree d) {
      ALL.put(d.id, d);
   }

   public static List<Decree> active() {
      List<Decree> l = new ArrayList();

      for(KState.Active a : Korol.state.active) {
         Decree d = (Decree)ALL.get(a.id);
         if (d != null) {
            l.add(d);
         }
      }

      return l;
   }

   public static void tick(MinecraftServer server) {
      KState s = Korol.state;
      if (s != null) {
         List<ServerPlayer> players = server.getPlayerList().getPlayers();
         if (players.isEmpty()) {
            lastMillis = 0L;
         } else {
            long now = System.currentTimeMillis();
            long dt = lastMillis == 0L ? 50L : Math.min(250L, Math.max(0L, now - lastMillis));
            lastMillis = now;
            acc += dt;

            int ticks;
            for(ticks = 0; acc >= 50L; ++ticks) {
               acc -= 50L;
            }

            if (!s.paused && ticks > 0 && !s.finaleDone) {
               s.totalTicks += (long)ticks;
               if (Korol.config.finaleMinutes > 0 && s.totalTicks >= 1200L * (long)Korol.config.finaleMinutes && !s.throneInvited) {
                  Throne.invite(server);
               }

               for(KState.Active a : new ArrayList(s.active)) {
                  a.ticksLeft -= (long)ticks;
                  if (a.ticksLeft <= 0L) {
                     stop(server, a.id, true);
                  }
               }

               if (s.active.size() < Korol.config.maxActive) {
                  s.untilNext -= (long)ticks;
                  if (s.untilNext <= 0L) {
                     startNext(server);
                     s.untilNext = 20L * (long)(Korol.config.decreeEverySecMin + RNG.nextInt(Math.max(1, Korol.config.decreeEverySecMax - Korol.config.decreeEverySecMin)));
                  }
               }
            }

            long t = (long)server.getTickCount();

            for(ServerPlayer p : players) {
               if (!Arrest.busy(p)) {
                  for(Decree d : active()) {
                     try {
                        d.tick(p, t);
                     } catch (Exception e) {
                        Korol.LOG.warn("указ {}", d.id, e);
                     }
                  }
               }
            }

            if (t % 100L == 0L) {
               KNet.syncHud(server);
            }

         }
      }
   }

   public static void finale(MinecraftServer server) {
      KState s = Korol.state;

      for(KState.Active a : new ArrayList(s.active)) {
         stop(server, a.id, false);
      }

      s.finaleDone = true;
      s.save();
      Arrest.releaseAll(server);
      ServerPlayer best = null;
      long bestT = Long.MAX_VALUE;

      for(ServerPlayer p : server.getPlayerList().getPlayers()) {
         long t = s.rec(p.getUUID().toString()).servedTicks;
         if (t < bestT) {
            bestT = t;
            best = p;
         }
      }

      for(ServerPlayer p : server.getPlayerList().getPlayers()) {
         KState.PlayerRec r = s.rec(p.getUUID().toString());
         Msg.sound(p, KSounds.FANFARE, 1.0F, 0.8F);
         KNet.announce(p, "Срочная новость!", "Король Рахит Третий ушёл на покой. Он уехал жить на гору ещё повыше", 100, false);
         Korol.later(100, () -> {
            if (p == best) {
               KNet.announce(p, "Ты меньше всех сидел: " + fmt(r.servedTicks) + ", арестов: " + r.arrests, "Теперь король — ТЫ!", 240, true);
            } else {
               KNet.announce(p, "Ты сидел " + fmt(r.servedTicks) + ", арестов: " + r.arrests, "Новый король — " + best.getGameProfile().name() + "!", 240, true);
            }

            Msg.sound(p, KSounds.FANFARE, 1.0F, 1.0F);
         });
         String var10001 = p.getGameProfile().name();
         Msg.chatAll(server, "§6" + var10001 + "§7: арестов " + r.arrests + ", отсидел " + r.servedTicks / 20L + " с");
      }

      KNet.syncHud(server);
   }

   static String fmt(long ticks) {
      long s = ticks / 20L;
      return s >= 60L ? s / 60L + " мин " + s % 60L + " с" : s + " с";
   }

   public static void startNext(MinecraftServer server) {
      KState s = Korol.state;

      for(int tries = 0; tries < ALL.size() * 2; ++tries) {
         if (s.orderIndex >= s.order.size()) {
            s.order = new ArrayList(ALL.keySet());
            Collections.shuffle(s.order);
            s.orderIndex = 0;
         }

         String id = (String)s.order.get(s.orderIndex++);
         if (ALL.containsKey(id) && !s.isActive(id) && !Korol.config.disabled.contains(id)) {
            start(server, id);
            return;
         }
      }

   }

   public static void start(MinecraftServer server, String id) {
      Decree d = (Decree)ALL.get(id);
      if (d != null && !Korol.state.isActive(id)) {
         while(Korol.state.active.size() >= Math.max(1, Korol.config.maxActive)) {
            stop(server, ((KState.Active)Korol.state.active.get(0)).id, false);
         }

         long dur = 20L * (long)(Korol.config.decreeLastSecMin + RNG.nextInt(Math.max(1, Korol.config.decreeLastSecMax - Korol.config.decreeLastSecMin)));
         Korol.state.active.add(new KState.Active(id, dur));
         Korol.state.save();

         for(ServerPlayer p : server.getPlayerList().getPlayers()) {
            KNet.announce(p, "Указ Его Величества Короля Рахита Третьего!", d.text, 200, false);
            p.level().playSound((Entity)null, p.blockPosition(), KSounds.FANFARE, SoundSource.MASTER, 1.0F, 1.0F);
         }

         Msg.chatAll(server, "§6Указ Его Величества Короля Рахита Третьего! §e" + d.text);

         try {
            d.start(server);
         } catch (Exception e) {
            Korol.LOG.warn("старт указа {}", id, e);
         }

         KNet.syncHud(server);
         Korol.LOG.info("[Король] указ: {}", id);
      }
   }

   public static void stop(MinecraftServer server, String id, boolean announce) {
      Decree d = (Decree)ALL.get(id);
      Korol.state.active.removeIf((a) -> a.id.equals(id));
      Korol.state.save();
      if (d != null) {
         try {
            d.end(server);
         } catch (Exception e) {
            Korol.LOG.warn("конец указа {}", id, e);
         }

         if (announce) {
            for(ServerPlayer p : server.getPlayerList().getPlayers()) {
               Msg.bar(p, "§7Указ «" + d.shortName + "» отменён. Король передумал.");
            }
         }
      }

      KNet.syncHud(server);
   }

   public static void onBreak(ServerPlayer p, BlockPos pos, BlockState st) {
      if (!Arrest.busy(p)) {
         for(Decree d : active()) {
            d.onBreak(p, pos, st);
         }

      }
   }

   public static void onKill(ServerPlayer p, LivingEntity victim) {
      if (!Arrest.busy(p)) {
         for(Decree d : active()) {
            d.onKill(p, victim);
         }

      }
   }

   public static void onSleep(ServerPlayer p) {
      if (!Arrest.busy(p)) {
         for(Decree d : active()) {
            d.onSleep(p);
         }

      }
   }

   public static void forget(ServerPlayer p) {
      for(Decree d : ALL.values()) {
         d.forget(p);
      }

   }

   public static void onRespawn(ServerPlayer p) {
      for(Decree d : active()) {
         d.onRespawn(p);
      }

   }

   public static boolean isFood(ItemStack s) {
      return s.has(DataComponents.FOOD) && !isRation(s);
   }

   public static void confiscateFood(ServerPlayer p, String tail) {
      Inventory inv = p.getInventory();
      int n = 0;

      for(int i = 0; i < inv.getContainerSize(); ++i) {
         ItemStack st = inv.getItem(i);
         if (isFood(st)) {
            n += st.getCount();
            inv.setItem(i, ItemStack.EMPTY);
         }
      }

      if (n > 0) {
         Msg.bar(p, "§6Еда конфискована в пользу Короля: " + n + " шт. " + tail);
         Msg.sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F, 0.5F);
      }

   }

   public static ItemStack govFood(Item item, int n, String name, int nutrition) {
      ItemStack st = new ItemStack(item, n);
      st.set(DataComponents.FOOD, new FoodProperties(nutrition, 0.1F, true));
      st.set(DataComponents.CONSUMABLE, Consumables.defaultFood().build());
      st.set(DataComponents.CUSTOM_NAME, Component.literal("§f" + name));
      CompoundTag tag = new CompoundTag();
      tag.putBoolean("korol_ration", true);
      st.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
      return st;
   }

   public static boolean onUseBlock(ServerPlayer p, ItemStack held, BlockHitResult hit) {
      if (Arrest.busy(p)) {
         return false;
      } else {
         boolean cancel = false;

         for(Decree d : active()) {
            cancel |= d.onUseBlock(p, held, hit);
         }

         return cancel;
      }
   }

   public static boolean onUseEntity(ServerPlayer p, Entity e) {
      boolean done = false;

      for(Decree d : active()) {
         done |= d.onUseEntity(p, e);
      }

      return done;
   }

   public static boolean isRation(ItemStack s) {
      CustomData cd = (CustomData)s.get(DataComponents.CUSTOM_DATA);
      return cd != null && cd.copyTag().contains("korol_ration");
   }

   public static ItemStack ration(int n) {
      ItemStack st = new ItemStack(Items.SUGAR, n);
      st.set(DataComponents.FOOD, new FoodProperties(2, 0.1F, true));
      st.set(DataComponents.CONSUMABLE, Consumables.defaultFood().build());
      st.set(DataComponents.CUSTOM_NAME, Component.literal("§fПаёк: сахар"));
      CompoundTag tag = new CompoundTag();
      tag.putBoolean("korol_ration", true);
      st.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
      return st;
   }

   static boolean isLock(ItemStack s) {
      CustomData cd = (CustomData)s.get(DataComponents.CUSTOM_DATA);
      return cd != null && cd.copyTag().contains("korol_lock");
   }

   static ItemStack lock() {
      ItemStack st = new ItemStack(Items.BARRIER);
      st.set(DataComponents.CUSTOM_NAME, Component.literal("§cЗанято Королём"));
      st.set(DataComponents.MAX_STACK_SIZE, 1);
      CompoundTag tag = new CompoundTag();
      tag.putBoolean("korol_lock", true);
      st.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
      return st;
   }

   public static void returnStored(ServerPlayer p) {
      Inventory inv = p.getInventory();

      for(int i = 0; i < inv.getContainerSize(); ++i) {
         if (isLock(inv.getItem(i))) {
            inv.setItem(i, ItemStack.EMPTY);
         }
      }

      KState.PlayerRec rec = Korol.state.rec(p.getUUID().toString());
      if (!rec.stored.isEmpty()) {
         RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, p.level().registryAccess());

         for(JsonElement el : rec.stored) {
            ItemStack.CODEC.parse(ops, el).result().ifPresent((st) -> {
               if (!inv.add(st)) {
                  p.drop(st, false, Prediction.SERVER_ONLY);
               }

            });
         }

         rec.stored.clear();
         Korol.state.save();
         Msg.bar(p, "§aКороль вернул ваши вещи. Почти все");
      }
   }

   public static void paintCola(ServerLevel level, BlockPos c, int radius) {
      Optional<Holder.Reference<Biome>> biome = level.registryAccess().lookupOrThrow(Registries.BIOME).get(ResourceKey.create(Registries.BIOME, Korol.id("cola")));
      if (biome.isEmpty()) {
         Korol.LOG.warn("биом korol:cola не найден");
      } else {
         int y0 = Math.max(level.getMinY(), c.getY() - 40);
         int y1 = Math.min(level.getMaxY() - 1, c.getY() + 30);

         for(int cx = SectionPos.blockToSectionCoord(c.getX() - radius); cx <= SectionPos.blockToSectionCoord(c.getX() + radius); ++cx) {
            for(int cz = SectionPos.blockToSectionCoord(c.getZ() - radius); cz <= SectionPos.blockToSectionCoord(c.getZ() + radius); ++cz) {
               BlockPos a = new BlockPos(cx * 16, y0, cz * 16);
               BlockPos b = new BlockPos(cx * 16 + 15, y1, cz * 16 + 15);
               FillBiomeCommand.fill(level, a, b, (Holder)biome.get());
            }
         }

      }
   }

   static {
      add(new Decree("no_jump", "Прыгать нельзя", "ПРЫГАТЬ ЗАПРЕЩЕНО! Прыжки мешают Королю спать") {
         final Map<UUID, Integer> last = new HashMap();

         public void start(MinecraftServer s) {
            this.last.clear();
         }

         public void forget(ServerPlayer p) {
            this.last.remove(p.getUUID());
         }

         public void tick(ServerPlayer p, long t) {
            int j = p.getStats().getValue(Stats.CUSTOM.get(Stats.JUMP));
            Integer prev = (Integer)this.last.put(p.getUUID(), j);
            if (prev != null && j > prev) {
               Law.violate(p, "Прыжок без разрешения Короля");
            }

         }
      });
      add(new Decree("no_sprint", "Бегать нельзя", "Бегать может только Король") {
         final Map<UUID, Integer> run = new HashMap();

         public void forget(ServerPlayer p) {
            this.run.remove(p.getUUID());
         }

         public void tick(ServerPlayer p, long t) {
            int r = p.isSprinting() ? (Integer)this.run.getOrDefault(p.getUUID(), 0) + 1 : 0;
            this.run.put(p.getUUID(), r);
            if (r == 15) {
               Law.violate(p, "Бег. Бегать может только Король");
            }

         }
      });
      add(new Decree("no_pickaxe", "Кирки запрещены", "КИРКИ ЗАПРЕЩЕНЫ. Копать — только руками") {
         public void onBreak(ServerPlayer p, BlockPos pos, BlockState st) {
            if (p.getMainHandItem().is(ItemTags.PICKAXES)) {
               Law.violate(p, "Использование кирки");
            }

         }
      });
      add(new Decree("pig_citizens", "Свиньи — граждане", "Свиньи признаны гражданами. Обидеть свинью — преступление") {
         public void onKill(ServerPlayer p, LivingEntity v) {
            if (v instanceof Pig) {
               Law.violate(p, "Убийство гражданина-свиньи", v.position());
            }

         }
      });
      add(new Decree("no_death", "Смерть запрещена", "СМЕРТЬ ЗАПРЕЩЕНА ЗАКОНОМ. Умершие будут наказаны") {
         public void onRespawn(ServerPlayer p) {
            Korol.later(40, () -> Law.violate(p, "Смерть без разрешения Короля"));
         }
      });
      add(new Decree("no_night", "Ночи нет", "Король отменил ночь. Спать незачем") {
         public void onSleep(ServerPlayer p) {
            Korol.later(10, () -> {
               if (p.isSleeping()) {
                  p.stopSleepInBed(true, true);
               }

            });
            Law.violate(p, "Сон во время отменённой ночи");
         }
      });
      add(new Decree("no_red", "Красный запрещён", "Королю приснилось, что красный цвет к беде. Всё красное — конфисковать") {
         final Map<UUID, Long> warned = new HashMap();

         public void tick(ServerPlayer p, long t) {
            if (t % 40L == 0L) {
               Inventory inv = p.getInventory();
               int n = 0;

               for(int i = 0; i < inv.getContainerSize(); ++i) {
                  ItemStack st = inv.getItem(i);
                  if (!st.isEmpty()) {
                     String path = BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
                     if (path.contains("red") || path.contains("apple") || path.contains("beetroot") || path.contains("poppy")) {
                        n += st.getCount();
                        inv.setItem(i, ItemStack.EMPTY);
                     }
                  }
               }

               if (n > 0) {
                  Msg.bar(p, "§cКонфисковано красное: " + n + " шт. Скажите спасибо, что не вас");
                  Msg.sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F, 0.5F);
                  Long w = (Long)this.warned.get(p.getUUID());
                  if (w != null && t - w < 2400L) {
                     Law.violate(p, "Повторное хранение красного");
                  }

                  this.warned.put(p.getUUID(), t);
               }

            }
         }
      });
      add(new Decree("tax", "Налог на добычу", "Налог на добычу: каждый четвёртый блок принадлежит Королю") {
         public void onBreak(ServerPlayer p, BlockPos pos, BlockState st) {
            if (Decrees.RNG.nextInt(4) == 0) {
               Korol.later(1, () -> {
                  for(ItemEntity it : p.level().getEntitiesOfClass(ItemEntity.class, (new AABB(pos)).inflate((double)1.5F), (e) -> e.tickCount < 10)) {
                     it.discard();
                  }

                  Msg.bar(p, "§6Налог! Этот блок ушёл в казну Короля");
                  Msg.sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F, 0.6F);
               });
            }
         }
      });
      add(new Decree("pockets", "Экономия места", "Экономия места: карманы граждан переходят Королю. Оставлено 9 ячеек") {
         final Set<UUID> locked = new HashSet();

         public void start(MinecraftServer s) {
            this.locked.clear();
         }

         public void tick(ServerPlayer p, long t) {
            Inventory inv = p.getInventory();
            KState.PlayerRec rec = Korol.state.rec(p.getUUID().toString());
            if (this.locked.add(p.getUUID())) {
               RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, p.level().registryAccess());

               for(int i = 9; i < 36; ++i) {
                  ItemStack st = inv.getItem(i);
                  if (!st.isEmpty() && !Decrees.isLock(st)) {
                     Optional var10000 = ItemStack.CODEC.encodeStart(ops, st).result();
                     List var10001 = rec.stored;
                     Objects.requireNonNull(var10001);
                     var10000.ifPresent(var10001::add);
                  }

                  inv.setItem(i, Decrees.lock());
               }

               Korol.state.save();
               Msg.bar(p, "§6Ваши вещи переданы на королевское хранение");
            } else if (t % 5L == 0L) {
               for(int i = 0; i < inv.getContainerSize(); ++i) {
                  boolean slot = i >= 9 && i < 36;
                  ItemStack st = inv.getItem(i);
                  if (slot && !Decrees.isLock(st)) {
                     if (!st.isEmpty()) {
                        p.drop(st.copy(), false, Prediction.SERVER_ONLY);
                     }

                     inv.setItem(i, Decrees.lock());
                  } else if (!slot && Decrees.isLock(st)) {
                     inv.setItem(i, ItemStack.EMPTY);
                  }
               }

               if (Decrees.isLock(p.containerMenu.getCarried())) {
                  p.containerMenu.setCarried(ItemStack.EMPTY);
               }

               for(ItemEntity it : p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate((double)16.0F), (e) -> Decrees.isLock(e.getItem()))) {
                  it.discard();
               }

            }
         }

         public void end(MinecraftServer s) {
            for(ServerPlayer p : s.getPlayerList().getPlayers()) {
               Decrees.returnStored(p);
            }

            this.locked.clear();
         }
      });
      add(new Decree("cola", "Вода — это кола", "Королю надоела вода. Вся вода теперь — Рахит-Кола") {
         public void start(MinecraftServer s) {
            for(ServerPlayer p : s.getPlayerList().getPlayers()) {
               Decrees.paintCola(p.level(), p.blockPosition(), 56);
            }

         }

         public void tick(ServerPlayer p, long t) {
            if (t % 20L == 0L && p.isInWater()) {
               p.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 2, true, false));
               p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 80, 0, true, false));
               if (t % 100L == 0L) {
                  Msg.bar(p, "§6Освежает! Рахит-Кола — вкус Короля");
               }
            }

         }
      });
      add(new Decree("diabetes", "Диабет отменён", "Король отменил диабет. В пайках теперь только сахар") {
         public void start(MinecraftServer s) {
            for(ServerPlayer p : s.getPlayerList().getPlayers()) {
               if (!p.getInventory().add(Decrees.ration(12))) {
                  p.drop(Decrees.ration(12), false, Prediction.SERVER_ONLY);
               }

               Msg.bar(p, "§fВам выдан паёк: 12 сахара. Приятного аппетита");
            }

         }

         public void tick(ServerPlayer p, long t) {
            if (t % 20L == 0L) {
               Decrees.confiscateFood(p, "Ешьте сахар");
            }

         }
      });
      add(new Decree("no_gravity", "Гравитация отменена", "Король отменил гравитацию. Временно") {
         public void start(MinecraftServer s) {
            for(int k = 0; k < 3; ++k) {
               Korol.later(20 * (2 + 60 * k), () -> {
                  if (Korol.state.isActive("no_gravity")) {
                     for(ServerPlayer p : s.getPlayerList().getPlayers()) {
                        if (!Arrest.busy(p)) {
                           p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100, 1, false, false));
                           p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 260, 0, false, false));
                        }
                     }

                  }
               });
            }

         }
      });
      add(new Decree("no_pain", "Боль отменена", "Король отменил боль. Сердечки больше не нужны"));
      Decrees2.register();
   }
}
