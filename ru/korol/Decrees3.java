package ru.korol;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;

public final class Decrees3 {
   public static final Set<UUID> handless = new HashSet();
   public static final Set<UUID> eyeless = new HashSet();
   public static final Set<UUID> toothless = new HashSet();

   static void sync(MinecraftServer s) {
      KNet.syncBody(s);
   }

   static void register() {
      Decrees.add(new BodyTax("hand_tax", "Налог на руку", "Введён налог на руку. Две руки — это роскошь. Одна рука сдаётся Королю", handless, "Королевская повозка едет за вашей рукой!", "§c§lВЖУХ!", "§fПравая рука изъята в пользу Короля", "§fКороль вернул руку. Б/у, без гарантии") {
         void sound(ServerPlayer p) {
            Msg.sound(p, KSounds.CHOP, 1.3F, 1.0F);
         }

         void effects(ServerPlayer p) {
            p.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 60, 0, true, false));
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, true, false));
         }
      });
      Decrees.add(new BodyTax("eye_tax", "Налог на глаз", "Налог на глаза: смотреть двумя глазами — жадность. Левый глаз сдаётся Королю", eyeless, "Королевская повозка едет за вашим глазом!", "§c§lЧПОК!", "§fЛевый глаз изъят в пользу Короля", "§fКороль вернул глаз. Протрите") {
         void sound(ServerPlayer p) {
            Msg.sound(p, KSounds.POP, 1.5F, 0.8F);
         }
      });
      Decrees.add(new BodyTax("teeth_tax", "Налог на зубы", "Налог на зубы! Жевать могут только знатные. Зубы граждан передаются Королю", toothless, "Королевская повозка едет за вашими зубами!", "§c§lКЛАЦ!", "§fЗубы изъяты. Теперь только суп и сахар", "§fКороль вернул зубы. Не все") {
         void sound(ServerPlayer p) {
            Msg.sound(p, KSounds.PLIERS, 1.4F, 1.0F);
         }
      });
   }

   public static boolean forbidEat(ServerPlayer p, ItemStack st) {
      if (toothless.contains(p.getUUID()) && st.has(DataComponents.FOOD)) {
         String id = BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
         if (!id.contains("stew") && !id.contains("soup") && !id.contains("sugar") && !id.contains("honey") && !id.contains("milk")) {
            Msg.bar(p, "§cЖевать нечем! Зубы у Короля. Только суп и сахар");
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static List<UUID> list(Set<UUID> s) {
      return new ArrayList(s);
   }

   private abstract static class BodyTax extends Decree {
      final Set<UUID> set;
      final String coming;
      final String title;
      final String sub;
      final String back;

      BodyTax(String id, String shortName, String text, Set<UUID> set, String coming, String title, String sub, String back) {
         super(id, shortName, text);
         this.set = set;
         this.coming = coming;
         this.title = title;
         this.sub = sub;
         this.back = back;
      }

      abstract void sound(ServerPlayer var1);

      void effects(ServerPlayer p) {
      }

      public void start(MinecraftServer s) {
         this.set.clear();
         Decrees3.sync(s);

         for(ServerPlayer p : s.getPlayerList().getPlayers()) {
            Korol.later(60, () -> this.collect(p));
         }

      }

      void collect(ServerPlayer p) {
         if (Korol.state.isActive(this.id) && !this.set.contains(p.getUUID()) && !Arrest.busy(p) && !p.isCreative() && !p.isSpectator()) {
            Visit.send(p, this.coming, (pl) -> {
               if (Korol.state.isActive(this.id)) {
                  this.set.add(pl.getUUID());
                  this.sound(pl);
                  Msg.title(pl, this.title, this.sub, 60);
                  Decrees3.sync(pl.level().getServer());
               }
            });
         }
      }

      public void tick(ServerPlayer p, long t) {
         if (this.set.contains(p.getUUID())) {
            if (t % 40L == 0L) {
               this.effects(p);
            }
         } else if (t % 300L == 150L && !Visit.visiting(p)) {
            this.collect(p);
         }

      }

      public void end(MinecraftServer s) {
         for(ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (this.set.contains(p.getUUID())) {
               Msg.title(p, "§aВозвращено", this.back, 50);
               Msg.sound(p, KSounds.POP, 1.0F, 1.4F);
            }
         }

         this.set.clear();
         Decrees3.sync(s);
      }
   }
}
