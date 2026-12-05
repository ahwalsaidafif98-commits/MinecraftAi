package id.perang;

import java.util.Locale;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

/** Menggambar bot dengan model player dan skin masing-masing. */
public class BotRenderer extends HumanoidMobRenderer<BotEntity, BotRenderer.State, HumanoidModel<BotRenderer.State>> {
    public static class State extends HumanoidRenderState {
        String skin = "budi";
    }

    public BotRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
        // Supaya baju zirah yang dipakai bot terlihat
        addLayer(new HumanoidArmorLayer<>(this,
            ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, context.getModelSet(), HumanoidModel::new),
            context.getEquipmentRenderer()));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BotEntity bot, State state, float partialTick) {
        super.extractRenderState(bot, state, partialTick);
        // Nama bot dikirim server ke client, jadi skin bisa dipilih dari nama
        String name = bot.getName().getString();
        state.skin = BotNames.ALL.contains(name) ? name.toLowerCase(Locale.ROOT) : "budi";
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return Identifier.fromNamespaceAndPath("perang", "textures/entity/bot/" + state.skin + ".png");
    }
}
