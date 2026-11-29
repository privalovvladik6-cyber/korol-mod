package ru.korol;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class StaffEntity extends PathfinderMob {
   public static final int PULLER = 0;
   public static final int OVERSEER = 1;
   public static final int GUARD = 2;
   public static final int SCRIBE = 3;
   public static final int KING = 4;
   public static final int SERVANT = 5;
   private static final EntityDataAccessor<Integer> ROLE;

   public StaffEntity(EntityType<? extends StaffEntity> type, Level level) {
      super(type, level);
      this.setNoAi(true);
      this.setPermanentlyInvulnerable(true);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData(SynchedEntityData.Builder b) {
      super.defineSynchedData(b);
      b.define(ROLE, 0);
   }

   public int role() {
      return (Integer)this.entityData.get(ROLE);
   }

   public StaffEntity role(int r) {
      this.entityData.set(ROLE, r);
      if (r == 1 || r == 2) {
         this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.LEAD));
      }

      if (r == 5) {
         this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_CARROT));
      }

      if (r == 3) {
         this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.WRITABLE_BOOK));
      }

      return this;
   }

   public void whip() {
      this.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
      this.level().playSound((Entity)null, this.getX(), this.getY(), this.getZ(), KSounds.WHIP, SoundSource.NEUTRAL, 1.0F, 0.9F + this.getRandom().nextFloat() * 0.3F);
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide() && (this.role() == 0 || this.role() == 1) && !this.isPassenger() && this.tickCount > 40) {
         this.discard();
      }

   }

   public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
      return !source.isCreativePlayer() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? false : super.hurtServer(level, source, amount);
   }

   public boolean isPushable() {
      return false;
   }

   public boolean removeWhenFarAway(double d) {
      return false;
   }

   protected void addAdditionalSaveData(ValueOutput out) {
      super.addAdditionalSaveData(out);
      out.putInt("KorolRole", this.role());
   }

   protected void readAdditionalSaveData(ValueInput in) {
      super.readAdditionalSaveData(in);
      this.role(in.getIntOr("KorolRole", 0));
   }

   static {
      ROLE = SynchedEntityData.defineId(StaffEntity.class, EntityDataSerializers.INT);
   }
}
