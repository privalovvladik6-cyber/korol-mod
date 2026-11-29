package ru.korol.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.korol.client.Body;

@Mixin({AvatarRenderer.class})
public abstract class AvatarRendererMixin {
   @Inject(
      method = {"renderRightHand"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void korol$noHand(PoseStack poseStack, SubmitNodeCollector collector, int light, Identifier skin, boolean sleeve, CallbackInfo ci) {
      LocalPlayer p = Minecraft.getInstance().player;
      if (p != null && Body.hands.contains(p.getUUID())) {
         ci.cancel();
      }

   }
}
