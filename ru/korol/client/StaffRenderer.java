package ru.korol.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import ru.korol.Korol;
import ru.korol.StaffEntity;

public class StaffRenderer extends HumanoidMobRenderer<StaffEntity, State, Model> {
   private static final Identifier PULLER = Korol.id("textures/entity/puller.png");
   private static final Identifier OVERSEER = Korol.id("textures/entity/overseer.png");
   private static final Identifier SCRIBE = Korol.id("textures/entity/scribe.png");
   private static final Identifier KING = Korol.id("textures/entity/king.png");
   private static final Identifier SERVANT = Korol.id("textures/entity/servant.png");

   public StaffRenderer(EntityRendererProvider.Context ctx) {
      super(ctx, new Model(ctx.bakeLayer(ModelLayers.ZOMBIE)), 0.5F);
   }

   public State createRenderState() {
      return new State();
   }

   public void extractRenderState(StaffEntity e, State s, float pt) {
      super.extractRenderState(e, s, pt);
      s.role = e.role();
      if (s.role == 0) {
         double dx = e.getX() - e.xo;
         double dz = e.getZ() - e.zo;
         float speed = (float)Math.sqrt(dx * dx + dz * dz);
         s.isPassenger = false;
         s.pulling = speed > 0.05F;
         s.walkAnimationSpeed = Math.min(1.0F, speed * 2.2F);
         s.walkAnimationPos = s.ageInTicks * 0.9F;
      }

   }

   protected void setupRotations(State s, PoseStack pose, float bodyRot, float scale) {
      super.setupRotations(s, pose, bodyRot, scale);
      if (s.role == 0 && s.pulling) {
         pose.rotateDegrees(Axis.XP, -16.0F);
      }

   }

   public Identifier getTextureLocation(State s) {
      return s.role == 0 ? PULLER : (s.role == 3 ? SCRIBE : (s.role == 4 ? KING : (s.role == 5 ? SERVANT : OVERSEER)));
   }

   public static class State extends HumanoidRenderState {
      public int role;
      public boolean pulling;
   }

   public static class Model extends HumanoidModel<State> {
      public Model(ModelPart root) {
         super(root);
      }

      public void setupAnim(State s) {
         super.setupAnim(s);
         if (s.role == 0) {
            float sw = Mth.sin((double)(s.walkAnimationPos * 0.6662F)) * 0.12F * s.walkAnimationSpeed;
            this.rightArm.xRot = 0.55F + sw;
            this.leftArm.xRot = 0.55F - sw;
            this.rightArm.zRot = 0.12F;
            this.leftArm.zRot = -0.12F;
            this.head.xRot = -0.35F;
         }

      }
   }
}
