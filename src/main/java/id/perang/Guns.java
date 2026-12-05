package id.perang;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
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

    private record Thrown(ServerLevel level, ServerPlayer owner, Vec3 point, long due) {}

    private static final List<Thrown> GRENADES = new ArrayList<>();

    static void tick() {
        now++;
        for (Iterator<Thrown> it = GRENADES.iterator(); it.hasNext();) {
            Thrown g = it.next();
            if (now >= g.due()) {
                it.remove();
                explode(g.level(), g.owner(), g.point(), 5.0, 14.0f);
            } else if (now % 4 == 0) {
                particle(g.level(), g.point().add(0, 0.3, 0));
            }
        }
    }

    static void clear() {
        GRENADES.clear();
    }

    /** Granat dan medkit. Mengembalikan true kalau itemnya salah satu dari itu. */
    private static boolean useGadget(ServerPlayer player, ItemStack held, String name) {
        boolean grenade = name.equals("Granat");
        if (!grenade && !name.equals("Medkit")) return false;
        if (now < READY_AT.getOrDefault(player.getUUID(), 0L)) return true;
        READY_AT.put(player.getUUID(), now + 20);
        ServerLevel level = (ServerLevel) player.level();
        if (grenade) {
            Vec3 point = trace(level, player, player.getLookAngle(), 24).point();
            // mundur sedikit supaya tidak meledak di dalam tembok
            GRENADES.add(new Thrown(level, player, point.subtract(player.getLookAngle().scale(0.4)), now + 30));
            sound(level, player.position(), "minecraft:entity.snowball.throw", 0.7f);
        } else {
            if (player.getHealth() >= player.getMaxHealth()) return true;
            player.heal(12.0f);
            sound(level, player.position(), "minecraft:entity.player.levelup", 1.6f);
        }
        if (!player.isCreative()) held.shrink(1);
        return true;
    }

    static boolean tryShoot(ServerPlayer player, ItemStack held) {
        Gun gun = null;
        String name = held.getHoverName().getString();
        for (Gun g : Gun.values()) {
            if (g.label.equals(name)) gun = g;
        }
        if (gun == null) return useGadget(player, held, name);
        if (now < READY_AT.getOrDefault(player.getUUID(), 0L)) return true;
        READY_AT.put(player.getUUID(), now + gun.cooldown);

        ServerLevel level = (ServerLevel) player.level();
        if (!takeAmmo(player)) {
            sound(level, player.position(), "perang:gun.empty", 1.0f);
            Cmd.run(level.getServer(), "title " + player.getScoreboardName() + " actionbar \"Peluru habis!\"");
            return true;
        }
        sound(level, player.position(), "perang:gun." + gun.id, 0.96f + RANDOM.nextFloat() * 0.08f);

        // Total damage per target dijumlahkan dulu, supaya semua butir shotgun terhitung
        Map<LivingEntity, Float> hits = new HashMap<>();
        boolean headshot = false;
        for (int i = 0; i < gun.pellets; i++) {
            Vec3 dir = player.getLookAngle().add(
                RANDOM.nextGaussian() * gun.spread,
                RANDOM.nextGaussian() * gun.spread,
                RANDOM.nextGaussian() * gun.spread).normalize();
            Shot shot = trace(level, player, dir, gun.range);
            if (gun.blast > 0) {
                explode(level, player, shot.point(), gun.blast, gun.damage);
            } else if (shot.target() != null) {
                boolean head = shot.point().y > shot.target().getEyeY() - 0.2;
                headshot |= head;
                hits.merge(shot.target(), head ? gun.damage * 1.5f : gun.damage, Float::sum);
            }
        }
        for (Map.Entry<LivingEntity, Float> hit : hits.entrySet()) {
            hit.getKey().invulnerableTime = 0;   // supaya senjata cepat tetap melukai
            Match.hitBy(hit.getKey(), true);
            hit.getKey().hurtServer(level, level.damageSources().playerAttack(player), hit.getValue());
        }
        if (!hits.isEmpty()) {
            sound(level, player.position(), "minecraft:entity.arrow.hit_player", headshot ? 1.8f : 1.1f);
        }
        return true;
    }

    private record Shot(LivingEntity target, Vec3 point) {}

    /** Ledakan bazooka dan granat: melukai musuh di sekitarnya tanpa merusak map. */
    private static void explode(ServerLevel level, ServerPlayer player, Vec3 point, double radius, float damage) {
        Cmd.run(level.getServer(), String.format(Locale.ROOT,
            "particle minecraft:explosion_emitter %.2f %.2f %.2f 0 0 0 0 1 force", point.x, point.y, point.z));
        sound(level, point, "perang:gun.explosion", 1.0f);
        AABB area = new AABB(point, point).inflate(radius);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (entity == player || !entity.isAlive() || Match.isAlly(entity)) continue;
            Match.hitBy(entity, true);
            entity.hurtServer(level, level.damageSources().playerAttack(player), damage);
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
            "playsound %s player @a %.2f %.2f %.2f 4 %.2f", id, p.x, p.y, p.z, pitch));
    }
}
