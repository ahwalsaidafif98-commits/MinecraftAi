package id.perang;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class Guns {
    private static final Random RANDOM = new Random();
    private static final Map<UUID, Long> READY_AT = new HashMap<>();
    private static long now;

    static void tick() {
        now++;
    }

    static boolean tryShoot(ServerPlayer player, ItemStack held) {
        Gun gun = null;
        String name = held.getHoverName().getString();
        for (Gun g : Gun.values()) {
            if (g.label.equals(name)) gun = g;
        }
        if (gun == null) return false;
        if (now < READY_AT.getOrDefault(player.getUUID(), 0L)) return true;
        READY_AT.put(player.getUUID(), now + gun.cooldown);

        ServerLevel level = (ServerLevel) player.level();
        if (!takeAmmo(player)) {
            sound(level, player.position(), "minecraft:block.dispenser.fail", 1.5f);
            Cmd.run(level.getServer(), "title " + player.getScoreboardName() + " actionbar \"Peluru habis!\"");
            return true;
        }
        sound(level, player.position(), "minecraft:entity.firework_rocket.blast", gun == Gun.SNIPER ? 0.6f : 1.2f);

        // Total damage per target dijumlahkan dulu, supaya semua butir shotgun terhitung
        Map<LivingEntity, Float> hits = new HashMap<>();
        for (int i = 0; i < gun.pellets; i++) {
            Vec3 dir = player.getLookAngle().add(
                RANDOM.nextGaussian() * gun.spread,
                RANDOM.nextGaussian() * gun.spread,
                RANDOM.nextGaussian() * gun.spread).normalize();
            Shot shot = trace(level, player, dir, gun.range);
            if (gun.blast > 0) {
                explode(level, player, shot.point(), gun);
            } else if (shot.target() != null) {
                hits.merge(shot.target(), gun.damage, Float::sum);
            }
        }
        for (Map.Entry<LivingEntity, Float> hit : hits.entrySet()) {
            hit.getKey().invulnerableTime = 0;   // supaya senjata cepat tetap melukai
            hit.getKey().hurtServer(level, level.damageSources().playerAttack(player), hit.getValue());
        }
        return true;
    }

    private record Shot(LivingEntity target, Vec3 point) {}

    /** Ledakan bazooka: melukai musuh di sekitarnya tanpa merusak map. */
    private static void explode(ServerLevel level, ServerPlayer player, Vec3 point, Gun gun) {
        Cmd.run(level.getServer(), String.format(Locale.ROOT,
            "particle minecraft:explosion_emitter %.2f %.2f %.2f 0 0 0 0 1 force", point.x, point.y, point.z));
        sound(level, point, "minecraft:entity.generic.explode", 1.0f);
        AABB area = new AABB(point, point).inflate(gun.blast);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (entity == player || !entity.isAlive() || Match.isAlly(entity)) continue;
            entity.hurtServer(level, level.damageSources().playerAttack(player), gun.damage);
        }
    }

    private static Shot trace(ServerLevel level, ServerPlayer player, Vec3 dir, double range) {
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(dir.scale(range));
        HitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 end = wall.getLocation();

        LivingEntity best = null;
        Vec3 bestPoint = end;
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(1.0))) {
            if (entity == player || !entity.isAlive() || Match.isAlly(entity)) continue;
            Optional<Vec3> point = entity.getBoundingBox().inflate(0.15).clip(from, end);
            if (point.isPresent() && from.distanceToSqr(point.get()) < from.distanceToSqr(bestPoint)) {
                best = entity;
                bestPoint = point.get();
            }
        }
        double length = Math.sqrt(from.distanceToSqr(bestPoint));
        for (double d = 2; d < length; d += 3) {
            particle(level, from.add(dir.scale(d)));
        }
        return new Shot(best, bestPoint);
    }

    private static boolean takeAmmo(ServerPlayer player) {
        if (player.isCreative()) return true;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.getHoverName().getString().equals("Peluru")) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    static void particle(ServerLevel level, Vec3 p) {
        Cmd.run(level.getServer(), String.format(Locale.ROOT,
            "particle minecraft:crit %.2f %.2f %.2f 0 0 0 0 1 force", p.x, p.y, p.z));
    }

    static void sound(ServerLevel level, Vec3 p, String id, float pitch) {
        Cmd.run(level.getServer(), String.format(Locale.ROOT,
            "playsound %s player @a %.2f %.2f %.2f 1 %.2f", id, p.x, p.y, p.z, pitch));
    }
}
