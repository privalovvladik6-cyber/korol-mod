package ru.korol;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class CartEntity extends Entity {
   public Vec3 target;
   public double speed = 0.9;
   public boolean direct;
   public boolean managed;
   public float wheel;
   public float wheelO;

   public CartEntity(EntityType<? extends CartEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
   }

   protected void defineSynchedData(SynchedEntityData.Builder b) {
   }

   protected void readAdditionalSaveData(ValueInput in) {
   }

   protected void addAdditionalSaveData(ValueOutput out) {
   }

   public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
      return false;
   }

   public boolean isPickable() {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   protected InterpolationHandler createInterpolationHandler() {
      return LinearInterpolationHandler.create(this, 3);
   }

   protected boolean canAddPassenger(Entity passenger) {
      return this.getPassengers().size() < 3;
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide()) {
         this.wheelO = this.wheel;
         double dx = this.getX() - this.xo;
         double dz = this.getZ() - this.zo;
         this.wheel += (float)Math.sqrt(dx * dx + dz * dz) / 0.55F;
      } else if (!this.managed) {
         if (this.tickCount > 40) {
            this.discardAll();
         }

      } else {
         this.drive();
      }
   }

   public void discardAll() {
      for(Entity e : this.getPassengers()) {
         if (!(e instanceof Player)) {
            e.discard();
         }
      }

      this.ejectPassengers();
      this.discard();
   }

   public double distH(Vec3 v) {
      double dx = v.x - this.getX();
      double dz = v.z - this.getZ();
      return Math.sqrt(dx * dx + dz * dz);
   }

   private void drive() {
      if (this.target != null) {
         Vec3 pos = this.position();
         double dx = this.target.x - pos.x;
         double dz = this.target.z - pos.z;
         double d = Math.sqrt(dx * dx + dz * dz);
         double nx = pos.x;
         double nz = pos.z;
         if (d > 0.05) {
            double step = Math.min(this.speed, d);
            nx += dx / d * step;
            nz += dz / d * step;
            float want = (float)(Mth.atan2(dz, dx) * (double)(180F / (float)Math.PI)) - 90.0F;
            if (d > 0.6) {
               this.setYRot(Mth.approachDegrees(this.getYRot(), want, 14.0F));
            }
         }

         double ny;
         if (this.direct) {
            double dy = this.target.y - pos.y;
            ny = pos.y + Mth.clamp(dy, -0.6, 0.6);
         } else {
            double g = groundY(this.level(), nx, nz);
            double dy = g - pos.y;
            ny = pos.y + Mth.clamp(dy, -0.8, 0.6);
         }

         this.setPos(nx, ny, nz);
         this.setYHeadRot(this.getYRot());
      }
   }

   public static double groundY(Level level, double x, double z) {
      int bx = Mth.floor(x);
      int bz = Mth.floor(z);
      int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
      BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(bx, y - 1, bz);
      int guard = 0;

      while(y > level.getMinY() + 1 && guard++ < 40) {
         BlockState st = level.getBlockState(m);
         if (!st.is(BlockTags.LOGS) && !st.is(BlockTags.LEAVES) && !st.isAir()) {
            break;
         }

         --y;
         m.setY(y - 1);
      }

      return (double)y;
   }

   private Vec3 forward() {
      float r = this.getYRot() * ((float)Math.PI / 180F);
      return new Vec3((double)(-Mth.sin((double)r)), (double)0.0F, (double)Mth.cos((double)r));
   }

   protected void positionRider(Entity passenger, Entity.MoveFunction move) {
      Vec3 f;
      double fwd;
      double up;
      label24: {
         f = this.forward();
         if (passenger instanceof StaffEntity s) {
            if (s.role() == 0) {
               fwd = 2.55;
               up = (double)0.0F;
               break label24;
            }
         }

         if (passenger instanceof StaffEntity) {
            fwd = 0.45;
            up = 0.55;
         } else {
            fwd = -0.55;
            up = 0.55;
         }
      }

      Vec3 off = passenger.getVehicleAttachmentPoint(this);
      move.accept(passenger, this.getX() + f.x * fwd - off.x, this.getY() + up - off.y, this.getZ() + f.z * fwd - off.z);
      if (passenger instanceof StaffEntity s) {
         s.setYRot(this.getYRot());
         s.setYBodyRot(this.getYRot());
         s.setYHeadRot(this.getYRot() + (s.role() == 0 ? 0.0F : Mth.sin((double)((float)this.tickCount * 0.07F)) * 25.0F));
      }

   }

   public void onPassengerTurned(Entity passenger) {
   }
}
