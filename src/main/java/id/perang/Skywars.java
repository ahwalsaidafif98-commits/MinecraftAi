package id.perang;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Skywars: kamu + 11 bot di pulau langit masing-masing. Loot chest, lalu jadi yang terakhir hidup. */
final class Skywars {
    static final int N = 12, FIGHT = 600, BRIDGE = 1200;   // 30 detik damai, jembatan muncul di detik ke-60
    private static final Random RANDOM = new Random();
    private static Skywars cur;

    private static final class P {
        LivingEntity ent;
        ServerPlayer player;
        BotEntity bot;
        boolean elim, centerDone;
        int cd;
        final List<BlockPos> todo = new ArrayList<>();
    }

    private final MinecraftServer server;
    private final ServerLevel level;
    private final UUID pid;
    private final String pname;
    private final Vec3 home;
    private final List<P> parts = new ArrayList<>();
    private final List<BlockPos> centerChests = new ArrayList<>();
    private BlockPos c;
    private boolean started, bridges;
    private int ticks, endAt;

    private Skywars(ServerPlayer p) {
        level = (ServerLevel) p.level();
        server = level.getServer();
        pid = p.getUUID();
        pname = p.getScoreboardName();
        home = p.position();
    }

    static boolean active() { return cur != null; }

    static void start(ServerPlayer p) {
        ServerLevel level = (ServerLevel) p.level();
        MinecraftServer s = level.getServer();
        String msg = null;
        if (level != s.overworld()) msg = "Mulai dari Overworld dulu.";
        else if (cur != null || Match.current() != null || Bedwars.active() || CrystalPvp.active() || Gem.active() || Duels.active()) msg = "Ketik /practice stop dulu.";
        else if (!p.getInventory().isEmpty()) msg = "Simpan barangmu dulu: inventory harus kosong (barang minigame dihapus saat selesai).";
        if (msg != null) { p.sendSystemMessage(Component.literal(msg)); return; }
        cur = new Skywars(p);
        BlockPos land = Arena.findLand(level, p.getBlockX(), p.getBlockZ(), 600, 1200);
        cur.c = new BlockPos(land.getX(), Math.min(200, land.getY() + 45), land.getZ());
        Cmd.run(s, "forceload add " + (cur.c.getX() - 56) + " " + (cur.c.getZ() - 56) + " " + (cur.c.getX() + 56) + " " + (cur.c.getZ() + 56));
        Cmd.run(s, "gamerule spawn_mobs false");
        Cmd.run(s, "time set day");
        Cmd.run(s, "weather clear");
        Cmd.run(s, "gamemode spectator " + cur.pname);
        Cmd.run(s, "tp " + cur.pname + " " + cur.c.getX() + " " + (cur.c.getY() + 12) + " " + cur.c.getZ());
        Cmd.run(s, "title " + cur.pname + " title \"Menyiapkan Skywars...\"");
    }

    static void stop(MinecraftServer server) {
        if (cur == null) return;
        cur.cleanup();
        cur = null;
    }

    static void tick(MinecraftServer server) {
        if (cur == null) return;
        if (cur.server != server) { cur = null; return; }
        cur.update();
    }

    static boolean allowDamage(LivingEntity victim, Entity attacker) {
        return cur == null || cur.find(victim) == null || cur.ticks >= FIGHT;
    }

    /** Dipakai tes otomatis. */
    static String report() {
        if (cur == null) return null;
        int alive = 0, gear = 0;
        for (P p : cur.parts) {
            if (p.elim) continue;
            alive++;
            if (p.bot != null) for (int s = 0; s < Gear.SLOTS.length; s++) if (Gear.rank(s, p.bot.getItemBySlot(Gear.SLOTS[s])) > 0) gear++;
        }
        return "mulai=" + cur.started + " jembatan=" + cur.bridges + " hidup=" + alive + " gear_bot=" + gear;
    }

    private P find(Entity e) {
        for (P p : parts) if (p.ent == e) return p;
        return null;
    }

    private final List<BlockPos> log = new ArrayList<>();

    private void set(BlockPos pos, BlockState s) { MapKit.set(level, log, pos, s); }

    private BlockPos chest(BlockPos pos, boolean rich) {
        set(pos, Blocks.CHEST.defaultBlockState());
        if (level.getBlockEntity(pos) instanceof Container ch) {
            Arena.fillChest(ch);
            if (rich) ch.setItem(0, new ItemStack(Gear.TIERS[RANDOM.nextInt(5)][2]));
            ch.setChanged();
        }
        return pos;
    }

    private BlockPos polar(double radius, int i) {
        double a = i * Math.PI * 2 / N;
        return c.offset((int) Math.round(Math.cos(a) * radius), 0, (int) Math.round(Math.sin(a) * radius));
    }

    private void begin(ServerPlayer pl) {
        MapKit.island(level, log, c, 10, Blocks.GRASS_BLOCK.defaultBlockState());
        for (int sx : new int[] {-6, 6}) for (int sz : new int[] {-6, 6}) {
            MapKit.pillar(level, log, c.offset(sx, 1, sz), 8, Blocks.STONE_BRICKS.defaultBlockState());
        }
        Extras.ores(level, log, c, true);
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4;
            centerChests.add(chest(c.offset((int) Math.round(Math.cos(a) * 3), 1, (int) Math.round(Math.sin(a) * 3)), k % 2 == 0));
        }
        for (int i = 0; i < N; i++) {
            BlockPos is = polar(32, i);
            MapKit.island(level, log, is, 5, Blocks.GRASS_BLOCK.defaultBlockState());
            MapKit.tree(level, log, is.offset(0, 1, -3));
            Extras.ores(level, log, is, false);
            P p = new P();
            p.todo.add(chest(is.offset(2, 1, 0), false));
            p.todo.add(chest(is.offset(-2, 1, 0), false));
            if (i == 0) {
                p.player = pl;
                p.ent = pl;
                Cmd.run(server, "give " + pname + " minecraft:iron_pickaxe[enchantments={\"minecraft:efficiency\":3}]");
                Cmd.run(server, "tp " + pname + " " + (is.getX() + 0.5) + " " + (is.getY() + 1) + " " + (is.getZ() + 0.5));
            } else {
                BotEntity m = new BotEntity(ModEntities.BOT, level);
                m.setPos(is.getX() + 0.5, is.getY() + 1, is.getZ() + 0.5);
                m.setCustomName(Component.literal(BotNames.ALL.get(i - 1)));
                m.setCustomNameVisible(true);
                m.setPersistenceRequired();
                level.addFreshEntity(m);
                p.bot = m;
                p.ent = m;
            }
            parts.add(p);
        }
        started = true;
        Cmd.run(server, "gamemode survival " + pname);
        Cmd.run(server, "effect give " + pname + " minecraft:saturation 1 20");
        Cmd.run(server, "title " + pname + " title \"SKYWARS\"");
        say("Buka chest di pulaumu. Damai 30 detik, jembatan ke tengah muncul di detik ke-60. Jadilah yang terakhir hidup!");
    }

    private void say(String text) {
        ServerPlayer p = server.getPlayerList().getPlayer(pid);
        if (p != null) p.sendSystemMessage(Component.literal(text));
    }

    private void update() {
        ticks++;
        ServerPlayer pl = server.getPlayerList().getPlayer(pid);
        if (pl == null) { stop(server); return; }
        if (!started) { if (ticks == 60) { begin(pl); ticks = 0; } return; }
        if (endAt > 0) { if (ticks >= endAt) stop(server); return; }
        if (ticks == FIGHT) Cmd.run(server, "title " + pname + " title \"BERTARUNG!\"");
        if (ticks == BRIDGE) { buildBridges(); bridges = true; say("Jembatan ke tengah muncul!"); }
        for (int i = 0; i < parts.size(); i++) {
            P p = parts.get(i);
            if (p.bot != null && !p.elim && (ticks + i) % 5 == 0) think(p);
        }
        if (ticks % 20 == 0) second(pl);
    }

    private void buildBridges() {
        for (int i = 0; i < N; i++) {
            double a = i * Math.PI * 2 / N;
            for (int k = 5; k <= 29; k++) for (int w = -1; w <= 1; w++) {
                set(c.offset((int) Math.round(Math.cos(a) * k - Math.sin(a) * w), 0, (int) Math.round(Math.sin(a) * k + Math.cos(a) * w)),
                    Blocks.OAK_PLANKS.defaultBlockState());
            }
        }
    }

    private void second(ServerPlayer pl) {
        int alive = 0;
        P last = null;
        for (P p : parts) {
            if (p.elim) continue;
            if (!p.ent.isAlive()) { p.elim = true; say(p.ent.getName().getString() + " tersingkir!"); continue; }
            if (p.ent.getY() < c.getY() - 12) p.ent.hurtServer(level, level.damageSources().generic(), 1000f);
            alive++;
            last = p;
        }
        Cmd.run(server, "title " + pname + " actionbar \"Pemain tersisa: " + alive + "\"");
        if (alive <= 1) {
            boolean won = last != null && last.player != null;
            Cmd.run(server, "title " + pname + " title \"" + (won ? "KAMU MENANG!" : "KAMU KALAH") + "\"");
            say(last == null ? "Semua tersingkir." : last.ent.getName().getString() + " menang!");
            endAt = ticks + 100;
        }
    }

    // ---------- otak bot ----------

    private LivingEntity nearest(P me, double range) {
        LivingEntity best = null;
        double bd = range * range;
        for (P o : parts) {
            if (o == me || o.elim || !o.ent.isAlive()) continue;
            double d = me.bot.distanceToSqr(o.ent);
            if (d < bd) { bd = d; best = o.ent; }
        }
        return best;
    }

    private void fight(P b, LivingEntity en) {
        BotEntity m = b.bot;
        m.getLookControl().setLookAt(en, 30.0f, 30.0f);
        if (m.distanceToSqr(en) > 2.5 * 2.5) {
            m.getNavigation().moveTo(en, 1.15);
        } else if (b.cd == 0 && m.hasLineOfSight(en)) {
            m.swing(InteractionHand.MAIN_HAND);
            m.doHurtTarget(level, en);
            b.cd = 15;
        }
    }

    /** Bot mengambil perlengkapan yang lebih bagus dari chest. */
    private void loot(P b, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof Container ch)) return;
        int taken = 0;
        for (int i = 0; i < ch.getContainerSize() && taken < 5; i++) {
            int s = Gear.upgradeSlot(b.bot, ch.getItem(i));
            if (s < 0) continue;
            ItemStack old = b.bot.getItemBySlot(Gear.SLOTS[s]).copy();
            b.bot.setItemSlot(Gear.SLOTS[s], ch.getItem(i).copy());
            ch.setItem(i, old);
            taken++;
        }
        ch.setChanged();
    }

    private void think(P b) {
        BotEntity m = b.bot;
        b.cd = Math.max(0, b.cd - 5);
        if (ticks >= FIGHT) {
            LivingEntity en = nearest(b, 6);
            if (en != null) { fight(b, en); return; }
        }
        if (!b.todo.isEmpty()) {
            BlockPos t = b.todo.get(0);
            if (m.distanceToSqr(t.getX() + 0.5, t.getY(), t.getZ() + 0.5) < 3 * 3) {
                loot(b, t);
                b.todo.remove(0);
            } else {
                m.getNavigation().moveTo(t.getX() + 0.5, t.getY() + 1, t.getZ() + 0.5, 1.0);
            }
            return;
        }
        if (!bridges || ticks < FIGHT) return;
        if (!b.centerDone) {
            List<BlockPos> pick = new ArrayList<>(centerChests);
            Collections.shuffle(pick, RANDOM);
            b.todo.addAll(pick.subList(0, 3));
            b.centerDone = true;
            return;
        }
        LivingEntity en = nearest(b, 999);
        if (en != null) fight(b, en);
    }

    private void cleanup() {
        Cmd.run(server, "kill @e[type=perang:bot]");
        if (started) {
            for (BlockPos p : new ArrayList<>(log)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        }
        Cmd.run(server, "kill @e[type=minecraft:item,x=" + c.getX() + ",y=" + c.getY() + ",z=" + c.getZ() + ",distance=..60]");
        Cmd.run(server, "forceload remove " + (c.getX() - 56) + " " + (c.getZ() - 56) + " " + (c.getX() + 56) + " " + (c.getZ() + 56));
        Cmd.run(server, "gamerule spawn_mobs true");
        ServerPlayer pl = server.getPlayerList().getPlayer(pid);
        if (pl != null) pl.getInventory().clearContent();
        Cmd.run(server, "gamemode survival " + pname);
        Cmd.run(server, String.format(Locale.ROOT, "execute in minecraft:overworld run tp %s %.2f %.2f %.2f", pname, home.x, home.y, home.z));
    }
}
