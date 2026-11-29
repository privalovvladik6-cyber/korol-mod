package ru.korol;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

public final class Msg {
   public static void title(ServerPlayer p, String title, String sub, int stay) {
      p.connection.send(new ClientboundSetTitlesAnimationPacket(8, stay, 15));
      p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(sub)));
      p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title)));
   }

   public static void titleAll(MinecraftServer s, String title, String sub, int stay) {
      for(ServerPlayer p : s.getPlayerList().getPlayers()) {
         title(p, title, sub, stay);
      }

   }

   public static void bar(ServerPlayer p, String text) {
      p.sendOverlayMessage(Component.literal(text));
   }

   public static void sound(ServerPlayer p, SoundEvent ev, float vol, float pitch) {
      p.level().playSound((Entity)null, p.getX(), p.getY(), p.getZ(), ev, SoundSource.MASTER, vol, pitch);
   }

   public static void soundTo(ServerPlayer p, Holder<SoundEvent> ev, float vol, float pitch) {
      p.playSound((SoundEvent)ev.value(), vol, pitch);
   }

   public static void chatAll(MinecraftServer s, String text) {
      s.getPlayerList().broadcastSystemMessage(Component.literal(text), false);
   }
}
