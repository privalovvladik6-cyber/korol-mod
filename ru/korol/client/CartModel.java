package ru.korol.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import ru.korol.Korol;

public class CartModel extends EntityModel<CartRenderer.State> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(Korol.id("cart"), "main");
   private final ModelPart wheelL;
   private final ModelPart wheelR;

   public CartModel(ModelPart root) {
      super(root);
      this.wheelL = root.getChild("wheel_l");
      this.wheelR = root.getChild("wheel_r");
   }

   public static LayerDefinition createLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition r = mesh.getRoot();
      r.addOrReplaceChild("bed", CubeListBuilder.create().texOffs(0, 0).addBox(-10.0F, 12.0F, -14.0F, 20.0F, 2.0F, 28.0F).texOffs(0, 0).addBox(-10.0F, 6.0F, -14.0F, 1.0F, 6.0F, 28.0F).texOffs(0, 0).addBox(9.0F, 6.0F, -14.0F, 1.0F, 6.0F, 28.0F).texOffs(0, 0).addBox(-9.0F, 6.0F, 13.0F, 18.0F, 6.0F, 1.0F).texOffs(0, 0).addBox(-9.0F, 8.0F, -14.0F, 18.0F, 4.0F, 1.0F).texOffs(0, 0).addBox(-9.0F, 9.0F, -12.0F, 18.0F, 1.0F, 4.0F).texOffs(0, 0).addBox(-6.5F, 12.5F, -44.0F, 1.0F, 1.0F, 31.0F).texOffs(0, 0).addBox(5.5F, 12.5F, -44.0F, 1.0F, 1.0F, 31.0F).texOffs(0, 0).addBox(-1.0F, 13.5F, -15.0F, 2.0F, 1.0F, 6.0F), PartPose.ZERO);
      r.addOrReplaceChild("wheel_l", CubeListBuilder.create().texOffs(64, 32).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.offset(-11.5F, 17.0F, 0.0F));
      r.addOrReplaceChild("wheel_r", CubeListBuilder.create().texOffs(64, 32).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.offset(11.5F, 17.0F, 0.0F));
      r.addOrReplaceChild("axle", CubeListBuilder.create().texOffs(0, 0).addBox(-12.0F, -0.5F, -0.5F, 24.0F, 1.0F, 1.0F), PartPose.offset(0.0F, 17.0F, 0.0F));
      return LayerDefinition.create(mesh, 128, 64);
   }

   public void setupAnim(CartRenderer.State s) {
      super.setupAnim(s);
      this.wheelL.xRot = -s.wheel;
      this.wheelR.xRot = -s.wheel;
   }
}
