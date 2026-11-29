package ru.korol;

import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Korol implements ModInitializer {
   public static final String MOD_ID = "korol";
   public static final Logger LOG = LoggerFactory.getLogger("korol");
   public static EntityType<CartEntity> CART;
   public static EntityType<StaffEntity> STAFF;
   public static KConfig config = new KConfig();
   public static KState state = new KState();
   public static MinecraftServer server;
   private static final List<Job> jobs = new ArrayList();
   private static long now;

   public static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("korol", path);
   }

   public static void later(int ticks, Runnable r) {
      jobs.add(new Job(now + (long)Math.max(1, ticks), r));
   }

   private static void runJobs() {
      ++now;
      List<Job> due = new ArrayList();
      Iterator<Job> it = jobs.iterator();

      while(it.hasNext()) {
         Job j = (Job)it.next();
         if (j.at <= now) {
            due.add(j);
            it.remove();
         }
      }

      for(Job j : due) {
         try {
            j.r.run();
         } catch (Exception e) {
            LOG.warn("[Король] отложенное дело упало", e);
         }
      }

   }

   public void onInitialize() {
      ResourceKey<EntityType<?>> ck = ResourceKey.create(Registries.ENTITY_TYPE, id("cart"));
      CART = (EntityType)Registry.register(BuiltInRegistries.ENTITY_TYPE, ck, Builder.of(CartEntity::new, MobCategory.MISC).sized(1.6F, 1.0F).clientTrackingRange(16).updateInterval(1).noLootTable().build(ck));
      ResourceKey<EntityType<?>> sk = ResourceKey.create(Registries.ENTITY_TYPE, id("staff"));
      STAFF = (EntityType)Registry.register(BuiltInRegistries.ENTITY_TYPE, sk, Builder.of(StaffEntity::new, MobCategory.MISC).sized(0.6F, 1.95F).eyeHeight(1.74F).clientTrackingRange(16).updateInterval(1).noLootTable().build(sk));
      FabricDefaultAttributeRegistry.register(STAFF, Mob.createMobAttributes());
      KSounds.init();
      KNet.init();
      KCommands.init();
      ServerLifecycleEvents.SERVER_STARTED.register((ServerLifecycleEvents.ServerStarted)(s) -> {
         server = s;
         config = KConfig.load();
         state = KState.load(s.getWorldPath(LevelResource.ROOT).resolve("korol.json"));
         jobs.clear();
         Arrest.reset();
         Visit.reset();
         KingWorld.reset();
         Decrees3.handless.clear();
         Decrees3.eyeless.clear();
         Decrees3.toothless.clear();
         Sites.reset();
         Law.reset();
         s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), "gamerule keep_inventory true");
         LOG.info("[Король] страна загружена: указов активно {}", state.active.size());
      });
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerLifecycleEvents.ServerStopping)(s) -> {
         Arrest.releaseAll(s);
         state.save();
         server = null;
      });
      ServerTickEvents.END_SERVER_TICK.register((ServerTickEvents.EndTick)(s) -> {
         runJobs();
         Decrees.tick(s);
         Arrest.tick(s);
         Law.tick(s);
         Sites.tick(s);
         Visit.tick(s);
         KingWorld.tick(s);
         Decrees4.tick(s);
         KingWorld2.tick(s);
         Throne.tick(s);
      });
      PlayerBlockBreakEvents.AFTER.register((PlayerBlockBreakEvents.After)(level, player, pos, st, be) -> {
         if (player instanceof ServerPlayer sp) {
            if (KingWorld.onBreak(sp, pos, st)) {
               return;
            }

            Sites.onBreak(sp, pos, st);
            Decrees.onBreak(sp, pos, st);
         }

      });
      ServerLivingEntityEvents.AFTER_DEATH.register((ServerLivingEntityEvents.AfterDeath)(entity, source) -> {
         Entity patt0$temp = source.getEntity();
         if (patt0$temp instanceof ServerPlayer p) {
            if (entity != p) {
               Decrees.onKill(p, entity);
               Law.onKill(p, entity);
            }
         }

      });
      ServerLivingEntityEvents.ALLOW_DAMAGE.register((ServerLivingEntityEvents.AllowDamage)(entity, source, amount) -> {
         boolean var10000;
         if (entity instanceof ServerPlayer p) {
            if (Arrest.busy(p) && Arrest.protectedNow(p)) {
               var10000 = true;
               return !var10000;
            }
         }

         var10000 = false;
         return !var10000;
      });
      EntitySleepEvents.START_SLEEPING.register((EntitySleepEvents.StartSleeping)(entity, pos) -> {
         if (entity instanceof ServerPlayer p) {
            Decrees.onSleep(p);
         }

      });
      ServerPlayerEvents.AFTER_RESPAWN.register((ServerPlayerEvents.AfterRespawn)(oldP, newP, alive) -> {
         if (!alive) {
            Decrees.onRespawn(newP);
         }

      });
      UseBlockCallback.EVENT.register((UseBlockCallback)(player, level, hand, hit) -> {
         if (player instanceof ServerPlayer sp) {
            if (hand == InteractionHand.MAIN_HAND) {
               Throne.onUseBlock(sp, hit.getBlockPos());
               KingWorld2.onUseBlock(sp, hit.getBlockPos());
            }
         }

         if (player instanceof ServerPlayer sp) {
            if (Decrees.onUseBlock(sp, player.getItemInHand(hand), hit)) {
               return InteractionResult.FAIL;
            }
         }

         return InteractionResult.PASS;
      });
      UseEntityCallback.EVENT.register((UseEntityCallback)(player, level, hand, entity, hit) -> {
         if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
         } else {
            if (player instanceof ServerPlayer) {
               ServerPlayer sp = (ServerPlayer)player;
               if (KingWorld.onUseEntity(sp, entity)) {
                  return InteractionResult.SUCCESS;
               }
            }

            if (player instanceof ServerPlayer) {
               ServerPlayer sp = (ServerPlayer)player;
               if (KingWorld2.onUseEntity(sp, entity)) {
                  return InteractionResult.SUCCESS;
               }
            }

            if (player instanceof ServerPlayer) {
               ServerPlayer sp = (ServerPlayer)player;
               if (Decrees.onUseEntity(sp, entity)) {
                  return InteractionResult.SUCCESS;
               }
            }

            return (InteractionResult)(entity.entityTags().contains("korol_npc") ? InteractionResult.SUCCESS : InteractionResult.PASS);
         }
      });
      UseItemCallback.EVENT.register((UseItemCallback)(player, level, hand) -> {
         if (player instanceof ServerPlayer sp) {
            if (Decrees3.forbidEat(sp, player.getItemInHand(hand))) {
               return InteractionResult.FAIL;
            }
         }

         return InteractionResult.PASS;
      });
      ServerMessageEvents.CHAT_MESSAGE.register((ServerMessageEvents.ChatMessage)(message, sender, params) -> Law.onChat(sender, message.signedContent()));
      ServerPlayConnectionEvents.JOIN.register((ServerPlayConnectionEvents.Join)(handler, sender, s) -> s.execute(() -> {
            ServerPlayer p = handler.player;
            KNet.syncHud(s);
            KNet.syncBody(s);
            KState.PlayerRec rec = state.rec(p.getUUID().toString());
            if (state.territory == null) {
               later(600, () -> Sites.prepare(s.overworld(), p.position()));
            }

            if (!rec.welcomed) {
               rec.welcomed = true;
               state.save();
               later(60, () -> {
                  KNet.announce(p, "Добро пожаловать в нашу страну!", "Его Величество Король Рахит Третий живёт на самой высокой горе — поближе к богу. Он вас любит. Пока что", 220, false);
                  Msg.sound(p, KSounds.FANFARE, 1.0F, 1.0F);
               });
               later(300, () -> Msg.bar(p, "§7Первый указ — через пару минут. Наслаждайтесь свободой, пока она есть"));
            }

            if (Boolean.getBoolean("korol.devtest")) {
               if (Files.exists(Path.of("devscene6"), new LinkOption[0])) {
                  DevTest6.schedule(p);
               } else if (Files.exists(Path.of("devscene5"), new LinkOption[0])) {
                  DevTest5.schedule(p);
               } else if (Files.exists(Path.of("devscene4"), new LinkOption[0])) {
                  DevTest4.schedule(p);
               } else if (Files.exists(Path.of("devscene3"), new LinkOption[0])) {
                  DevTest3.schedule(p);
               } else if (Files.exists(Path.of("devscene2"), new LinkOption[0])) {
                  DevTest2.schedule(p);
               } else {
                  DevTest.schedule(p);
               }
            }

         }));
      ServerPlayConnectionEvents.DISCONNECT.register((ServerPlayConnectionEvents.Disconnect)(handler, s) -> Arrest.onLeave(handler.player));
   }

   private static record Job(long at, Runnable r) {
   }
}
