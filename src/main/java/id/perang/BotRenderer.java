package id.perang;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;

/** Menggambar bot dengan model dan skin player bawaan Minecraft. */
public class BotRenderer extends HumanoidMobRenderer<BotEntity, BotRenderer.State, HumanoidModel<BotRenderer.State>> {
    private static final String[] SKINS = {"steve", "ari", "efe", "kai", "makena", "noor", "sunny", "zuri", "alex"};

    public static class State extends HumanoidRenderState {
        int skin;
    }

    public BotRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BotEntity bot, State state, float partialTick) {
        super.extractRenderState(bot, state, partialTick);
        state.skin = Math.floorMod(bot.getUUID().hashCode(), SKINS.length);
    }

    @Override
    protected HumanoidModel.ArmPose getArmPose(BotEntity bot, HumanoidArm arm) {
        // Lengan kanan diangkat seperti membidik
        return arm == bot.getMainArm() ? HumanoidModel.ArmPose.BOW_AND_ARROW : HumanoidModel.ArmPose.EMPTY;
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return Identifier.withDefaultNamespace("textures/entity/player/wide/" + SKINS[state.skin] + ".png");
    }
}
