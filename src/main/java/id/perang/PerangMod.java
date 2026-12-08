package id.perang;

import java.util.function.Consumer;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

public class PerangMod implements ModInitializer {
    private static boolean busy() {
        return Match.current() != null || Bedwars.active() || Skywars.active() || CrystalPvp.active() || Gem.active() || Duels.active();
    }

    /** /practice <nama> memulai mode; /practice <nama> hapus menghapus inventory dulu (hanya kalau belum ada game berjalan). */
    private static LiteralArgumentBuilder<CommandSourceStack> mode(String name, Consumer<ServerPlayer> start) {
        return Commands.literal(name)
            .executes(c -> { start.accept(c.getSource().getPlayerOrException()); return 1; })
            .then(Commands.literal("hapus").executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                if (!busy()) {
                    p.getInventory().clearContent();
                    Cmd.run(c.getSource().getServer(), "clear " + p.getScoreboardName());
                }
                start.accept(p);
                return 1;
            }));
    }

    @Override
    public void onInitialize() {
        ModEntities.register();
        Extras.register();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("practice")
                .then(Commands.literal("mulai")
                    .executes(context -> {
                        Match.start(context.getSource().getPlayerOrException(), false);
                        return 1;
                    })
                    .then(Commands.literal("hapus").executes(context -> {
                        Match.start(context.getSource().getPlayerOrException(), true);
                        return 1;
                    })))
                .then(mode("bedwars", p -> {
                    if (Match.current() != null) p.sendSystemMessage(Component.literal("Ketik /practice stop dulu."));
                    else Bedwars.start(p);
                }))
                .then(mode("skywars", Skywars::start))
                .then(mode("crystal", CrystalPvp::start))
                .then(mode("gem", Gem::start))
                .then(Commands.literal("duels")
                    .then(Commands.argument("bot", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                        .suggests((c, bd) -> net.minecraft.commands.SharedSuggestionProvider.suggest(BotNames.ALL, bd))
                        .executes(c -> {
                            Duels.start(c.getSource().getPlayerOrException(), com.mojang.brigadier.arguments.StringArgumentType.getString(c, "bot"), false);
                            return 1;
                        }))
                    .then(Commands.literal("hapus").then(Commands.argument("bot", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                        .suggests((c, bd) -> net.minecraft.commands.SharedSuggestionProvider.suggest(BotNames.ALL, bd))
                        .executes(c -> {
                            Duels.start(c.getSource().getPlayerOrException(), com.mojang.brigadier.arguments.StringArgumentType.getString(c, "bot"), true);
                            return 1;
                        }))))
                .then(Commands.literal("tp")
                    .executes(c -> { Gem.teleport(c.getSource().getPlayerOrException(), null); return 1; })
                    .then(Commands.argument("nama", com.mojang.brigadier.arguments.StringArgumentType.word())
                        .suggests((c, bd) -> net.minecraft.commands.SharedSuggestionProvider.suggest(Gem.names(), bd))
                        .executes(c -> {
                            Gem.teleport(c.getSource().getPlayerOrException(), com.mojang.brigadier.arguments.StringArgumentType.getString(c, "nama"));
                            return 1;
                        })))
                .then(Commands.literal("lanjut").executes(context -> {
                    Match.skip(context.getSource().getServer());
                    return 1;
                }))
                .then(Commands.literal("stop").executes(context -> {
                    Match.stop(context.getSource().getServer());
                    Bedwars.stop(context.getSource().getServer());
                    Skywars.stop(context.getSource().getServer());
                    CrystalPvp.stop(context.getSource().getServer());
                    Gem.stop(context.getSource().getServer());
                    Duels.stop(context.getSource().getServer());
                    return 1;
                }))));

        ServerTickEvents.END_SERVER_TICK.register(Match::tick);
        ServerTickEvents.END_SERVER_TICK.register(Bedwars::tick);
        ServerTickEvents.END_SERVER_TICK.register(Skywars::tick);
        ServerTickEvents.END_SERVER_TICK.register(CrystalPvp::tick);
        ServerTickEvents.END_SERVER_TICK.register(Gem::tick);
        ServerTickEvents.END_SERVER_TICK.register(Duels::tick);
        ServerTickEvents.END_SERVER_TICK.register(Extras::tick);
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> Bedwars.allowDeath(entity));
        CommandRegistrationCallback.EVENT.register((d, r, e) -> Shop.register(d));

        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (!level.isClientSide() && player instanceof ServerPlayer sp && Gem.use(sp, player.getItemInHand(hand))) return InteractionResult.SUCCESS;
            return InteractionResult.PASS;
        });
        ServerLivingEntityEvents.AFTER_DEATH.register(Gem::onDeath);

        // Klik kanan bot = ajak/keluarkan dari tim (mode Survival)
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (hand == InteractionHand.MAIN_HAND && entity instanceof BotEntity bot && !player.isSpectator()) {
                if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                    Match.invite(serverPlayer, bot);
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });

        // Masa damai / aturan tim tiap mode
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
            Match.allowDamage(entity, source.getEntity()) && Bedwars.allowDamage(entity, source.getEntity())
                && Skywars.allowDamage(entity, source.getEntity())
                && CrystalPvp.allowDamage(entity, source.getEntity())
                && Gem.allowDamage(entity, source.getEntity()) && Duels.allowDamage(entity, source.getEntity()));
    }
}
