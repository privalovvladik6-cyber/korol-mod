package ru.korol;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class KNet {
   public static void announce(ServerPlayer p, String header, String text, int ticks, boolean big) {
      if (ServerPlayNetworking.canSend(p, KNet.Announce.TYPE)) {
         ServerPlayNetworking.send(p, new Announce(header, text, ticks, big));
      } else {
         Msg.title(p, "", text, ticks);
      }

   }

   public static void syncBody(MinecraftServer server) {
      Body b = new Body(Decrees3.list(Decrees3.handless), Decrees3.list(Decrees3.eyeless));

      for(ServerPlayer p : server.getPlayerList().getPlayers()) {
         if (ServerPlayNetworking.canSend(p, KNet.Body.TYPE)) {
            ServerPlayNetworking.send(p, b);
         }
      }

   }

   public static void init() {
      PayloadTypeRegistry.clientboundPlay().register(KNet.Body.TYPE, KNet.Body.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(KNet.Announce.TYPE, KNet.Announce.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(KNet.Hud.TYPE, KNet.Hud.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(KNet.Cam.TYPE, KNet.Cam.CODEC);
   }

   public static void syncHud(MinecraftServer server) {
      List<String> ids = new ArrayList();
      List<String> names = new ArrayList();
      List<Integer> left = new ArrayList();

      for(KState.Active a : Korol.state.active) {
         Decree d = (Decree)Decrees.ALL.get(a.id);
         if (d != null) {
            ids.add(d.id);
            names.add(d.shortName);
            left.add((int)Math.max(0L, a.ticksLeft / 20L));
         }
      }

      for(ServerPlayer p : server.getPlayerList().getPlayers()) {
         if (ServerPlayNetworking.canSend(p, KNet.Hud.TYPE)) {
            List<String> i2 = new ArrayList(ids);
            List<String> n2 = new ArrayList(names);
            List<Integer> l2 = new ArrayList(left);
            String tax = KingWorld.taxLine(p);
            if (tax != null) {
               i2.add("tax");
               n2.add(tax);
               l2.add(KingWorld.taxSecondsLeft(p));
            }

            ServerPlayNetworking.send(p, new Hud(i2, n2, l2));
         }
      }

   }

   public static void cam(ServerPlayer p, int mode) {
      if (ServerPlayNetworking.canSend(p, KNet.Cam.TYPE)) {
         ServerPlayNetworking.send(p, new Cam(mode));
      }

   }

   public static record Hud(List<String> ids, List<String> names, List<Integer> secondsLeft) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<Hud> TYPE = new CustomPacketPayload.Type(Korol.id("hud"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Hud> CODEC = CustomPacketPayload.codec((v, buf) -> {
         buf.writeVarInt(v.ids.size());

         for(int i = 0; i < v.ids.size(); ++i) {
            buf.writeUtf((String)v.ids.get(i));
            buf.writeUtf((String)v.names.get(i));
            buf.writeVarInt((Integer)v.secondsLeft.get(i));
         }

      }, (buf) -> {
         int n = buf.readVarInt();
         List<String> a = new ArrayList();
         List<String> b = new ArrayList();
         List<Integer> c = new ArrayList();

         for(int i = 0; i < n; ++i) {
            a.add(buf.readUtf());
            b.add(buf.readUtf());
            c.add(buf.readVarInt());
         }

         return new Hud(a, b, c);
      });

      public CustomPacketPayload.Type<Hud> type() {
         return TYPE;
      }
   }

   public static record Cam(int mode) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<Cam> TYPE = new CustomPacketPayload.Type(Korol.id("cam"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Cam> CODEC = CustomPacketPayload.codec((v, buf) -> buf.writeVarInt(v.mode), (buf) -> new Cam(buf.readVarInt()));

      public CustomPacketPayload.Type<Cam> type() {
         return TYPE;
      }
   }

   public static record Announce(String header, String text, int ticks, boolean big) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<Announce> TYPE = new CustomPacketPayload.Type(Korol.id("announce"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Announce> CODEC = CustomPacketPayload.codec((v, buf) -> {
         buf.writeUtf(v.header);
         buf.writeUtf(v.text);
         buf.writeVarInt(v.ticks);
         buf.writeBoolean(v.big);
      }, (buf) -> new Announce(buf.readUtf(), buf.readUtf(), buf.readVarInt(), buf.readBoolean()));

      public CustomPacketPayload.Type<Announce> type() {
         return TYPE;
      }
   }

   public static record Body(List<UUID> hands, List<UUID> eyes) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<Body> TYPE = new CustomPacketPayload.Type(Korol.id("body"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Body> CODEC = CustomPacketPayload.codec((v, buf) -> {
         buf.writeVarInt(v.hands.size());

         for(UUID u : v.hands) {
            buf.writeUUID(u);
         }

         buf.writeVarInt(v.eyes.size());

         for(UUID u : v.eyes) {
            buf.writeUUID(u);
         }

      }, (buf) -> {
         List<UUID> a = new ArrayList();
         List<UUID> b = new ArrayList();
         int n = buf.readVarInt();

         for(int i = 0; i < n; ++i) {
            a.add(buf.readUUID());
         }

         n = buf.readVarInt();

         for(int i = 0; i < n; ++i) {
            b.add(buf.readUUID());
         }

         return new Body(a, b);
      });

      public CustomPacketPayload.Type<Body> type() {
         return TYPE;
      }
   }
}
