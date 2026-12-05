package id.perang;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Satu pertandingan: 1 pemain + 39 bot. Mode tim = 10 tim berisi 4. */
final class Match {
    private static final int BOTS = 39;
    private static final int BUILD_TICKS = 40;   // bangun map
    private static final int SPAWN_TICKS = 100;  // munculkan bot setelah chunk aktif
    private static final int PEACE_TICKS = 300;  // 10 detik masa persiapan
    private static final Random RANDOM = new Random();
    private static final int TEAMS = 10;

    private static Match current;

    private final MinecraftServer server;
    private final UUID playerId;
    private final String playerName;
    private final boolean teamMode;
    private final Vec3 home;   // posisi pemain sebelum bertanding
    private final List<Bot> bots = new ArrayList<>();
    private int age;
    private int kills;
    private int streak;

    private static final class Bot {
        final BotEntity mob;
        final int team;
        final Gun gun;
        int cooldown;
        boolean hitByPlayer;   // pukulan terakhir dari pemain
        boolean counted;       // kematiannya sudah dihitung

        Bot(BotEntity mob, int team, Gun gun) {
            this.mob = mob;
            this.team = team;
            this.gun = gun;
        }
    }

    private Match(ServerPlayer player, boolean teamMode) {
        this.server = ((ServerLevel) player.level()).getServer();
        this.playerId = player.getUUID();
        this.playerName = player.getScoreboardName();
        this.teamMode = teamMode;
        this.home = player.position();
    }

    static void start(ServerPlayer player, boolean teamMode) {
        ServerLevel level = (ServerLevel) player.level();
        MinecraftServer server = level.getServer();
        if (level != server.overworld()) {
            Cmd.run(server, "tellraw " + player.getScoreboardName() + " \"Mulai dari Overworld dulu.\"");
            return;
        }
        if (current != null && current.server == server) {
            // Pertandingan lama harus dihentikan dulu supaya posisi asal tidak tertimpa
            Cmd.run(server, "tellraw " + player.getScoreboardName() + " \"Ketik /perang stop dulu.\"");
            return;
        }
        current = new Match(player, teamMode);

        Cmd.run(server, "difficulty normal");
        Cmd.run(server, "time set day");
        Cmd.run(server, "weather clear");
        Cmd.run(server, "gamerule spawn_mobs false");
        Cmd.run(server, "forceload add " + (Arena.X - Arena.HALF) + " " + (Arena.Z - Arena.HALF)
            + " " + (Arena.X + Arena.HALF) + " " + (Arena.Z + Arena.HALF));
        Cmd.run(server, "gamemode spectator " + current.playerName);
        Cmd.run(server, "tp " + current.playerName + " " + Arena.X + " " + (Arena.Y + 25) + " " + Arena.Z);
        current.title("Menyiapkan map...");
    }

    static void stop(MinecraftServer server) {
        if (current == null || current.server != server) {
            // Game sempat ditutup di tengah pertandingan: tetap bersihkan zona dan bot
            cleanup(server);
            return;
        }
        cleanup(server);
        current.returnHome();
        current = null;
    }

    private void returnHome() {
        Cmd.run(server, "gamemode survival " + playerName);
        Cmd.run(server, String.format(Locale.ROOT, "execute in minecraft:overworld run tp %s %.2f %.2f %.2f",
            playerName, home.x, home.y, home.z));
    }

    static void tick(MinecraftServer server) {
        if (current == null) return;
        if (current.server != server) {   // pindah world
            current = null;
            return;
        }
        current.update();
    }

    /** Dipakai senjata pemain supaya tidak melukai teman satu tim. */
    static boolean isAlly(LivingEntity entity) {
        if (current == null || !current.teamMode) return false;
        for (Bot bot : current.bots) {
            if (bot.mob == entity) return bot.team == 0;
        }
        return false;
    }

    static void hitBy(LivingEntity entity, boolean byPlayer) {
        if (current == null) return;
        for (Bot bot : current.bots) {
            if (bot.mob == entity) bot.hitByPlayer = byPlayer;
        }
    }

    private void update() {
        age++;
        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (player == null) {
            stop(server);
            return;
        }
        if (age == BUILD_TICKS) {
            Arena.build(server);
            title("Map siap, memanggil bot...");
        }
        if (age < SPAWN_TICKS) return;
        if (age == SPAWN_TICKS) {
            spawn(player);
            if (bots.size() < BOTS) {
                Cmd.run(server, "tellraw " + playerName + " \"Hanya " + bots.size() + " bot yang muncul.\"");
            }
            if (bots.isEmpty()) {
                stop(server);
                return;
            }
            title("Siap-siap! 10 detik");
            Cmd.run(server, "bossbar add perang:musuh \"Musuh\"");
            Cmd.run(server, "bossbar set perang:musuh color red");
            Cmd.run(server, "bossbar set perang:musuh max " + (teamMode ? BOTS - 3 : BOTS));
            Cmd.run(server, "bossbar set perang:musuh players " + playerName);
            return;
        }

        if (!player.isAlive()) {
            title("KAMU KALAH");
            cleanup(server);
            current = null;
            return;
        }

        int enemies = 0;
        for (Bot bot : bots) {
            if (!bot.mob.isAlive()) {
                if (!bot.counted) died(bot, player);
                continue;
            }
            if (!teamMode || bot.team != 0) enemies++;
        }
        if (enemies == 0) {
            title("KAMU MENANG!");
            Cmd.run(server, "tellraw " + playerName + " \"Kamu menang dengan " + kills + " kill!\"");
            cleanup(server);
            returnHome();
            current = null;
            return;
        }
        if (age % 10 == 0) {
            Cmd.run(server, "bossbar set perang:musuh value " + enemies);
            Cmd.run(server, "bossbar set perang:musuh name \"Musuh tersisa: " + enemies + "  |  Kill kamu: " + kills + "\"");
        }

        if (age < PEACE_TICKS) return;
        if (age == PEACE_TICKS) {
            title("MULAI!");
            for (Bot bot : bots) bot.mob.setNoAi(false);
            // Zona mengecil dalam 5 menit
            Cmd.run(server, "worldborder set 30 300s");
        }
        // Peti bantuan jatuh setiap 45 detik
        if ((age - PEACE_TICKS) % 900 == 600) airdrop();
        if (dropX != null && age % 10 == 0) beacon();
        for (int i = 0; i < bots.size(); i++) {
            Bot bot = bots.get(i);
            if (bot.cooldown > 0) bot.cooldown--;
            if (bot.mob.isAlive() && (age + i) % 5 == 0) think(bot, player);
        }
    }

    private Integer dropX;
    private int dropZ;
    private int dropAge;

    private void airdrop() {
        // Selalu di alun-alun, supaya semua orang berebut ke tengah
        dropX = RANDOM.nextInt(11) - 5;
        dropZ = RANDOM.nextInt(11) - 5;
        dropAge = age;
        Arena.airdrop(server, dropX, dropZ);
        title("PETI BANTUAN!");
        Cmd.run(server, "tellraw " + playerName + " \"Peti bantuan jatuh di alun-alun (ikuti cahaya)\"");
        Guns.sound(server.overworld(), new Vec3(Arena.X, Arena.Y + 2, Arena.Z), "minecraft:ui.toast.challenge_complete", 1.0f);
    }

    private void beacon() {
        for (int h = 2; h < 20; h += 2) {
            Cmd.run(server, "particle minecraft:end_rod " + (Arena.X + dropX + 0.5) + " " + (Arena.Y + h) + " "
                + (Arena.Z + dropZ + 0.5) + " 0 0 0 0 1 force");
        }
        if (age - dropAge > 300) dropX = null;
    }

    private void died(Bot bot, ServerPlayer player) {
        bot.counted = true;
        String name = bot.mob.getName().getString();
        if (!bot.hitByPlayer) {
            Cmd.run(server, "tellraw " + playerName + " {text:\"" + name + " tumbang\",color:\"gray\"}");
            return;
        }
        kills++;
        streak++;
        Cmd.run(server, "tellraw " + playerName + " {text:\"Kamu menumbangkan " + name + "\",color:\"gold\"}");
        if (name.equals("JUGGERNAUT")) {
            reward(player, "BOS TUMBANG!", Gun.BAZOOKA.stack(), Gun.ammo(32), Gun.medkit(2));
        }
        if (streak == 3) reward(player, "3 KILL: granat + medkit", Gun.grenade(3), Gun.medkit(1));
        if (streak == 6) reward(player, "6 KILL: sniper", Gun.SNIPER.stack(), Gun.ammo(32));
        if (streak == 10) {
            reward(player, "10 KILL: kekuatan super");
            Cmd.run(server, "effect give " + playerName + " minecraft:speed 60 1");
            Cmd.run(server, "effect give " + playerName + " minecraft:resistance 60 1");
        }
    }

    private void reward(ServerPlayer player, String text, ItemStack... items) {
        for (ItemStack item : items) player.getInventory().add(item);
        title(text);
    }

    private void spawn(ServerPlayer player) {
        killBots(server);
        killItems(server);
        for (int t = 0; t < TEAMS; t++) Cmd.run(server, "team remove perang" + t);

        if (teamMode) {
            String[] colors = {"green", "red", "blue", "yellow", "light_purple",
                "aqua", "gold", "dark_red", "dark_blue", "white"};
            for (int t = 0; t < TEAMS; t++) {
                Cmd.run(server, "team add perang" + t);
                Cmd.run(server, "team modify perang" + t + " color " + colors[t]);
                Cmd.run(server, "team modify perang" + t + " friendlyFire false");
            }
            Cmd.run(server, "team join perang0 " + playerName);
        }

        Cmd.run(server, "worldborder center " + Arena.X + " " + Arena.Z);
        Cmd.run(server, "worldborder set " + (Arena.HALF * 2 + 2));
        Cmd.run(server, "tp " + playerName + " " + (Arena.X - 56) + " " + (Arena.Y + 1) + " " + Arena.Z);
        Cmd.run(server, "gamemode survival " + playerName);
        Cmd.run(server, "effect give " + playerName + " minecraft:instant_health 1 4");
        player.getInventory().add(Gun.PISTOL.stack());
        player.getInventory().add(Gun.ammo(64));
        player.getInventory().add(Gun.grenade(2));
        player.getInventory().add(Gun.medkit(1));
        Cmd.run(server, "give " + playerName + " minecraft:bread 4");

        for (int n = 1; n <= BOTS; n++) {
            // Peserta 0 = pemain, peserta 1..39 = bot. Tiap 4 peserta = 1 tim.
            int team = n / 4;
            // Posisi melingkar; pemain ada di sudut 180 derajat, tim berdiri berdekatan
            double angle = Math.PI + (teamMode ? team * (2 * Math.PI / TEAMS) + (n % 4) * 0.12 : n * (2 * Math.PI / (BOTS + 1)));
            int x = Arena.X + (int) Math.round(Math.cos(angle) * 56);
            int z = Arena.Z + (int) Math.round(Math.sin(angle) * 56);
            // Bot memakai semua jenis senjata kecuali bazooka
            Gun gun = Gun.values()[n % (Gun.values().length - 1)];
            ServerLevel level = server.overworld();
            BotEntity mob = new BotEntity(ModEntities.BOT, level);
            mob.setPos(x + 0.5, Arena.Y + 1, z + 0.5);
            boolean boss = n == BOTS;
            if (boss) gun = Gun.LMG;
            mob.setCustomName(Component.literal(BotNames.ALL.get(n - 1)));
            if (boss) {
                mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(80);
                mob.getAttribute(Attributes.SCALE).setBaseValue(1.4);
                mob.setHealth(80);
            }
            mob.setCustomNameVisible(true);
            mob.setPersistenceRequired();
            mob.setNoAi(true);
            mob.setItemInHand(InteractionHand.MAIN_HAND, gun.botStack());
            if (!level.addFreshEntity(mob)) continue;
            bots.add(new Bot(mob, team, gun));
            if (teamMode) {
                Cmd.run(server, "team join perang" + team + " " + mob.getStringUUID());
            }
        }
    }

    /** Otak bot: cari musuh terdekat, kejar, dan tembak. */
    private void think(Bot bot, ServerPlayer player) {
        BotEntity mob = bot.mob;
        LivingEntity target = null;
        double best = Double.MAX_VALUE;

        boolean playerIsEnemy = !teamMode || bot.team != 0;
        if (playerIsEnemy && !player.isCreative() && !player.isSpectator()) {
            target = player;
            best = mob.distanceToSqr(player);
        }
        for (Bot other : bots) {
            if (other == bot || !other.mob.isAlive() || (teamMode && other.team == bot.team)) continue;
            double distance = mob.distanceToSqr(other.mob);
            if (distance < best) {
                best = distance;
                target = other.mob;
            }
        }
        if (target == null) return;

        // Teman satu tim mengikuti pemain kalau musuh masih jauh
        if (teamMode && bot.team == 0 && best > 24 * 24) {
            if (mob.distanceToSqr(player) > 5 * 5) mob.getNavigation().moveTo(player, 1.2);
            return;
        }

        boolean canSee = mob.hasLineOfSight(target);
        mob.getLookControl().setLookAt(target, 30.0f, 30.0f);
        if (!canSee || best > 14 * 14) {
            mob.getNavigation().moveTo(target, 1.0);
        } else {
            mob.getNavigation().stop();
        }
        if (canSee && best < 28 * 28 && bot.cooldown == 0) {
            shoot(bot, target, Math.sqrt(best));
            bot.cooldown = bot.gun.botCooldown + RANDOM.nextInt(10);
        }
    }

    private void shoot(Bot bot, LivingEntity target, double distance) {
        ServerLevel level = server.overworld();
        BotEntity mob = bot.mob;
        Vec3 from = mob.getEyePosition();
        Vec3 step = target.getEyePosition().subtract(from);
        Guns.sound(level, mob.position(), "perang:gun." + bot.gun.id, 0.96f + RANDOM.nextFloat() * 0.08f);
        for (int i = 1; i <= 6; i++) {
            Guns.particle(level, from.add(step.scale(i / 7.0)));
        }
        // Makin jauh, makin sering meleset
        if (RANDOM.nextDouble() < 0.65 - distance * 0.015) {
            target.invulnerableTime = 0;
            hitBy(target, false);
            target.hurtServer(level, level.damageSources().mobAttack(mob), bot.gun.botDamage);
        }
    }

    private void title(String text) {
        Cmd.run(server, "title " + playerName + " title \"" + text + "\"");
    }

    private static void cleanup(MinecraftServer server) {
        killBots(server);
        killItems(server);
        Guns.clear();
        Cmd.run(server, "bossbar remove perang:musuh");
        for (int t = 0; t < TEAMS; t++) Cmd.run(server, "team remove perang" + t);
        Cmd.run(server, "worldborder center 0 0");
        Cmd.run(server, "worldborder set 59999968");
        Cmd.run(server, "gamerule spawn_mobs true");
        Cmd.run(server, "forceload remove " + (Arena.X - Arena.HALF) + " " + (Arena.Z - Arena.HALF)
            + " " + (Arena.X + Arena.HALF) + " " + (Arena.Z + Arena.HALF));
    }

    private static void killItems(MinecraftServer server) {
        Cmd.run(server, "kill @e[type=minecraft:item,x=" + (Arena.X - Arena.HALF) + ",y=" + Arena.Y
            + ",z=" + (Arena.Z - Arena.HALF) + ",dx=" + (Arena.HALF * 2) + ",dy=12,dz=" + (Arena.HALF * 2) + "]");
    }

    private static void killBots(MinecraftServer server) {
        Cmd.run(server, "kill @e[type=perang:bot]");
        Cmd.run(server, "kill @e[tag=perang_bot]");   // sisa bot zombie dari versi lama
    }

    /** Dipakai tes otomatis. */
    static float totalHealth() {
        if (current == null) return -1;
        float total = 0;
        for (Bot bot : current.bots) total += bot.mob.isAlive() ? bot.mob.getHealth() : 0;
        return total;
    }

    static void testAirdrop() {
        current.airdrop();
    }

    static float bossHealth() {
        for (Bot bot : current.bots) {
            if (bot.mob.getName().getString().equals("JUGGERNAUT")) return bot.mob.getHealth();
        }
        return -1;
    }

    static int[] drop() {
        return new int[] {current.dropX, current.dropZ};
    }

    /** Dipakai tes otomatis. */
    static int aliveBots() {
        if (current == null) return -1;
        return (int) current.bots.stream().filter(bot -> bot.mob.isAlive()).count();
    }
}
