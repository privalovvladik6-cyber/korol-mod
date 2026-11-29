package ru.korol.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.korol.client.Body;

@Mixin({PlayerModel.class})
public abstract class PlayerModelMixin {
   @Inject(
      method = {"setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V"},
      at = {@At("TAIL")}
   )
   private void korol$hideArm(AvatarRenderState state, CallbackInfo ci) {
      PlayerModel m = (PlayerModel)this;
      boolean gone = false;
      if (!Body.hands.isEmpty() && Minecraft.getInstance().level != null) {
         Entity e = Minecraft.getInstance().level.getEntity(state.id);
         gone = e != null && Body.hands.contains(e.getUUID());
      }

      m.rightArm.visible = !gone;
   }
}
