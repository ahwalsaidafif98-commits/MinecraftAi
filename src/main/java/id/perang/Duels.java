package id.perang;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;

/** Duels: 1 lawan 1 melawan bot pilihanmu, kit diamond SMP, di arena kaca di langit. */
final class Duels {
    private static final Random RANDOM = new Random();
    private static Duels cur;
    private static final String ENCH = "[enchantments={\"minecraft:protection\":4,\"minecraft:unbreaking\":3,\"minecraft:mending\":1}]";
    private static final String SWORD = "[enchantments={\"minecraft:sharpness\":5,\"minecraft:unbreaking\":3,\"minecraft:mending\":1}]";
    private static final String BOW = "[enchantments={\"minecraft:power\":5,\"minecraft:unbreaking\":3,\"minecraft:infinity\":1}]";

    private final MinecraftServer server;
    private final ServerLevel level;
    private final UUID pid;
    private final String pname, botName;
    private final net.minecraft.world.phys.Vec3 home;
    private final List<BlockPos> log = new ArrayList<>();
    private BlockPos c;
    private BotEntity bot;
    private boolean started;
    private int ticks, fightAt, endAt, cd, gapples = 8, gcd;

    private Duels(ServerPlayer p, String botName) {
        level = (ServerLevel) p.level();
        server = level.getServer();
        pid = p.getUUID();
        pname = p.getScoreboardName();
        home = p.position();
        this.botName = botName;
    }

    static boolean active() { return cur != null; }

    private static String norm(String s) { return s.toLowerCase().replaceAll("[^a-z0-9]", ""); }

    static String find(String arg) {
        String a = norm(arg);
        if (a.isEmpty()) return null;
        for (String n : BotNames.ALL) if (norm(n).equals(a)) return n;
        for (String n : BotNames.ALL) if (norm(n).contains(a)) return n;
        return null;
    }

    static void start(ServerPlayer p, String arg, boolean wipe) {
        ServerLevel level = (ServerLevel) p.level();
        MinecraftServer s = level.getServer();
        String name = find(arg);
        String msg = null;
        if (name == null) msg = "Bot tidak ketemu. Contoh: /practice duels bang jago";
        else if (level != s.overworld()) msg = "Mulai dari Overworld dulu.";
        else if (cur != null || Match.current() != null || Bedwars.active() || Skywars.active() || CrystalPvp.active() || Gem.active()) msg = "Ketik /practice stop dulu.";
        else if (wipe) { p.getInventory().clearContent(); Cmd.run(s, "clear " + p.getScoreboardName()); }
        else if (!p.getInventory().isEmpty()) msg = "Simpan barangmu dulu: inventory harus kosong (atau /practice duels hapus <bot>).";
        if (msg != null) { p.sendSystemMessage(Component.literal(msg)); return; }
        cur = new Duels(p, name);
        BlockPos land = Arena.findLand(level, p.getBlockX(), p.getBlockZ(), 600, 1200);
        cur.c = new BlockPos(land.getX(), Math.min(200, land.getY() + 45), land.getZ());
        Cmd.run(s, "forceload add " + (cur.c.getX() - 20) + " " + (cur.c.getZ() - 20) + " " + (cur.c.getX() + 20) + " " + (cur.c.getZ() + 20));
        Cmd.run(s, "time set day");
        Cmd.run(s, "gamemode spectator " + cur.pname);
        Cmd.run(s, "tp " + cur.pname + " " + cur.c.getX() + " " + (cur.c.getY() + 10) + " " + cur.c.getZ());
        Cmd.run(s, "title " + cur.pname + " title \"Menyiapkan duel...\"");
    }

    static void stop(MinecraftServer server) {
        if (cur == null) return;
        Duels d = cur;
        cur = null;
        if (d.bot != null) d.bot.discard();
        for (BlockPos p : d.log) d.level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        Cmd.run(server, "clear " + d.pname);
        Cmd.run(server, "gamemode survival " + d.pname);
        Cmd.run(server, "tp " + d.pname + " " + d.home.x + " " + d.home.y + " " + d.home.z);
        Cmd.run(server, "forceload remove " + (d.c.getX() - 20) + " " + (d.c.getZ() - 20) + " " + (d.c.getX() + 20) + " " + (d.c.getZ() + 20));
    }

    static void tick(MinecraftServer server) {
        if (cur == null) return;
        if (cur.server != server) { cur = null; return; }
        cur.update();
    }

    static boolean allowDamage(LivingEntity victim, Entity attacker) {
        if (cur == null || !cur.started) return true;
        boolean mine = victim == cur.bot || victim.getUUID().equals(cur.pid);
        return !mine || cur.ticks >= cur.fightAt;
    }

    static String report() { return cur == null ? null : "ticks=" + cur.ticks + " bot=" + (cur.bot == null ? "-" : cur.bot.getHealth()) + " gapple=" + cur.gapples; }

    private void say(String text) {
        ServerPlayer p = server.getPlayerList().getPlayer(pid);
        if (p != null) p.sendSystemMessage(Component.literal(text));
    }

    private void kit(String sel, boolean player) {
        String e = "item replace entity " + sel + " ";
        String[] parts = {"head", "chest", "legs", "feet"};
        for (String part : parts) {
            String it = part.equals("head") ? "helmet" : part.equals("chest") ? "chestplate" : part.equals("legs") ? "leggings" : "boots";
            Cmd.run(server, e + "armor." + part + " with minecraft:diamond_" + it + ENCH);
        }
        Cmd.run(server, e + "weapon.mainhand with minecraft:diamond_sword" + SWORD);
        Cmd.run(server, e + "weapon.offhand with minecraft:shield");
        if (!player) return;
        Cmd.run(server, e + "hotbar.1 with minecraft:diamond_axe[enchantments={\"minecraft:sharpness\":5,\"minecraft:unbreaking\":3}]");
        Cmd.run(server, e + "hotbar.2 with minecraft:bow" + BOW);
        Cmd.run(server, e + "hotbar.3 with minecraft:arrow 64");
        Cmd.run(server, e + "hotbar.4 with minecraft:golden_apple 32");
        Cmd.run(server, e + "hotbar.5 with minecraft:ender_pearl 16");
        Cmd.run(server, e + "hotbar.6 with minecraft:cooked_beef 64");
        Cmd.run(server, e + "hotbar.7 with minecraft:totem_of_undying 2");
    }

    private void begin(ServerPlayer pl) {
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) {
            MapKit.set(level, log, c.offset(x, 0, z), Blocks.STONE_BRICKS.defaultBlockState());
            if (Math.abs(x) == 12 || Math.abs(z) == 12) for (int y = 1; y <= 6; y++) MapKit.set(level, log, c.offset(x, y, z), Blocks.GLASS.defaultBlockState());
        }
        Cmd.run(server, "tp " + pname + " " + (c.getX() - 8 + 0.5) + " " + (c.getY() + 1) + " " + (c.getZ() + 0.5) + " facing " + (c.getX() + 8) + " " + (c.getY() + 1) + " " + c.getZ());
        bot = new BotEntity(ModEntities.BOT, level);
        bot.setPos(c.getX() + 8.5, c.getY() + 1, c.getZ() + 0.5);
        bot.setCustomName(Component.literal(botName));
        bot.setCustomNameVisible(true);
        bot.setPersistenceRequired();
        level.addFreshEntity(bot);
        kit(pname, true);
        kit(bot.getStringUUID(), false);
        Cmd.run(server, "gamemode survival " + pname);
        Cmd.run(server, "title " + pname + " title \"DUELS vs " + botName + "\"");
        say("Duel dimulai dalam 5 detik. Kit diamond SMP sudah di inventory. /practice stop untuk keluar.");
        started = true;
        ticks = 0;
        fightAt = 100;
    }

    private void update() {
        ticks++;
        ServerPlayer pl = server.getPlayerList().getPlayer(pid);
        if (pl == null) { stop(server); return; }
        if (!started) { if (ticks == 60) begin(pl); return; }
        if (endAt > 0) { if (ticks >= endAt) stop(server); return; }
        if (ticks == fightAt) Cmd.run(server, "title " + pname + " title \"LAWAN!\"");
        if (!pl.isAlive() || !bot.isAlive()) {
            String w = bot.isAlive() ? botName : pname;
            say(w + " menang duel!");
            Cmd.run(server, "title " + pname + " title \"" + w + " MENANG\"");
            endAt = ticks + 100;
            return;
        }
        if (ticks < fightAt || ticks % 5 != 0) return;
        cd = Math.max(0, cd - 5);
        gcd = Math.max(0, gcd - 5);
        if (bot.getHealth() < 9 && gapples > 0 && gcd == 0) {
            gapples--;
            gcd = 60;
            bot.heal(6);
        }
        double d = bot.distanceToSqr(pl);
        bot.getLookControl().setLookAt(pl, 30.0f, 30.0f);
        if (d > 2.3 * 2.3) {
            bot.getNavigation().moveTo(pl, 1.05);
        } else if (cd == 0 && bot.hasLineOfSight(pl)) {
            bot.swing(InteractionHand.MAIN_HAND);
            if (RANDOM.nextInt(100) >= 20) bot.doHurtTarget(level, pl);
            cd = 25 + RANDOM.nextInt(3) * 5;
        }
    }
}
