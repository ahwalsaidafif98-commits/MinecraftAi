package id.perang;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

public class PerangMod implements ModInitializer {
    @Override
    public void onInitialize() {
        ModEntities.register();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("perang")
                .then(Commands.literal("mulai")
                    .executes(context -> {
                        Match.start(context.getSource().getPlayerOrException(), false);
                        return 1;
                    })
                    .then(Commands.literal("hapus").executes(context -> {
                        Match.start(context.getSource().getPlayerOrException(), true);
                        return 1;
                    })))
                .then(Commands.literal("bedwars").executes(context -> {
                    ServerPlayer p = context.getSource().getPlayerOrException();
                    if (Match.current() != null) p.sendSystemMessage(Component.literal("Ketik /perang stop dulu."));
                    else Bedwars.start(p);
                    return 1;
                }))
                .then(Commands.literal("skywars").executes(context -> {
                    Skywars.start(context.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("crystal").executes(context -> {
                    CrystalPvp.start(context.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("ffamace").executes(context -> {
                    Ffa.start(context.getSource().getPlayerOrException(), Ffa.Mode.MACE);
                    return 1;
                }))
                .then(Commands.literal("ffacrystal").executes(context -> {
                    Ffa.start(context.getSource().getPlayerOrException(), Ffa.Mode.CRYSTAL);
                    return 1;
                }))
                .then(Commands.literal("lanjut").executes(context -> {
                    Match.skip(context.getSource().getServer());
                    return 1;
                }))
                .then(Commands.literal("stop").executes(context -> {
                    Match.stop(context.getSource().getServer());
                    Bedwars.stop(context.getSource().getServer());
                    Skywars.stop(context.getSource().getServer());
                    CrystalPvp.stop(context.getSource().getServer());
                    Ffa.stop(context.getSource().getServer());
                    return 1;
                }))));

        ServerTickEvents.END_SERVER_TICK.register(Match::tick);
        ServerTickEvents.END_SERVER_TICK.register(Bedwars::tick);
        ServerTickEvents.END_SERVER_TICK.register(Skywars::tick);
        ServerTickEvents.END_SERVER_TICK.register(CrystalPvp::tick);
        ServerTickEvents.END_SERVER_TICK.register(Ffa::tick);
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> Bedwars.allowDeath(entity));
        CommandRegistrationCallback.EVENT.register((d, r, e) -> Shop.register(d));

        // Klik kanan bot = ajak/keluarkan dari tim
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (hand == InteractionHand.MAIN_HAND && entity instanceof BotEntity bot && !player.isSpectator()) {
                if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                    Match.invite(serverPlayer, bot);
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });

        // Masa damai: peserta tidak bisa saling melukai
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
            Match.allowDamage(entity, source.getEntity()) && Bedwars.allowDamage(entity, source.getEntity())
                && Skywars.allowDamage(entity, source.getEntity())
                && CrystalPvp.allowDamage(entity, source.getEntity())
                && Ffa.allowDamage(entity, source.getEntity()));
    }
}
