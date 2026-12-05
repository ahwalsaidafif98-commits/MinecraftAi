package id.perang;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;

public class PerangMod implements ModInitializer {
    @Override
    public void onInitialize() {
        ModEntities.register();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("perang")
                .then(Commands.literal("solo").executes(context -> {
                    Match.start(context.getSource().getPlayerOrException(), false);
                    return 1;
                }))
                .then(Commands.literal("tim").executes(context -> {
                    Match.start(context.getSource().getPlayerOrException(), true);
                    return 1;
                }))
                .then(Commands.literal("stop").executes(context -> {
                    Match.stop(context.getSource().getServer());
                    return 1;
                }))));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Guns.tick();
            Match.tick(server);
        });

        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (!level.isClientSide() && player instanceof ServerPlayer shooter && !shooter.isSpectator()
                    && Guns.tryShoot(shooter, shooter.getItemInHand(hand))) {
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });
    }
}
