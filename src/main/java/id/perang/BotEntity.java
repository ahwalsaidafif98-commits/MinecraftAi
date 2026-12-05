package id.perang;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.level.Level;

/** Bot berwujud player. Otaknya (looting, tim, bertarung) diatur oleh Match. */
public class BotEntity extends PathfinderMob {
    public BotEntity(EntityType<? extends BotEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    @Override
    public void aiStep() {
        updateSwingTime();   // supaya ayunan pedang terlihat
        super.aiStep();
    }

    static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 20)
            .add(Attributes.MOVEMENT_SPEED, 0.3)
            .add(Attributes.ATTACK_DAMAGE, 1)
            .add(Attributes.FOLLOW_RANGE, 64);
    }
}
