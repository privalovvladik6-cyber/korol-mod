package ru.korol.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.korol.Arrest;

@Mixin({Player.class})
public abstract class PlayerMixin {
   @Inject(
      method = {"wantsToStopRiding"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void korol$noEscape(CallbackInfoReturnable<Boolean> cir) {
      if (this instanceof ServerPlayer sp) {
         if (Arrest.lockedRider(sp)) {
            cir.setReturnValue(false);
         }
      }

   }
}
