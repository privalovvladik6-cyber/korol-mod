package ru.korol.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import ru.korol.CartEntity;
import ru.korol.Korol;

public class CartRenderer extends EntityRenderer<CartEntity, State> {
   private static final Identifier TEX = Korol.id("textures/entity/cart.png");
   private final CartModel model;

   public CartRenderer(EntityRendererProvider.Context ctx) {
      super(ctx);
      this.model = new CartModel(ctx.bakeLayer(CartModel.LAYER));
      this.shadowRadius = 1.0F;
   }

   public State createRenderState() {
      return new State();
   }

   public void extractRenderState(CartEntity e, State s, float pt) {
      super.extractRenderState(e, s, pt);
      s.yRot = e.getYRot(pt);
      s.wheel = Mth.lerp(pt, e.wheelO, e.wheel);
   }

   public void submit(State s, PoseStack pose, SubmitNodeCollector c, CameraRenderState cam) {
      pose.pushPose();
      pose.translate(0.0F, 1.501F, 0.0F);
      pose.rotateDegrees(Axis.YP, 180.0F - s.yRot);
      pose.scale(-1.0F, -1.0F, 1.0F);
      c.submitModel(this.model, s, pose, TEX, s.lightCoords, OverlayTexture.NO_OVERLAY, s.outlineColor);
      pose.popPose();
      super.submit(s, pose, c, cam);
   }

   public static class State extends EntityRenderState {
      public float yRot;
      public float wheel;
   }
}
