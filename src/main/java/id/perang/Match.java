package id.perang;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Satu pertandingan: damai 5 menit, bebas 20 menit, lalu perang akhir di tempat acak. */
final class Match {
    enum Phase { LOADING, PEACE, FREE, MOVING, FINAL }

    static final int BOTS = 40;
    static final int PEACE_TICKS = 5 * 60 * 20;
    static final int FREE_TICKS = 20 * 60 * 20;
    private static final int LOAD_TICKS = 60;
    private static final int MOVE_TICKS = 100;
    private static final int GRACE_TICKS = 200;   // 10 detik bersiap di medan perang
    private static final int MAX_ALLIES = 5;

    private static Match current;

    private final MinecraftServer server;
    private final UUID playerId;
    private final String playerName;
    private final Vec3 home;
    private final List<Bot> bots = new ArrayList<>();
    private List<BlockPos> chests = new ArrayList<>();
    private BlockPos center;
    private BlockPos battle;
    private Phase phase = Phase.LOADING;
    private int ticks;   // lama di fase sekarang
    private int kills;

    private Match(ServerPlayer player) {
        this.server = ((ServerLevel) player.level()).getServer();
        this.playerId = player.getUUID();
        this.playerName = player.getScoreboardName();
        this.home = player.position();
    }

    // ---------- perintah ----------

    static void start(ServerPlayer player, boolean clearInventory) {
        ServerLevel level = (ServerLevel) player.level();
        MinecraftServer server = level.getServer();
        String name = player.getScoreboardName();
        if (level != server.overworld()) {
            tell(server, name, "Mulai dari Overworld dulu.", "red");
            return;
        }
        if ((current != null && current.server == server) || Bedwars.active() || Skywars.active() || CrystalPvp.active() || Gem.active() || Duels.active()) {
            tell(server, name, "Ketik /practice stop dulu.", "red");
            return;
        }
        if (!clearInventory && !player.getInventory().isEmpty()) {
            tell(server, name, "Semua mulai tanpa barang. Simpan barangmu di chest dulu, "
                + "atau ketik /practice mulai hapus (barang di inventory HILANG permanen).", "red");
            return;
        }
        player.getInventory().clearContent();
        current = new Match(player);

        Cmd.run(server, "difficulty normal");
        Cmd.run(server, "time set day");
        Cmd.run(server, "weather clear");
        Cmd.run(server, "gamerule spawn_mobs false");
        killBots(server);

        current.center = Arena.findLand(level, player.getBlockX(), player.getBlockZ(), 600, 1200);
        current.forceload("add", current.center);
        Cmd.run(server, "gamemode spectator " + name);
        Cmd.run(server, "tp " + name + " " + current.center.getX() + " " + (current.center.getY() + 20) + " "
            + current.center.getZ());
        current.title("Menyiapkan tempat...");
    }

    static void stop(MinecraftServer server) {
        if (current == null || current.server != server) {
            // Game sempat ditutup di tengah pertandingan
            cleanupWorld(server);
            return;
        }
        current.cleanup();
        current.returnHome();
        current = null;
    }

    /** Lompat ke fase berikutnya, supaya tidak perlu menunggu 25 menit saat mencoba. */
    static void skip(MinecraftServer server) {
        if (current == null) return;
        if (current.phase == Phase.PEACE) current.startFree();
        else if (current.phase == Phase.FREE) current.startMoving();
    }

    static void invite(ServerPlayer player, BotEntity mob) {
        if (current == null || !player.getUUID().equals(current.playerId)) return;
        Bot bot = current.find(mob);
        if (bot == null) return;
        String name = mob.getName().getString();
        if (bot.ally) {
            current.setAlly(bot, false);
            tell(current.server, current.playerName, name + " keluar dari timmu.", "gray");
        } else if (current.phase == Phase.FINAL || current.phase == Phase.MOVING) {
            tell(current.server, current.playerName, "Sudah terlambat untuk membuat tim.", "red");
        } else if (current.allies() >= MAX_ALLIES) {
            tell(current.server, current.playerName, "Tim penuh (maksimal " + MAX_ALLIES + " bot).", "red");
        } else if (bot.enemy == player) {
            tell(current.server, current.playerName, name + " sedang marah padamu.", "red");
        } else {
            current.setAlly(bot, true);
            tell(current.server, current.playerName, name + " bergabung dengan timmu!", "green");
        }
    }

    static boolean allowDamage(LivingEntity victim, Entity attacker) {
        if (current == null) return true;
        Bot victimBot = current.find(victim);
        boolean victimIsPlayer = victim.getUUID().equals(current.playerId);
        if (victimBot == null && !victimIsPlayer) return true;
        Bot attackerBot = current.find(attacker);
        boolean attackerIsPlayer = attacker != null && attacker.getUUID().equals(current.playerId);
        if (attackerBot == null && !attackerIsPlayer) return true;
        if (!current.fighting()) return false;

        if (attackerBot != null && victimBot != null && attackerBot.group >= 0
                && attackerBot.group == victimBot.group) return false;
        if (attackerBot != null && attackerBot.ally && (victimIsPlayer || victimBot.ally)) return false;
        if (victimBot != null) {
            if (attackerIsPlayer && victimBot.ally) {
                current.setAlly(victimBot, false);
                tell(current.server, current.playerName, "Kamu mengkhianati " + victim.getName().getString() + "!", "red");
            }
            victimBot.enemy = (LivingEntity) attacker;
            victimBot.calmTicks = 0;
        }
        // Teman satu tim ikut membantu
        if (victimIsPlayer || (victimBot != null && victimBot.ally)) current.alliesAttack((LivingEntity) attacker);
        if (attackerIsPlayer) current.alliesAttack(victim);
        return true;
    }

    static void tick(MinecraftServer server) {
        if (current == null) return;
        if (current.server != server) {
            current = null;
            return;
        }
        current.update();
    }

    // ---------- jalannya pertandingan ----------

    private void update() {
        ticks++;
        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (player == null) {
            stop(server);
            return;
        }
        if (phase == Phase.LOADING) {
            if (ticks == LOAD_TICKS) startPeace(player);
            return;
        }
        if (!player.isAlive()) {
            title("KAMU KALAH");
            cleanup();
            current = null;
            return;
        }
        if (phase == Phase.MOVING) {
            if (ticks >= MOVE_TICKS) startFinal(player);
            return;
        }

        if (phase == Phase.FINAL && ticks == GRACE_TICKS) title("PERANG!");
        if (phase == Phase.FINAL && ticks == GRACE_TICKS + 3600) {
            for (Bot b : bots) b.group = -1;
            tell(server, playerName, "Aliansi antar-bot bubar!", "red");
        }

        int alive = 0;
        int enemies = 0;
        for (Bot bot : bots) {
            if (!bot.mob.isAlive()) {
                if (!bot.counted) died(bot);
                continue;
            }
            alive++;
            if (!bot.ally) enemies++;
        }
        if (enemies == 0 && fighting()) {
            title("KAMU MENANG!");
            tell(server, playerName, "Menang! Kill kamu: " + kills, "gold");
            cleanup();
            returnHome();
            current = null;
            return;
        }

        if (ticks % 20 == 0) updateBar(alive);
        if (phase == Phase.FINAL && ticks % 2 == 0) confine();
        if (phase == Phase.PEACE && ticks >= PEACE_TICKS) startFree();
        else if (phase == Phase.FREE && ticks >= FREE_TICKS) {
            startMoving();
            return;
        }
        for (int i = 0; i < bots.size(); i++) {
            Bot bot = bots.get(i);
            if (bot.mob.isAlive() && (ticks + i) % 5 == 0) Brain.think(this, bot, player);
        }
    }

    /** Bot yang berada di luar zona (karena zona mengecil) dipindah ke dalam supaya tidak macet. */
    private void confine() {
        double lim = Math.max(4, (120 - 90 * Math.min(1.0, ticks / (420.0 * 20))) / 2 - 4);
        for (Bot bot : bots) {
            if (!bot.mob.isAlive()) continue;
            double dx = bot.mob.getX() - battle.getX(), dz = bot.mob.getZ() - battle.getZ();
            if (Math.abs(dx) <= lim && Math.abs(dz) <= lim) continue;
            double nx = battle.getX() + Math.max(-lim, Math.min(lim, dx));
            double nz = battle.getZ() + Math.max(-lim, Math.min(lim, dz));
            var mv = bot.mob.getDeltaMovement();
            bot.mob.setPos(nx, bot.mob.getY(), nz);
            bot.mob.setDeltaMovement(Math.abs(dx) > lim ? 0 : mv.x, mv.y, Math.abs(dz) > lim ? 0 : mv.z);
        }
    }

    private void startPeace(ServerPlayer player) {
        ServerLevel level = level();
        chests = Arena.build(level, center);
        for (int n = 0; n < BOTS; n++) {
            double angle = n * Math.PI * 2 / BOTS;
            int radius = n % 2 == 0 ? 12 : 15;
            BotEntity mob = new BotEntity(ModEntities.BOT, level);
            mob.setPos(center.getX() + 0.5 + Math.cos(angle) * radius, center.getY(),
                center.getZ() + 0.5 + Math.sin(angle) * radius);
            mob.setCustomName(Component.literal(BotNames.ALL.get(n)));
            mob.setCustomNameVisible(true);
            mob.setPersistenceRequired();
            // 1 dari 6 bot suka menyerang duluan saat masa bebas
            if (level.addFreshEntity(mob)) bots.add(new Bot(mob, n % 6 == 5));
        }
        Cmd.run(server, "team remove perang_tim");
        Cmd.run(server, "team add perang_tim");
        Cmd.run(server, "team modify perang_tim color green");
        Cmd.run(server, "team join perang_tim " + playerName);
        Cmd.run(server, "tp " + playerName + " " + (center.getX() + 9.5) + " " + center.getY() + " " + (center.getZ() + 0.5)
            + " 90 0");
        Cmd.run(server, "gamemode survival " + playerName);
        Cmd.run(server, "effect give " + playerName + " minecraft:instant_health 1 4");
        Cmd.run(server, "effect give " + playerName + " minecraft:saturation 1 20");
        Cmd.run(server, "bossbar add perang:info \"Perang\"");
        Cmd.run(server, "bossbar set perang:info players " + playerName);
        phase = Phase.PEACE;
        ticks = 0;
        title("MASA DAMAI 5 MENIT");
        tell(server, playerName, "Ambil barang dari piramida! Klik kanan bot untuk mengajak jadi tim.", "yellow");
    }

    private void assignGroups() {
        java.util.Random r = new java.util.Random();
        List<Bot> pool = new ArrayList<>();
        for (Bot b : bots) {
            if (b.mob.isAlive() && !b.ally) pool.add(b);
        }
        java.util.Collections.shuffle(pool, r);
        for (int i = 0, g = 0; i < pool.size(); g++) {
            int size = Math.min(pool.size() - i, 1 + r.nextInt(3));
            double angle = r.nextDouble() * Math.PI * 2, dist = 60 + r.nextInt(100);
            for (int k = 0; k < size; k++, i++) {
                Bot b = pool.get(i);
                b.group = size > 1 ? g : -1;
                b.roamX = center.getX() + Math.cos(angle) * dist + r.nextInt(9) - 4;
                b.roamZ = center.getZ() + Math.sin(angle) * dist + r.nextInt(9) - 4;
            }
        }
    }

    private void startFree() {
        assignGroups();
        phase = Phase.FREE;
        ticks = 0;
        title("MASA BEBAS 20 MENIT");
        tell(server, playerName, "Sekarang boleh membunuh. Terserah kamu: serang, cari teman, atau kumpulkan gear.", "yellow");
    }

    private void startMoving() {
        phase = Phase.MOVING;
        ticks = 0;
        for (Bot bot : bots) {
            Brain.closeChest(level(), bot);
            bot.enemy = null;
            bot.mob.getNavigation().stop();
        }
        title("PINDAH KE MEDAN PERANG...");
        battle = Arena.findLand(level(), center.getX(), center.getZ(), 2000, 4000);
        forceload("add", battle);
    }

    private void startFinal(ServerPlayer player) {
        ServerLevel level = level();
        Cmd.run(server, "time set day");
        List<Bot> living = new ArrayList<>();
        for (Bot bot : bots) {
            if (bot.mob.isAlive()) living.add(bot);
        }
        int slots = living.size() + 1;
        for (int i = 0; i < slots; i++) {
            // Peserta 0 = pemain; teman satu tim ditaruh di dekatnya
            Bot bot = i == 0 ? null : living.get(i - 1);
            double angle = i * Math.PI * 2 / slots;
            int x = battle.getX() + (int) Math.round(Math.cos(angle) * 45);
            int z = battle.getZ() + (int) Math.round(Math.sin(angle) * 45);
            if (bot != null && bot.ally) {
                x = battle.getX() + 45 + (i % 3) - 1;
                z = battle.getZ() + (i % 2) * 2 - 1;
            }
            int y = Arena.surface(level, x, z);
            if (bot == null) {
                Cmd.run(server, "tp " + playerName + " " + (x + 0.5) + " " + y + " " + (z + 0.5));
            } else {
                bot.mob.teleportTo(x + 0.5, y, z + 0.5);
                bot.mob.heal(20.0f);
            }
        }
        Cmd.run(server, "effect give " + playerName + " minecraft:instant_health 1 4");
        Cmd.run(server, "effect give " + playerName + " minecraft:resistance 8 4");
        Cmd.run(server, "worldborder center " + battle.getX() + " " + battle.getZ());
        Cmd.run(server, "worldborder set 120");
        Cmd.run(server, "worldborder set 30 420s");
        phase = Phase.FINAL;
        ticks = 0;
        title("BERSIAP! 10 detik");
    }

    private void died(Bot bot) {
        bot.counted = true;
        Brain.closeChest(level(), bot);
        String name = bot.mob.getName().getString();
        Entity killer = bot.mob.getLastAttacker();
        if (bot.mob.getLastHurtByMob() != null) killer = bot.mob.getLastHurtByMob();
        if (killer != null && killer.getUUID().equals(playerId)) {
            kills++;
            tell(server, playerName, "Kamu menumbangkan " + name, "gold");
        } else {
            tell(server, playerName, name + (killer == null ? " tumbang" : " dibunuh " + killer.getName().getString()), "gray");
        }
    }

    private void updateBar(int alive) {
        String text;
        int total = phase == Phase.PEACE ? PEACE_TICKS : phase == Phase.FREE ? FREE_TICKS : 0;
        if (total > 0) {
            int seconds = Math.max(0, total - ticks) / 20;
            text = (phase == Phase.PEACE ? "Damai " : "Bebas ")
                + String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
            Cmd.run(server, "bossbar set perang:info max " + total / 20);
            Cmd.run(server, "bossbar set perang:info value " + seconds);
        } else {
            text = "PERANG AKHIR";
            Cmd.run(server, "bossbar set perang:info max " + BOTS);
            Cmd.run(server, "bossbar set perang:info value " + alive);
        }
        Cmd.run(server, "bossbar set perang:info name \"" + text + "  |  Bot hidup: " + alive + "  |  Tim: " + allies()
            + "  |  Kill: " + kills + "\"");
    }

    // ---------- bantuan ----------

    private Bot find(Entity entity) {
        for (Bot bot : bots) {
            if (bot.mob == entity) return bot;
        }
        return null;
    }

    private void setAlly(Bot bot, boolean ally) {
        bot.ally = ally;
        if (ally) bot.group = -1;
        bot.enemy = null;
        bot.mob.getNavigation().stop();
        Cmd.run(server, "team " + (ally ? "join perang_tim " : "leave ") + bot.mob.getStringUUID());
        if (!ally) return;
        for (Bot other : bots) {
            if (other.ally && other.enemy == bot.mob) other.enemy = null;
        }
    }

    private void alliesAttack(LivingEntity target) {
        Bot targetBot = find(target);
        if (target.getUUID().equals(playerId) || (targetBot != null && targetBot.ally)) return;
        for (Bot bot : bots) {
            if (bot.ally && bot.enemy == null) bot.enemy = target;
        }
    }

    private int allies() {
        int count = 0;
        for (Bot bot : bots) {
            if (bot.ally && bot.mob.isAlive()) count++;
        }
        return count;
    }

    boolean fighting() {
        return phase == Phase.FREE || (phase == Phase.FINAL && ticks >= GRACE_TICKS);
    }

    Phase phase() {
        return phase;
    }

    ServerLevel level() {
        return server.overworld();
    }

    BlockPos center() {
        return center;
    }

    List<BlockPos> chests() {
        return chests;
    }

    List<Bot> bots() {
        return bots;
    }

    private void forceload(String action, BlockPos pos) {
        Cmd.run(server, "forceload " + action + " " + (pos.getX() - 56) + " " + (pos.getZ() - 56) + " "
            + (pos.getX() + 56) + " " + (pos.getZ() + 56));
    }

    private void title(String text) {
        Cmd.run(server, "title " + playerName + " title \"" + text + "\"");
    }

    private static void tell(MinecraftServer server, String player, String text, String color) {
        Cmd.run(server, "tellraw " + player + " {text:\"" + text + "\",color:\"" + color + "\"}");
    }

    private void returnHome() {
        Cmd.run(server, "gamemode survival " + playerName);
        Cmd.run(server, String.format(Locale.ROOT, "execute in minecraft:overworld run tp %s %.2f %.2f %.2f",
            playerName, home.x, home.y, home.z));
    }

    private void cleanup() {
        cleanupWorld(server);
        if (center != null) forceload("remove", center);
        if (battle != null) forceload("remove", battle);
    }

    private static void cleanupWorld(MinecraftServer server) {
        killBots(server);
        Cmd.run(server, "bossbar remove perang:info");
        Cmd.run(server, "team remove perang_tim");
        Cmd.run(server, "worldborder center 0 0");
        Cmd.run(server, "worldborder set 59999968");
        Cmd.run(server, "gamerule spawn_mobs true");
    }

    private static void killBots(MinecraftServer server) {
        Cmd.run(server, "kill @e[type=perang:bot]");
    }

    /** Dipakai tes otomatis. */
    static Match current() {
        return current;
    }
}
