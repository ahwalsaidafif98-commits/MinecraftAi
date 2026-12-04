package id.perang;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Satu pertandingan: 1 pemain + 19 bot. Mode tim = 5 tim berisi 4. */
final class Match {
    private static final int BOTS = 19;
    private static final int LOAD_TICKS = 100;   // tunggu chunk dimuat
    private static final int FIND_TICKS = 110;   // catat bot yang sudah muncul
    private static final int PEACE_TICKS = 310;  // 10 detik masa persiapan
    private static final Random RANDOM = new Random();

    private static Match current;

    private final MinecraftServer server;
    private final UUID playerId;
    private final String playerName;
    private final boolean teamMode;
    private final Vec3 home;   // posisi pemain sebelum bertanding
    private final List<Bot> bots = new ArrayList<>();
    private int age;
    private int lastAlive = -1;

    private static final class Bot {
        final Mob mob;
        final int team;
        int cooldown;

        Bot(Mob mob, int team) {
            this.mob = mob;
            this.team = team;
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

    private void update() {
        age++;
        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (player == null) {
            stop(server);
            return;
        }
        if (age < LOAD_TICKS) return;
        if (age == LOAD_TICKS) {
            Arena.build(server);
            spawn();
            return;
        }
        if (age < FIND_TICKS) return;
        if (age == FIND_TICKS) {
            findBots();
            if (bots.size() < BOTS) {
                Cmd.run(server, "tellraw " + playerName + " \"Hanya " + bots.size() + " bot yang muncul.\"");
            }
            if (bots.isEmpty()) {
                stop(server);
                return;
            }
            title("Siap-siap! 10 detik");
        }

        if (!player.isAlive()) {
            title("KAMU KALAH");
            cleanup(server);
            current = null;
            return;
        }

        int alive = 0;
        int enemies = 0;
        for (Bot bot : bots) {
            if (!bot.mob.isAlive()) continue;
            alive++;
            if (!teamMode || bot.team != 0) enemies++;
        }
        if (enemies == 0) {
            title("KAMU MENANG!");
            cleanup(server);
            returnHome();
            current = null;
            return;
        }
        if (alive != lastAlive || age % 40 == 0) {
            lastAlive = alive;
            Cmd.run(server, "title " + playerName + " actionbar \"Musuh tersisa: " + enemies + "\"");
        }

        if (age < PEACE_TICKS) return;
        if (age == PEACE_TICKS) {
            title("MULAI!");
            for (Bot bot : bots) bot.mob.setNoAi(false);
            // Zona mengecil dalam 5 menit
            Cmd.run(server, "worldborder set 30 300s");
        }
        for (int i = 0; i < bots.size(); i++) {
            Bot bot = bots.get(i);
            if (bot.cooldown > 0) bot.cooldown--;
            if (bot.mob.isAlive() && (age + i) % 5 == 0) think(bot, player);
        }
    }

    private void spawn() {
        Cmd.run(server, "kill @e[tag=perang_bot]");
        killItems(server);
        for (int t = 0; t < 5; t++) Cmd.run(server, "team remove perang" + t);

        if (teamMode) {
            String[] colors = {"green", "red", "blue", "yellow", "light_purple"};
            for (int t = 0; t < 5; t++) {
                Cmd.run(server, "team add perang" + t);
                Cmd.run(server, "team modify perang" + t + " color " + colors[t]);
                Cmd.run(server, "team modify perang" + t + " friendlyFire false");
            }
            Cmd.run(server, "team join perang0 " + playerName);
        }

        Cmd.run(server, "worldborder center " + Arena.X + " " + Arena.Z);
        Cmd.run(server, "worldborder set " + (Arena.HALF * 2 + 2));
        Cmd.run(server, "tp " + playerName + " " + (Arena.X - 54) + " " + (Arena.Y + 1) + " " + Arena.Z);
        Cmd.run(server, "gamemode survival " + playerName);
        Cmd.run(server, "effect give " + playerName + " minecraft:instant_health 1 4");
        Cmd.run(server, "give " + playerName + " " + Gun.PISTOL.item() + " 1");
        Cmd.run(server, "give " + playerName + " " + Gun.AMMO + " 32");
        Cmd.run(server, "give " + playerName + " minecraft:bread 4");

        for (int n = 1; n <= BOTS; n++) {
            // Peserta 0 = pemain, peserta 1..19 = bot. Tiap 4 peserta = 1 tim.
            int team = n / 4;
            // Posisi melingkar; pemain ada di sudut 180 derajat, tim berdiri berdekatan
            double angle = Math.PI + (teamMode ? team * (2 * Math.PI / 5) + (n % 4) * 0.12 : n * (2 * Math.PI / 20));
            int x = Arena.X + (int) Math.round(Math.cos(angle) * 54);
            int z = Arena.Z + (int) Math.round(Math.sin(angle) * 54);
            String gunModel = n % 3 == 0 ? "pistol" : "rifle";
            Cmd.run(server, "summon minecraft:husk " + x + " " + (Arena.Y + 1) + " " + z
                + " {Tags:[\"perang_bot\"],CustomName:\"Bot " + n + "\",CustomNameVisible:1b,PersistenceRequired:1b,NoAI:1b,"
                + "CanPickUpLoot:0b,equipment:{mainhand:{id:\"minecraft:stick\",count:1,"
                + "components:{\"minecraft:item_model\":\"perang:" + gunModel + "\"}},"
                + "head:{id:\"minecraft:leather_helmet\",count:1}}}");
            if (teamMode) {
                Cmd.run(server, "team join perang" + team + " @e[tag=perang_bot,name=\"Bot " + n + "\",limit=1]");
            }
        }
    }

    private void findBots() {
        AABB box = new AABB(Arena.X - Arena.HALF, Arena.Y - 2, Arena.Z - Arena.HALF,
            Arena.X + Arena.HALF, Arena.Y + 12, Arena.Z + Arena.HALF);
        for (Mob mob : server.overworld().getEntitiesOfClass(Mob.class, box)) {
            if (mob.getCustomName() == null || !mob.isAlive()) continue;
            String name = mob.getCustomName().getString();
            if (!name.startsWith("Bot ")) continue;
            int n = Integer.parseInt(name.substring(4));
            bots.add(new Bot(mob, n / 4));
        }
    }

    /** Otak bot: cari musuh terdekat, kejar, dan tembak. */
    private void think(Bot bot, ServerPlayer player) {
        Mob mob = bot.mob;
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
            mob.setTarget(null);
            if (mob.distanceToSqr(player) > 5 * 5) mob.getNavigation().moveTo(player, 1.2);
            return;
        }

        mob.setTarget(target);
        boolean canSee = mob.hasLineOfSight(target);
        if (!canSee || best > 14 * 14) {
            mob.getNavigation().moveTo(target, 1.0);
        }
        if (canSee && best < 28 * 28 && bot.cooldown == 0) {
            shoot(mob, target, Math.sqrt(best));
            bot.cooldown = 30 + RANDOM.nextInt(20);
        }
    }

    private void shoot(Mob mob, LivingEntity target, double distance) {
        ServerLevel level = server.overworld();
        mob.getLookControl().setLookAt(target, 30.0f, 30.0f);
        Vec3 from = mob.getEyePosition();
        Vec3 step = target.getEyePosition().subtract(from);
        Guns.sound(level, mob.position(), "minecraft:entity.firework_rocket.blast", 1.4f);
        for (int i = 1; i <= 6; i++) {
            Guns.particle(level, from.add(step.scale(i / 7.0)));
        }
        // Makin jauh, makin sering meleset
        if (RANDOM.nextDouble() < 0.65 - distance * 0.015) {
            target.hurtServer(level, level.damageSources().mobAttack(mob), 3.0f);
        }
    }

    private void title(String text) {
        Cmd.run(server, "title " + playerName + " title \"" + text + "\"");
    }

    private static void cleanup(MinecraftServer server) {
        Cmd.run(server, "kill @e[tag=perang_bot]");
        killItems(server);
        for (int t = 0; t < 5; t++) Cmd.run(server, "team remove perang" + t);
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
}
