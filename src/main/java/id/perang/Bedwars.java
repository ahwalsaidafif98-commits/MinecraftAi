package id.perang;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;

/** Bedwars: 4 tim x 4 (kamu + 15 bot). Hancurkan bed lawan, jaga bedmu. */
final class Bedwars {
    private static final String[] IDS = {"red", "blue", "green", "yellow"};
    static final String[] NAMES = {"Merah", "Biru", "Hijau", "Kuning"};
    static final String[] COLORS = {"red", "blue", "green", "yellow"};
    static final Block[] WOOL = blocks("_wool");
    static final Item[] WOOL_ITEM = items("_wool");
    static final Block[] BED = blocks("_bed");
    // Variasi warna digabung di 26.2, jadi diambil lewat registry

    private static Block[] blocks(String suffix) {
        Block[] r = new Block[4];
        for (int i = 0; i < 4; i++) r[i] = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(IDS[i] + suffix));
        return r;
    }

    private static Item[] items(String suffix) {
        Item[] r = new Item[4];
        for (int i = 0; i < 4; i++) r[i] = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(IDS[i] + suffix));
        return r;
    }

    static final Direction[] DIR = {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};
    static final int[] COST = {8, 20, 40, 70, 110, 160};   // poin bot untuk tiap peningkatan gear
    static final Item[][] SETS = {
        {Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS},
        {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS},
        {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS}};
    static final Item[] SWORDS = {Items.STONE_SWORD, Items.IRON_SWORD, Items.DIAMOND_SWORD};

    private static Bedwars cur;

    private static final class P {
        LivingEntity ent;
        ServerPlayer player;
        BotEntity bot;
        int team, cd, pts, tier, brk;
        boolean elim, attacker;
    }

    private final MinecraftServer server;
    private final ServerLevel level;
    private final UUID pid;
    private final String pname;
    private final Vec3 home;
    private final List<P> parts = new ArrayList<>();
    private final BlockPos[] foot = new BlockPos[4], spawn = new BlockPos[4], gen = new BlockPos[4];
    private final boolean[] bedDown = new boolean[4];
    private BlockPos c;
    private boolean started;
    private int ticks, endAt;

    private Bedwars(ServerPlayer p) {
        level = (ServerLevel) p.level();
        server = level.getServer();
        pid = p.getUUID();
        pname = p.getScoreboardName();
        home = p.position();
    }

    // ---------- umum ----------

    static boolean active() { return cur != null; }

    static boolean inGame(ServerPlayer p) { return cur != null && cur.started && p.getUUID().equals(cur.pid); }

    static void start(ServerPlayer p) {
        ServerLevel level = (ServerLevel) p.level();
        MinecraftServer s = level.getServer();
        String msg = null;
        if (level != s.overworld()) msg = "Mulai dari Overworld dulu.";
        else if (cur != null || CrystalPvp.active() || Duels.active()) msg = "Ketik /practice stop dulu.";
        else if (!p.getInventory().isEmpty()) msg = "Simpan barangmu dulu: inventory harus kosong (barang minigame akan dihapus saat selesai).";
        if (msg != null) { p.sendSystemMessage(Component.literal(msg)); return; }
        cur = new Bedwars(p);
        BlockPos land = Arena.findLand(level, p.getBlockX(), p.getBlockZ(), 600, 1200);
        cur.c = new BlockPos(land.getX(), Math.min(200, land.getY() + 45), land.getZ());
        Cmd.run(s, "forceload add " + (cur.c.getX() - 56) + " " + (cur.c.getZ() - 56) + " " + (cur.c.getX() + 56) + " " + (cur.c.getZ() + 56));
        Cmd.run(s, "gamerule spawn_mobs false");
        Cmd.run(s, "time set day");
        Cmd.run(s, "weather clear");
        Cmd.run(s, "gamemode spectator " + cur.pname);
        Cmd.run(s, "tp " + cur.pname + " " + cur.c.getX() + " " + (cur.c.getY() + 12) + " " + cur.c.getZ());
        Cmd.run(s, "title " + cur.pname + " title \"Menyiapkan Bedwars...\"");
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
        if (cur == null) return true;
        P v = cur.find(victim), a = cur.find(attacker);
        if (v == null) return true;
        if (!cur.started) return false;
        return a == null || a.team != v.team;
    }

    static boolean allowDeath(LivingEntity e) {
        if (cur == null) return true;
        P p = cur.find(e);
        return p == null || cur.died(p);
    }

    /** Dipakai tes otomatis. */
    static String report() {
        if (cur == null) return null;
        int alive = 0, tiers = 0;
        for (P p : cur.parts) { if (!p.elim) alive++; tiers += p.tier; }
        StringBuilder pos = new StringBuilder();
        for (P p : cur.parts) {
            if (p.bot != null && p.attacker) pos.append(" [t").append(p.team).append(" ").append(p.elim ? "X" : "")
                .append((int) (p.ent.getX() - cur.c.getX())).append(",").append((int) (p.ent.getY() - cur.c.getY())).append(",")
                .append((int) (p.ent.getZ() - cur.c.getZ())).append(" brk").append(p.brk).append(" nav=")
                .append(!p.bot.getNavigation().isDone()).append("]");
        }
        return pos + " mulai=" + cur.started + " bed=" + !cur.bedDown[0] + "/" + !cur.bedDown[1] + "/" + !cur.bedDown[2] + "/"
            + !cur.bedDown[3] + " hidup=" + alive + " total_tier=" + tiers;
    }

    // ---------- persiapan ----------

    private final List<BlockPos> log = new ArrayList<>();

    private void set(BlockPos pos, BlockState s) { MapKit.set(level, log, pos, s); }

    private void build() {
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
        MapKit.island(level, log, c, 9, grass);
        set(c, Blocks.EMERALD_BLOCK.defaultBlockState());
        set(c.offset(3, 0, 3), Blocks.DIAMOND_BLOCK.defaultBlockState());
        set(c.offset(-3, 0, -3), Blocks.DIAMOND_BLOCK.defaultBlockState());
        for (int sx : new int[] {-5, 5}) for (int sz : new int[] {-5, 5}) {
            MapKit.pillar(level, log, c.offset(sx, 1, sz), 6, Blocks.STONE_BRICKS.defaultBlockState());
        }
        for (int t = 0; t < 4; t++) {
            Direction d = DIR[t], side = d.getClockWise();
            BlockPos base = c.relative(d, 26);
            MapKit.island(level, log, base, 6, grass);
            for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
                int q = x * x + z * z;
                if (q > 25 && q <= 36) set(base.offset(x, 0, z), WOOL[t].defaultBlockState());
            }
            for (int k = 5; k <= 22; k++) for (int w = -1; w <= 1; w++) set(c.relative(d, k).relative(side, w), Blocks.OAK_PLANKS.defaultBlockState());
            foot[t] = base.above();
            BlockState bed = BED[t].defaultBlockState().setValue(BedBlock.FACING, d);
            set(foot[t], bed.setValue(BedBlock.PART, BedPart.FOOT));
            set(foot[t].relative(d), bed.setValue(BedBlock.PART, BedPart.HEAD));
            gen[t] = base.relative(side, 2);
            set(gen[t], Blocks.IRON_BLOCK.defaultBlockState());
            spawn[t] = base.relative(d.getOpposite(), 2).above();
            for (int sx : new int[] {-4, 4}) for (int sz : new int[] {-4, 4}) {
                MapKit.pillar(level, log, base.offset(sx, 1, sz), 3, WOOL[t].defaultBlockState());
            }
            set(base.relative(side, -3).above(), Blocks.ENDER_CHEST.defaultBlockState());
            set(base.relative(side, -3).relative(d, 1).above(), Blocks.CRAFTING_TABLE.defaultBlockState());
        }
    }

    private void begin(ServerPlayer pl) {
        build();
        started = true;
        int k = 0;
        for (int t = 0; t < 4; t++) {
            for (int j = 0; j < 4; j++) {
                BlockPos sp = spawn[t].relative(DIR[t].getClockWise(), -3 + 2 * j);
                P p = new P();
                p.team = t;
                if (t == 0 && j == 0) {
                    p.player = pl;
                    p.ent = pl;
                    Cmd.run(server, "tp " + pname + " " + (sp.getX() + 0.5) + " " + sp.getY() + " " + (sp.getZ() + 0.5));
                } else {
                    BotEntity m = new BotEntity(ModEntities.BOT, level);
                    m.setPos(sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5);
                    m.setCustomName(Component.literal(BotNames.ALL.get(k++)));
                    m.setCustomNameVisible(true);
                    m.setPersistenceRequired();
                    m.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.WOODEN_SWORD));
                    level.addFreshEntity(m);
                    p.bot = m;
                    p.ent = m;
                    p.attacker = j < 2 || (t == 0 && j == 2);
                }
                parts.add(p);
            }
        }
        for (int t = 0; t < 4; t++) {
            Cmd.run(server, "team remove bw" + t);
            Cmd.run(server, "team add bw" + t);
            Cmd.run(server, "team modify bw" + t + " color " + COLORS[t]);
        }
        for (P p : parts) Cmd.run(server, "team join bw" + p.team + " " + sel(p));
        pl.getInventory().add(new ItemStack(Items.WOODEN_SWORD));
        Cmd.run(server, "gamemode survival " + pname);
        Cmd.run(server, "effect give " + pname + " minecraft:saturation 1 20");
        Cmd.run(server, "title " + pname + " title \"BEDWARS - Tim Merah\"");
        say("Hancurkan bed lawan, jaga bedmu! Ambil besi/emas dari generator. /shop untuk beli, /sell untuk jual.");
    }

    private String sel(P p) { return p.player != null ? p.player.getScoreboardName() : p.bot.getStringUUID(); }

    private void say(String text) {
        ServerPlayer p = server.getPlayerList().getPlayer(pid);
        if (p != null) p.sendSystemMessage(Component.literal(text));
    }

    private P find(Entity e) {
        for (P p : parts) if (p.ent == e) return p;
        return null;
    }

    private boolean bedAlive(int t) { return level.getBlockState(foot[t]).is(BED[t]); }

    // ---------- jalannya game ----------

    private void update() {
        ticks++;
        ServerPlayer pl = server.getPlayerList().getPlayer(pid);
        if (pl == null) { stop(server); return; }
        if (!started) { if (ticks == 60) begin(pl); return; }
        if (endAt > 0) { if (ticks >= endAt) stop(server); return; }
        for (int t = 0; t < 4; t++) {
            if (ticks % 40 == 0) drop(gen[t], Items.IRON_INGOT);
            if (ticks % 160 == 0) drop(gen[t], Items.GOLD_INGOT);
        }
        if (ticks % 600 == 0) { drop(c.offset(3, 0, 3), Items.DIAMOND); drop(c.offset(-3, 0, -3), Items.DIAMOND); }
        if (ticks % 1200 == 0) drop(c, Items.EMERALD);
        for (int i = 0; i < parts.size(); i++) {
            P p = parts.get(i);
            if (p.bot != null && !p.elim && (ticks + i) % 5 == 0) think(p);
        }
        if (ticks % 20 == 0) second();
    }

    private void drop(BlockPos base, Item item) {
        ItemEntity e = new ItemEntity(level, base.getX() + 0.5, base.getY() + 1.2, base.getZ() + 0.5, new ItemStack(item));
        e.setDeltaMovement(0, 0.1, 0);
        level.addFreshEntity(e);
    }

    private void second() {
        Set<Integer> alive = new HashSet<>();
        for (P p : parts) {
            if (p.elim) continue;
            if (p.bot != null && !p.bot.isAlive()) { p.elim = true; continue; }
            if (p.ent.getY() < c.getY() - 12 && died(p) && p.bot != null) {
                p.ent.hurtServer(level, level.damageSources().generic(), 1000f);
            }
            if (p.bot != null) {
                p.pts += 1 + ticks / 2400;
                while (p.tier < COST.length && p.pts >= COST[p.tier]) upgrade(p);
            }
            if (!p.elim) alive.add(p.team);
        }
        int best = 0;
        for (P p : parts) if (p.bot != null) best = Math.max(best, p.tier);
        P me = null;
        for (P p : parts) if (p.player != null) me = p;
        while (me != null && !me.elim && myTier < best) mine(me, myTier++);
        StringBuilder bar = new StringBuilder();
        for (int t = 0; t < 4; t++) {
            boolean a = bedAlive(t);
            if (!a && !bedDown[t]) { bedDown[t] = true; say("Bed tim " + NAMES[t] + " hancur!"); }
            bar.append(NAMES[t]).append(a ? ": bed ada   " : ": tanpa bed   ");
        }
        Cmd.run(server, "title " + pname + " actionbar \"" + bar + "\"");
        if (alive.size() <= 1) {
            String who = alive.isEmpty() ? "Tidak ada" : "Tim " + NAMES[alive.iterator().next()];
            say(who + " menang!");
            Cmd.run(server, "title " + pname + " title \"" + who.toUpperCase(Locale.ROOT) + " MENANG\"");
            endAt = ticks + 100;
        }
    }

    private int myTier;
    private static final String[] ARMOR_SLOT = {"armor.head", "armor.chest", "armor.legs", "armor.feet"};
    private static final String[] PICKS = {"stone_pickaxe", "iron_pickaxe", "diamond_pickaxe"};
    private static final String[] AXES = {"stone_axe", "iron_axe", "diamond_axe"};

    /** Gear bot naik tingkat, gear pemain ikut naik (pedang + beliung + kapak, atau armor). */
    private void mine(P me, int i) {
        String w = sel(me);
        if (i % 2 == 0) {
            String old = i == 0 ? "wooden" : i == 2 ? "stone" : "iron";
            for (String tool : new String[] {"sword", "pickaxe", "axe"}) Cmd.run(server, "clear " + w + " minecraft:" + old + "_" + tool);
            Cmd.run(server, "give " + w + " minecraft:" + BuiltInRegistries.ITEM.getKey(SWORDS[i / 2]).getPath());
            Cmd.run(server, "give " + w + " minecraft:" + PICKS[i / 2]);
            Cmd.run(server, "give " + w + " minecraft:" + AXES[i / 2]);
        } else {
            for (int k = 0; k < 4; k++) {
                Cmd.run(server, "item replace entity " + w + " " + ARMOR_SLOT[k] + " with minecraft:"
                    + BuiltInRegistries.ITEM.getKey(SETS[i / 2][k]).getPath());
            }
        }
        Cmd.run(server, "tellraw " + w + " {\"text\":\"Gear tim naik tingkat! Perlengkapanmu ikut di-upgrade.\",\"color\":\"green\"}");
    }

    private void upgrade(P p) {
        int i = p.tier++;
        if (i % 2 == 0) {
            p.bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(SWORDS[i / 2]));
        } else {
            for (int s = 0; s < 4; s++) p.bot.setItemSlot(Gear.SLOTS[s], new ItemStack(SETS[i / 2][s]));
        }
    }

    /** Dipanggil saat peserta akan mati. false = batal mati (respawn atau jadi penonton). */
    private boolean died(P p) {
        if (p.elim) return true;
        LivingEntity e = p.ent;
        if (started && bedAlive(p.team)) {
            BlockPos sp = spawn[p.team];
            e.setHealth(e.getMaxHealth());
            if (p.player != null) {
                Cmd.run(server, "tp " + pname + " " + (sp.getX() + 0.5) + " " + sp.getY() + " " + (sp.getZ() + 0.5));
            } else {
                p.bot.teleportTo(sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5);
            }
            Cmd.run(server, "effect give " + sel(p) + " minecraft:resistance 4 4");
            return false;
        }
        p.elim = true;
        say(e.getName().getString() + " tersingkir!");
        if (p.player == null) return true;
        e.setHealth(e.getMaxHealth());
        Cmd.run(server, "gamemode spectator " + pname);
        Cmd.run(server, "tp " + pname + " " + c.getX() + " " + (c.getY() + 8) + " " + c.getZ());
        say("Kamu tersingkir. Tonton sampai selesai, atau /practice stop.");
        return false;
    }

    // ---------- otak bot ----------

    private LivingEntity nearest(P me, double range) {
        LivingEntity best = null;
        double bd = range * range;
        for (P o : parts) {
            if (o.team == me.team || o.elim || !o.ent.isAlive()) continue;
            if (o.player != null && (o.player.isSpectator() || o.player.isCreative())) continue;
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

    private void think(P b) {
        BotEntity m = b.bot;
        b.cd = Math.max(0, b.cd - 5);
        LivingEntity en = nearest(b, b.attacker ? 4 : 8);   // penyerang fokus ke bed
        if (en != null) { fight(b, en); return; }
        if (!b.attacker) {   // penjaga: tetap dekat bednya
            BlockPos sp = spawn[b.team];
            if (m.distanceToSqr(sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5) > 36) m.getNavigation().moveTo(sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5, 1.0);
            return;
        }
        int target = -1;
        double best = Double.MAX_VALUE;
        for (int t = 0; t < 4; t++) {
            if (t == b.team || !bedAlive(t)) continue;
            double d = m.distanceToSqr(foot[t].getX() + 0.5, foot[t].getY(), foot[t].getZ() + 0.5);
            if (d < best) { best = d; target = t; }
        }
        if (target < 0) {
            en = nearest(b, 999);
            if (en != null) fight(b, en);
            return;
        }
        BlockPos bed = foot[target];
        if (best < 3.5 * 3.5) {
            m.getNavigation().stop();
            m.getLookControl().setLookAt(bed.getX() + 0.5, bed.getY() + 0.5, bed.getZ() + 0.5);
            m.swing(InteractionHand.MAIN_HAND);
            b.brk += 5;
            if (b.brk >= 40) { level.destroyBlock(bed, false); b.brk = 0; }
        } else {
            b.brk = 0;
            m.getNavigation().moveTo(bed.getX() + 0.5, bed.getY(), bed.getZ() + 0.5, 1.0);
        }
    }

    // ---------- selesai ----------

    private void cleanup() {
        Cmd.run(server, "kill @e[type=perang:bot]");
        for (int t = 0; t < 4; t++) Cmd.run(server, "team remove bw" + t);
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
