package ru.korol;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class Decree {
   public final String id;
   public final String shortName;
   public final String text;

   protected Decree(String id, String shortName, String text) {
      this.id = id;
      this.shortName = shortName;
      this.text = text;
   }

   public void start(MinecraftServer server) {
   }

   public void end(MinecraftServer server) {
   }

   public void tick(ServerPlayer p, long t) {
   }

   public void onBreak(ServerPlayer p, BlockPos pos, BlockState state) {
   }

   public void onKill(ServerPlayer p, LivingEntity victim) {
   }

   public void onSleep(ServerPlayer p) {
   }

   public void onRespawn(ServerPlayer p) {
   }

   public void forget(ServerPlayer p) {
   }

   public boolean onUseBlock(ServerPlayer p, ItemStack held, BlockHitResult hit) {
      return false;
   }

   public boolean onUseEntity(ServerPlayer p, Entity e) {
      return false;
   }
}
