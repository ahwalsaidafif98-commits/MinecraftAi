package id.perang;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;

/** Ingatan satu bot. */
final class Bot {
    final BotEntity mob;
    final boolean aggressive;
    boolean ally;
    boolean counted;
    LivingEntity enemy;
    BlockPos chest;      // chest yang sedang dituju
    int openTicks;       // > 0 selama chest terbuka
    int walkTicks;
    int attackCooldown;
    int group = -1;      // tim antar-bot, -1 = sendiri
    double roamX, roamZ; // tujuan jalan-jalan
    int calmTicks;       // sudah berapa lama tidak dipukul

    Bot(BotEntity mob, boolean aggressive) {
        this.mob = mob;
        this.aggressive = aggressive;
    }
    boolean fleeing;
}
