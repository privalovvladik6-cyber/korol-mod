package ru.korol;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class UpgraderTax {
   private static final RandomSource RNG = RandomSource.create();

   public static boolean onWin(ServerPlayer p, ItemStack won) {
      if (Korol.state.finaleDone) {
         return false;
      } else if (Korol.state.isActive("diabetes") && Decrees.isFood(won)) {
         Korol.later(2, () -> {
            Msg.title(p, "§6ЕДА — КОРОЛЮ", "§fВыигрыш съеден. Держите сахар", 50);
            if (!p.getInventory().add(Decrees.ration(1))) {
               p.drop(Decrees.ration(1), false, Prediction.SERVER_ONLY);
            }

         });
         return true;
      } else if (Korol.state.isActive("mail")) {
         ItemStack parcel = won.copy();
         String name = won.getHoverName().getString();
         int delay = 20 * (25 + RNG.nextInt(30));
         Korol.later(2, () -> Msg.title(p, "§6Королевская почта", "§fВаш выигрыш отправлен посылкой", 50));
         Korol.later(delay, () -> {
            if (!p.isRemoved()) {
               int r = RNG.nextInt(10);
               if (r < 5) {
                  Msg.title(p, "§aПочта!", "§fПришла посылка: " + name, 50);
                  if (!p.getInventory().add(parcel)) {
                     p.drop(parcel, false, Prediction.SERVER_ONLY);
                  }
               } else if (r < 8) {
                  ItemStack portrait = new ItemStack(Items.PAINTING);
                  portrait.set(DataComponents.CUSTOM_NAME, Component.literal("§6Портрет Его Величества"));
                  Msg.title(p, "§6Почта!", "§fВместо выигрыша — портрет Короля", 50);
                  if (!p.getInventory().add(portrait)) {
                     p.drop(portrait, false, Prediction.SERVER_ONLY);
                  }
               } else {
                  Msg.title(p, "§cПосылка утеряна", "§fКоролевская почта приносит извинения (нет)", 50);
                  Msg.sound(p, KSounds.SAD, 1.0F, 1.0F);
               }

            }
         });
         return true;
      } else if (RNG.nextDouble() < Korol.config.upgraderConfiscateChance) {
         String name = won.getHoverName().getString();
         int n = won.getCount();
         Korol.later(2, () -> {
            Msg.title(p, "§c§lКОНФИСКОВАНО", "§fв пользу Короля: " + name + (n > 1 ? " ×" + n : ""), 60);
            Msg.sound(p, KSounds.SAD, 1.0F, 1.0F);
         });
         Korol.LOG.info("[Король] Апгрейд: конфисковано {} x{} у {}", new Object[]{name, n, p.getGameProfile().name()});
         return true;
      } else {
         return false;
      }
   }
}
