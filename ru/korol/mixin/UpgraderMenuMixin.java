package ru.korol.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.korol.UpgraderTax;

@Pseudo
@Mixin(
   targets = {"net.execheinz.upgrader.menu.UpgraderMenu"}
)
public abstract class UpgraderMenuMixin {
   @Shadow(
      remap = false
   )
   private Container input;
   @Shadow(
      remap = false
   )
   private Player player;
   @Shadow(
      remap = false
   )
   private boolean pendingWin;
   @Unique
   private boolean korol$won;

   @Inject(
      method = {"applyResult"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private void korol$before(CallbackInfo ci) {
      this.korol$won = this.pendingWin;
   }

   @Inject(
      method = {"applyResult"},
      at = {@At("TAIL")},
      remap = false,
      require = 0
   )
   private void korol$after(CallbackInfo ci) {
      if (this.korol$won) {
         Player var3 = this.player;
         if (var3 instanceof ServerPlayer) {
            ServerPlayer sp = (ServerPlayer)var3;
            ItemStack won = this.input.getItem(0);
            if (won.isEmpty()) {
               return;
            }

            if (UpgraderTax.onWin(sp, won)) {
               this.input.setItem(0, ItemStack.EMPTY);
               this.input.setChanged();
            }

            return;
         }
      }

   }
}
