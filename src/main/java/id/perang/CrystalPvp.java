package id.perang;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Crystal PvP: kamu + 3 bot (Hijau) melawan 4 bot (Merah) di arena obsidian. Pakai end crystal dan totem. */
final class CrystalPvp {
    static final int FIGHT = 200, LIMIT = 9600;   // 10 detik bersiap, batas waktu 8 menit
    static final Item[] ARMOR = {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS};
    private static final Random RANDOM = new Random();
    private static CrystalPvp cur;
    static int placed;

    private static final class P {
        LivingEntity ent;
        ServerPlayer player;
        BotEntity bot;
        int team, cd, ccd, heal, totems = 4, apples = 12;
        boolean elim;
        EndCrystal crystal;
    }

    private final MinecraftServer server;
    private final ServerLevel level;
    private final UUID pid;
    private final String pname;
    private final Vec3 home;
    private final List<P> parts = new ArrayList<>();
    private BlockPos c;
    private boolean started;
    private int ticks, endAt;

    private CrystalPvp(ServerPlayer p) {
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
        else if (cur != null || Match.current() != null || Bedwars.active() || Skywars.active() || Gem.active() || Duels.active()) msg = "Ketik /practice stop dulu.";
        else if (!p.getInventory().isEmpty()) msg = "Simpan barangmu dulu: inventory harus kosong (barang minigame dihapus saat selesai).";
        if (msg != null) { p.sendSystemMessage(Component.literal(msg)); return; }
        cur = new CrystalPvp(p);
        BlockPos land = Arena.findLand(level, p.getBlockX(), p.getBlockZ(), 600, 1200);
        cur.c = new BlockPos(land.getX(), Math.min(200, land.getY() + 45), land.getZ());
        Cmd.run(s, "forceload add " + (cur.c.getX() - 32) + " " + (cur.c.getZ() - 32) + " " + (cur.c.getX() + 32) + " " + (cur.c.getZ() + 32));
        Cmd.run(s, "gamerule spawn_mobs false");
        Cmd.run(s, "time set day");
        Cmd.run(s, "weather clear");
        Cmd.run(s, "gamemode spectator " + cur.pname);
        Cmd.run(s, "tp " + cur.pname + " " + cur.c.getX() + " " + (cur.c.getY() + 12) + " " + cur.c.getZ());
        Cmd.run(s, "title " + cur.pname + " title \"Menyiapkan Crystal PvP...\"");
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
        P v = cur.find(victim);
        if (v == null) return true;
        if (cur.ticks < FIGHT) return false;
        P a = cur.find(attacker);
        return a == null || a.team != v.team;
    }

    /** Dipakai tes otomatis. */
    static String report() {
        if (cur == null) return null;
        int[] alive = new int[2];
        int totems = 0;
        for (P p : cur.parts) { if (!p.elim) alive[p.team]++; totems += p.totems; }
        StringBuilder d = new StringBuilder();
        for (P p : cur.parts) {
            d.append(" [").append(p.team).append(p.elim ? "X " : " ").append((int) p.ent.getHealth()).append("hp ")
                .append((int) (p.ent.getX() - cur.c.getX())).append(",").append((int) (p.ent.getZ() - cur.c.getZ()))
                .append(" ccd").append(p.ccd).append(" tot").append(p.totems).append("]");
        }
        return d + " mulai=" + cur.started + " hidup(hijau/merah)=" + alive[0] + "/" + alive[1] + " crystal_dipasang=" + placed + " sisa_totem=" + totems;
    }

    private P find(Entity e) {
        for (P p : parts) if (p.ent == e) return p;
        return null;
    }

    private void set(BlockPos pos, BlockState s) { level.setBlock(pos, s, 2); }

    private void begin(ServerPlayer pl) {
        BlockState obs = Blocks.OBSIDIAN.defaultBlockState();
        for (int x = -20; x <= 20; x++) for (int z = -20; z <= 20; z++) {
            set(c.offset(x, 0, z), obs);
            if (Math.abs(x) == 20 || Math.abs(z) == 20) for (int y = 1; y <= 5; y++) set(c.offset(x, y, z), obs);
        }
        for (int i = 0; i < 14; i++) {
            int x = RANDOM.nextInt(23) - 11, z = RANDOM.nextInt(31) - 15, h = 2 + RANDOM.nextInt(2);
            for (int y = 1; y <= h; y++) set(c.offset(x, y, z), obs);
        }
        for (int team = 0; team < 2; team++) {
            for (int j = 0; j < 4; j++) {
                P p = new P();
                p.team = team;
                BlockPos sp = c.offset(team == 0 ? -17 : 17, 1, j * 4 - 6);
                for (int y = 0; y <= 2; y++) set(sp.above(y), Blocks.AIR.defaultBlockState());   // pastikan tempat berdiri kosong
                if (team == 0 && j == 0) {
                    p.player = pl;
                    p.ent = pl;
                    Cmd.run(server, "tp " + pname + " " + (sp.getX() + 0.5) + " " + sp.getY() + " " + (sp.getZ() + 0.5));
                    kit(pl);
                } else {
                    BotEntity m = new BotEntity(ModEntities.BOT, level);
                    m.setPos(sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5);
                    m.setCustomName(Component.literal(BotNames.ALL.get(parts.size() - 1)));
                    m.setCustomNameVisible(true);
                    m.setPersistenceRequired();
                    for (int s = 0; s < 4; s++) m.setItemSlot(Gear.SLOTS[s], new ItemStack(ARMOR[s]));
                    m.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
                    m.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
                    level.addFreshEntity(m);
                    p.bot = m;
                    p.ent = m;
                }
                parts.add(p);
            }
        }
        for (int t = 0; t < 2; t++) {
            Cmd.run(server, "team remove cp" + t);
            Cmd.run(server, "team add cp" + t);
            Cmd.run(server, "team modify cp" + t + " color " + (t == 0 ? "green" : "red"));
            Cmd.run(server, "team modify cp" + t + " friendlyFire false");
        }
        for (P p : parts) Cmd.run(server, "team join cp" + p.team + " " + (p.player != null ? pname : p.bot.getStringUUID()));
        started = true;
        ticks = 0;
        Cmd.run(server, "gamemode survival " + pname);
        Cmd.run(server, "title " + pname + " title \"CRYSTAL PVP\"");
        say("Tim Hijau (kamu + 3 bot) lawan tim Merah. Pasang end crystal di lantai obsidian lalu pukul untuk meledak. Mulai dalam 10 detik!");
    }

    private void kit(ServerPlayer pl) {
        for (int s = 0; s < 4; s++) pl.setItemSlot(Gear.SLOTS[s], new ItemStack(ARMOR[s]));
        pl.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        pl.getInventory().add(new ItemStack(Items.NETHERITE_SWORD));
        pl.getInventory().add(new ItemStack(Items.END_CRYSTAL, 64));
        pl.getInventory().add(new ItemStack(Items.GOLDEN_APPLE, 32));
        pl.getInventory().add(new ItemStack(Items.TOTEM_OF_UNDYING, 6));
    }

    private void say(String text) {
        ServerPlayer p = server.getPlayerList().getPlayer(pid);
        if (p != null) p.sendSystemMessage(Component.literal(text));
    }

    private void update() {
        ticks++;
        ServerPlayer pl = server.getPlayerList().getPlayer(pid);
        if (pl == null) { stop(server); return; }
        if (!started) { if (ticks == 60) begin(pl); return; }
        if (endAt > 0) { if (ticks >= endAt) stop(server); return; }
        if (ticks == FIGHT) Cmd.run(server, "title " + pname + " title \"MULAI!\"");
        for (int i = 0; i < parts.size(); i++) {
            P p = parts.get(i);
            if (p.bot != null && !p.elim && (ticks + i) % 5 == 0) think(p);
        }
        if (ticks % 20 == 0) second();
    }

    private void second() {
        int[] alive = new int[2];
        for (P p : parts) {
            if (p.elim) continue;
            if (!p.ent.isAlive()) { p.elim = true; say(p.ent.getName().getString() + " tumbang!"); continue; }
            if (p.ent.getY() < c.getY() - 5) p.ent.hurtServer(level, level.damageSources().generic(), 1000f);
            alive[p.team]++;
        }
        Cmd.run(server, "title " + pname + " actionbar \"Hijau: " + alive[0] + "   Merah: " + alive[1] + "\"");
        String result = alive[0] == 0 || alive[1] == 0 ? (alive[0] > 0 ? "TIM HIJAU MENANG" : alive[1] > 0 ? "TIM MERAH MENANG" : "SERI")
            : ticks > FIGHT + LIMIT ? "WAKTU HABIS" : null;
        if (result != null) {
            Cmd.run(server, "title " + pname + " title \"" + result + "\"");
            say(result + (alive[0] > 0 && alive[1] == 0 ? " - kamu menang!" : ""));
            endAt = ticks + 100;
        }
    }

    // ---------- otak bot ----------

    private LivingEntity nearest(P me) {
        LivingEntity best = null;
        double bd = Double.MAX_VALUE;
        for (P o : parts) {
            if (o.team == me.team || o.elim || !o.ent.isAlive()) continue;
            if (o.player != null && (o.player.isSpectator() || o.player.isCreative())) continue;
            double d = me.bot.distanceToSqr(o.ent);
            if (d < bd) { bd = d; best = o.ent; }
        }
        return best;
    }

    private void think(P b) {
        BotEntity m = b.bot;
        b.cd = Math.max(0, b.cd - 5);
        b.ccd = Math.max(0, b.ccd - 5);
        b.heal = Math.max(0, b.heal - 5);
        if (ticks < FIGHT) return;
        if (m.getOffhandItem().isEmpty() && b.totems > 0) {
            m.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
            b.totems--;
        }
        if (m.getHealth() < 10 && b.apples > 0 && b.heal == 0) { m.heal(6.0f); b.apples--; b.heal = 60; }
        if (b.crystal != null) {   // ledakkan crystal yang dipasang sebelumnya, kalau bot sendiri cukup jauh
            if (!b.crystal.isRemoved() && m.distanceToSqr(b.crystal) >= 9) b.crystal.hurtServer(level, level.damageSources().generic(), 1f);
            b.crystal = null;
            return;
        }
        LivingEntity en = nearest(b);
        if (en == null) return;
        double d = Math.sqrt(m.distanceToSqr(en));
        m.getLookControl().setLookAt(en, 30.0f, 30.0f);
        if (d > 7) {
            m.getNavigation().moveTo(en, 1.2);
        } else if (d < 3) {
            if (b.cd == 0 && m.hasLineOfSight(en)) {
                m.swing(InteractionHand.MAIN_HAND);
                m.doHurtTarget(level, en);
                b.cd = 15;
            }
        } else if (b.ccd == 0 && placeCrystal(b, en)) {
            b.ccd = 40;
        } else {
            m.getNavigation().moveTo(en, 1.0);   // belum bisa pasang crystal: dekati untuk adu pedang
        }
    }

    /** Pasang crystal tepat di belakang musuh (dilihat dari bot), asal tidak ada teman di dekatnya. */
    private boolean placeCrystal(P b, LivingEntity en) {
        double dx = en.getX() - b.bot.getX(), dz = en.getZ() - b.bot.getZ();
        double len = Math.max(0.1, Math.hypot(dx, dz));
        double x = Math.floor(en.getX() + dx / len) + 0.5, z = Math.floor(en.getZ() + dz / len) + 0.5, y = c.getY() + 1;
        for (P o : parts) {
            if (o.team == b.team && !o.elim && o.ent.distanceToSqr(x, y, z) < 25) return false;
        }
        if (b.bot.distanceToSqr(x, y, z) < 9) return false;
        EndCrystal cr = new EndCrystal(level, x, y, z);
        cr.setShowBottom(false);
        level.addFreshEntity(cr);
        b.crystal = cr;
        placed++;
        return true;
    }

    private void cleanup() {
        Cmd.run(server, "kill @e[type=perang:bot]");
        Cmd.run(server, "kill @e[type=minecraft:end_crystal,x=" + c.getX() + ",y=" + c.getY() + ",z=" + c.getZ() + ",distance=..40]");
        for (int t = 0; t < 2; t++) Cmd.run(server, "team remove cp" + t);
        if (started) {
            for (int x = -20; x <= 20; x++) for (int z = -20; z <= 20; z++) for (int y = 0; y <= 5; y++) set(c.offset(x, y, z), Blocks.AIR.defaultBlockState());
        }
        Cmd.run(server, "kill @e[type=minecraft:item,x=" + c.getX() + ",y=" + c.getY() + ",z=" + c.getZ() + ",distance=..40]");
        Cmd.run(server, "forceload remove " + (c.getX() - 32) + " " + (c.getZ() - 32) + " " + (c.getX() + 32) + " " + (c.getZ() + 32));
        Cmd.run(server, "gamerule spawn_mobs true");
        ServerPlayer pl = server.getPlayerList().getPlayer(pid);
        if (pl != null) pl.getInventory().clearContent();
        Cmd.run(server, "gamemode survival " + pname);
        Cmd.run(server, String.format(Locale.ROOT, "execute in minecraft:overworld run tp %s %.2f %.2f %.2f", pname, home.x, home.y, home.z));
    }
}
