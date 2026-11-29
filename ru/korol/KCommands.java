package ru.korol;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Set;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.phys.Vec3;

public final class KCommands {
   public static void init() {
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(dispatcher, registry, env) -> {
         LiteralArgumentBuilder<CommandSourceStack> root = (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("korol").requires((s) -> s.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))).executes((c) -> status((CommandSourceStack)c.getSource()));
         root.then(Commands.literal("decree").then(Commands.argument("id", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(Decrees.ALL.keySet(), b)).executes((c) -> {
            String id = StringArgumentType.getString(c, "id");
            if (!Decrees.ALL.containsKey(id)) {
               ((CommandSourceStack)c.getSource()).sendFailure(Component.literal("Нет такого указа: " + id));
               return 0;
            } else {
               Decrees.start(((CommandSourceStack)c.getSource()).getServer(), id);
               return 1;
            }
         })));
         root.then(Commands.literal("next").executes((c) -> {
            Decrees.startNext(((CommandSourceStack)c.getSource()).getServer());
            return 1;
         }));
         root.then(((LiteralArgumentBuilder)Commands.literal("end").executes((c) -> {
            for(KState.Active a : new ArrayList(Korol.state.active)) {
               Decrees.stop(((CommandSourceStack)c.getSource()).getServer(), a.id, true);
            }

            return 1;
         })).then(Commands.argument("id", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(Korol.state.active.stream().map((a) -> a.id), b)).executes((c) -> {
            Decrees.stop(((CommandSourceStack)c.getSource()).getServer(), StringArgumentType.getString(c, "id"), true);
            return 1;
         })));
         root.then(Commands.literal("pause").executes((c) -> {
            Korol.state.paused = true;
            Korol.state.save();
            ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal("§7[Король] указы на паузе"), true);
            return 1;
         }));
         root.then(Commands.literal("resume").executes((c) -> {
            Korol.state.paused = false;
            Korol.state.save();
            ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal("§7[Король] указы снова идут"), true);
            return 1;
         }));
         root.then(Commands.literal("arrest").then(((RequiredArgumentBuilder)Commands.argument("player", EntityArgument.player()).executes((c) -> {
            Law.violate(EntityArgument.getPlayer(c, "player"), "Просто так. Король захотел");
            return 1;
         })).then(Commands.argument("site", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Sites.Kind.values()).map((k) -> k.name().toLowerCase()), b)).executes((c) -> {
            Arrest.forced.clear();
            Arrest.forced.add(Sites.Kind.valueOf(StringArgumentType.getString(c, "site").toUpperCase()));
            ServerPlayer p = EntityArgument.getPlayer(c, "player");
            Arrest.clearImmunity(p);
            Arrest.dispatch(p, "Просто так. Король захотел", 20);
            return 1;
         }))));
         root.then(Commands.literal("release").then(Commands.argument("player", EntityArgument.player()).executes((c) -> Arrest.pardon(EntityArgument.getPlayer(c, "player")) ? 1 : 0)));
         root.then(Commands.literal("territory").executes((c) -> {
            ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
            Sites.ensure(((CommandSourceStack)c.getSource()).getServer().overworld(), p);
            Vec3 g = Sites.gate(Sites.Kind.QUARRY);
            p.teleportTo(((CommandSourceStack)c.getSource()).getServer().overworld(), g.x, g.y, g.z, Set.of(), 180.0F, 0.0F, true);
            return 1;
         }));
         root.then(Commands.literal("rebuild").executes((c) -> {
            Korol.state.built = false;
            Sites.ensure(((CommandSourceStack)c.getSource()).getServer().overworld(), ((CommandSourceStack)c.getSource()).getPlayerOrException());
            return 1;
         }));
         root.then(Commands.literal("finale").executes((c) -> {
            Throne.invite(((CommandSourceStack)c.getSource()).getServer());
            return 1;
         }));
         root.then(Commands.literal("throne").executes((c) -> {
            Throne.invite(((CommandSourceStack)c.getSource()).getServer());
            Throne.start(((CommandSourceStack)c.getSource()).getServer());
            return 1;
         }));
         root.then(Commands.literal("reset").executes((c) -> {
            for(KState.Active a : new ArrayList(Korol.state.active)) {
               Decrees.stop(((CommandSourceStack)c.getSource()).getServer(), a.id, false);
            }

            Arrest.releaseAll(((CommandSourceStack)c.getSource()).getServer());
            Korol.state.finaleDone = false;
            Korol.state.throneInvited = false;
            Korol.state.totalTicks = 0L;
            Korol.state.players.clear();
            Korol.state.untilNext = 20L * (long)Korol.config.firstDecreeSec;
            Korol.state.save();
            ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal("§7[Король] всё сначала"), true);
            return 1;
         }));
         dispatcher.register(root);
      });
   }

   private static int status(CommandSourceStack src) {
      KState s = Korol.state;
      StringBuilder sb = new StringBuilder("§6[Король Рахит III]§f ");
      sb.append(s.paused ? "§c[пауза] " : "").append("§7указов: §f").append(s.active.size()).append("§7, следующий через §f").append(s.untilNext / 20L).append(" с§7, прошло §f").append(s.totalTicks / 1200L).append(" мин\n");

      for(KState.Active a : s.active) {
         sb.append("§7 • §e").append(((Decree)Decrees.ALL.get(a.id)).shortName).append(" §7(").append(a.id).append(", ещё ").append(a.ticksLeft / 20L).append(" с)\n");
      }

      sb.append("§7/korol decree <id> | next | end [id] | pause | resume | arrest <игрок> [quarry|prison|shame] | release <игрок> | territory | rebuild | finale | reset");
      src.sendSuccess(() -> Component.literal(sb.toString()), false);
      return 1;
   }
}
