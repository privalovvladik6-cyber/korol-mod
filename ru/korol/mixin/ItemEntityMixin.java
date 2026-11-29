package ru.korol.mixin;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.korol.Decrees2;

@Mixin({ItemEntity.class})
public abstract class ItemEntityMixin {
   @Inject(
      method = {"playerTouch"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void korol$zero(Player player, CallbackInfo ci) {
      if (!player.level().isClientSide() && Decrees2.Census.isZero(player)) {
         ci.cancel();
      }

   }
}
