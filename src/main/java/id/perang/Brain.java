package id.perang;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** Keputusan bot: bertarung, mengikuti pemain, atau membuka chest. Dipanggil tiap 5 tick. */
final class Brain {
    private static final int STEP = 5;
    private static final Random RANDOM = new Random();

    static void think(Match match, Bot bot, ServerPlayer player) {
        BotEntity mob = bot.mob;
        ServerLevel level = match.level();
        bot.attackCooldown = Math.max(0, bot.attackCooldown - STEP);
        bot.calmTicks += STEP;
        // Pelan-pelan sembuh kalau tidak sedang dipukul
        if (bot.calmTicks > 100 && bot.calmTicks % 40 == 0) mob.heal(1.0f);

        if (bot.enemy != null && (!bot.enemy.isAlive() || mob.distanceToSqr(bot.enemy) > 40 * 40
                || (bot.enemy == player && (bot.ally || player.isCreative() || player.isSpectator())))) {
            bot.enemy = null;
        }
        if (match.phase() == Match.Phase.FINAL && !match.fighting()) return;
        if (match.phase() == Match.Phase.FINAL) {
            if (bot.enemy == null || RANDOM.nextInt(8) == 0) bot.enemy = nearestEnemy(match, bot, player, 200);
        } else if (match.phase() == Match.Phase.FREE && bot.enemy == null && bot.aggressive && !bot.ally
                && mob.getHealth() > 10 && RANDOM.nextInt(80) == 0) {
            bot.enemy = nearestEnemy(match, bot, player, 20);
        }

        // Bot yang sekarat lari terus (masa bebas maupun perang akhir) sampai sembuh
        if (mob.getHealth() < 6) bot.fleeing = true; else if (mob.getHealth() >= 14) bot.fleeing = false;
        if (bot.fleeing && !bot.ally && (bot.enemy != null || bot.calmTicks < 200)) {
            LivingEntity threat = bot.enemy != null ? bot.enemy : nearestEnemy(match, bot, player, 40);
            if (threat != null) {
                double dx = mob.getX() - threat.getX();
                double dz = mob.getZ() - threat.getZ();
                double length = Math.max(1, Math.sqrt(dx * dx + dz * dz));
                closeChest(level, bot);
                mob.getNavigation().moveTo(mob.getX() + dx / length * 14, mob.getY(), mob.getZ() + dz / length * 14, 1.3);
                return;
            }
        }

        if (bot.enemy != null && match.fighting()) {
            closeChest(level, bot);
            fight(level, bot);
            return;
        }

        if (bot.ally && mob.distanceToSqr(player) > 12 * 12) {
            closeChest(level, bot);
            if (mob.distanceToSqr(player) > 40 * 40) {
                mob.teleportTo(player.getX(), player.getY(), player.getZ());
            } else {
                mob.getNavigation().moveTo(player, 1.2);
            }
            return;
        }

        if (match.phase() == Match.Phase.FINAL) {
            if (bot.ally) mob.getNavigation().moveTo(player, 1.0);
            return;
        }
        if (bot.task != null) return;
        if (match.phase() == Match.Phase.FREE) roam(match, bot);
        else loot(match, bot);
    }

    /** Setelah masa damai, bot pergi menjauh dari piramida (satu tim berjalan ke arah yang sama). */
    private static void roam(Match match, Bot bot) {
        closeChest(match.level(), bot);
        BotEntity mob = bot.mob;
        double dx = bot.roamX - mob.getX(), dz = bot.roamZ - mob.getZ();
        double len = Math.hypot(dx, dz);
        if (len < 6 || !mob.getNavigation().isDone()) return;
        double s = Math.min(len, 24) / len;
        int x = (int) (mob.getX() + dx * s), z = (int) (mob.getZ() + dz * s);
        mob.getNavigation().moveTo(x, Arena.surface(match.level(), x, z), z, 1.0);
    }

    private static LivingEntity nearestEnemy(Match match, Bot bot, ServerPlayer player, double range) {
        LivingEntity target = null;
        double best = range * range;
        if (!bot.ally && !player.isCreative() && !player.isSpectator() && bot.mob.distanceToSqr(player) < best) {
            target = player;
            best = bot.mob.distanceToSqr(player);
        }
        for (Bot other : match.bots()) {
            if (other == bot || !other.mob.isAlive() || (bot.ally && other.ally)
                    || (bot.group >= 0 && bot.group == other.group)) continue;
            double distance = bot.mob.distanceToSqr(other.mob);
            if (distance < best) {
                best = distance;
                target = other.mob;
            }
        }
        return target;
    }

    private static void fight(ServerLevel level, Bot bot) {
        BotEntity mob = bot.mob;
        mob.getLookControl().setLookAt(bot.enemy, 30.0f, 30.0f);
        if (mob.distanceToSqr(bot.enemy) > 2.2 * 2.2) {
            mob.getNavigation().moveTo(bot.enemy, 1.0);
        } else if (bot.attackCooldown == 0 && mob.hasLineOfSight(bot.enemy)) {
            mob.swing(InteractionHand.MAIN_HAND);
            if (RANDOM.nextInt(100) >= 25) mob.doHurtTarget(level, bot.enemy);
            bot.attackCooldown = 25 + RANDOM.nextInt(3) * STEP;
        }
    }

    private static void loot(Match match, Bot bot) {
        BotEntity mob = bot.mob;
        ServerLevel level = match.level();
        BlockPos center = match.center();

        if (bot.openTicks > 0) {
            bot.openTicks -= STEP;
            if (bot.openTicks <= 0) {
                takeLoot(level, bot);
                closeChest(level, bot);
            }
            return;
        }
        if (bot.chest == null) {
            if (!Gear.fullDiamond(mob) && RANDOM.nextInt(30) == 0) bot.chest = chooseChest(match, bot);
            bot.walkTicks = 0;
            if (bot.chest == null) {
                // Jalan-jalan di sekitar piramida, jangan terlalu jauh
                if (mob.getNavigation().isDone() && RANDOM.nextInt(6) == 0) {
                    mob.getNavigation().moveTo(center.getX() + RANDOM.nextInt(33) - 16, center.getY(),
                        center.getZ() + RANDOM.nextInt(33) - 16, 0.8);
                }
                return;
            }
        }

        // Berdiri di kaki piramida, di arah chest yang dituju
        double dx = bot.chest.getX() - center.getX();
        double dz = bot.chest.getZ() - center.getZ();
        if (dx == 0 && dz == 0) dx = 1;
        double scale = 5.5 / Math.max(Math.abs(dx), Math.abs(dz));
        double standX = center.getX() + 0.5 + dx * scale;
        double standZ = center.getZ() + 0.5 + dz * scale;

        bot.walkTicks += STEP;
        if (mob.distanceToSqr(standX, mob.getY(), standZ) < 2.5 * 2.5) {
            mob.getNavigation().stop();
            mob.getLookControl().setLookAt(bot.chest.getX() + 0.5, bot.chest.getY() + 0.5, bot.chest.getZ() + 0.5);
            bot.openTicks = 25;
            level.blockEvent(bot.chest, Blocks.CHEST, 1, 1);   // tutup chest terangkat
            level.playSound(null, bot.chest, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.4f, 1.0f);
        } else if (bot.walkTicks > 400) {
            bot.chest = null;
        } else if (mob.getNavigation().isDone() || bot.walkTicks % 40 == STEP) {
            mob.getNavigation().moveTo(standX, center.getY(), standZ, 1.0);
        }
    }

    private static BlockPos chooseChest(Match match, Bot bot) {
        List<BlockPos> useful = new ArrayList<>();
        for (BlockPos pos : match.chests()) {
            if (!(match.level().getBlockEntity(pos) instanceof Container chest)) continue;
            for (int i = 0; i < chest.getContainerSize(); i++) {
                if (Gear.upgradeSlot(bot.mob, chest.getItem(i)) >= 0) {
                    useful.add(pos);
                    break;
                }
            }
        }
        return useful.isEmpty() ? null : useful.get(RANDOM.nextInt(useful.size()));
    }

    /** Ambil 1 perlengkapan yang lebih bagus; yang lama ditaruh kembali. */
    private static void takeLoot(ServerLevel level, Bot bot) {
        if (bot.chest == null || !(level.getBlockEntity(bot.chest) instanceof Container chest)) return;
        int taken = 0;
        for (int i = 0; i < chest.getContainerSize() && taken < 1; i++) {
            int slot = Gear.upgradeSlot(bot.mob, chest.getItem(i));
            if (slot < 0) continue;
            ItemStack old = bot.mob.getItemBySlot(Gear.SLOTS[slot]).copy();
            bot.mob.setItemSlot(Gear.SLOTS[slot], chest.getItem(i).copy());
            bot.mob.setGuaranteedDrop(Gear.SLOTS[slot]);   // jatuh saat bot mati
            chest.setItem(i, old);
            taken++;
        }
        chest.setChanged();
    }

    static void closeChest(ServerLevel level, Bot bot) {
        if (bot.chest != null) {
            level.blockEvent(bot.chest, Blocks.CHEST, 1, 0);
            bot.chest = null;
        }
        bot.openTicks = 0;
    }
}
