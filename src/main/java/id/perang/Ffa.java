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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** FFA (semua lawan semua): kamu + 19-29 bot di arena langit. Mode MACE atau CRYSTAL. */
final class Ffa {
    enum Mode { MACE, CRYSTAL }

    static final int FIGHT = 200, LIMIT = 7200;
    private static final Random RANDOM = new Random();
    private static Ffa cur;

    private static final class P {
        LivingEntity ent;
        ServerPlayer player;
        BotEntity bot;
        int cd, lunge, heal, ccd, totems = 6, apples = 10;
        EndCrystal crystal;
        boolean elim;
    }

    private final MinecraftServer server;
    private final ServerLevel level;
    private final UUID pid;
    private final String pname;
    private final Vec3 home;
    private final Mode mode;
    private final List<P> parts = new ArrayList<>();
    private final List<BlockPos> log = new ArrayList<>();
    private BlockPos c;
    private boolean started;
    private int ticks, endAt;

    private Ffa(ServerPlayer p, Mode mode) {
        level = (ServerLevel) p.level();
        server = level.getServer();
        pid = p.getUUID();
        pname = p.getScoreboardName();
        home = p.position();
        this.mode = mode;
    }

    static boolean active() { return cur != null; }

    static void start(ServerPlayer p, Mode mode) {
        ServerLevel level = (ServerLevel) p.level();
        MinecraftServer s = level.getServer();
        String msg = null;
        if (level != s.overworld()) msg = "Mulai dari Overworld dulu.";
        else if (cur != null || Match.current() != null || Bedwars.active() || Skywars.active() || CrystalPvp.active()) msg = "Ketik /practice stop dulu.";
        else if (!p.getInventory().isEmpty()) msg = "Simpan barangmu dulu: inventory harus kosong (barang minigame dihapus saat selesai).";
        if (msg != null) { p.sendSystemMessage(Component.literal(msg)); return; }
        cur = new Ffa(p, mode);
        BlockPos land = Arena.findLand(level, p.getBlockX(), p.getBlockZ(), 600, 1200);
        cur.c = new BlockPos(land.getX(), Math.min(200, land.getY() + 60), land.getZ());
        Cmd.run(s, "forceload add " + (cur.c.getX() - 48) + " " + (cur.c.getZ() - 48) + " " + (cur.c.getX() + 48) + " " + (cur.c.getZ() + 48));
        Cmd.run(s, "gamerule spawn_mobs false");
        Cmd.run(s, "time set day");
        Cmd.run(s, "weather clear");
        Cmd.run(s, "gamemode spectator " + cur.pname);
        Cmd.run(s, "tp " + cur.pname + " " + cur.c.getX() + " " + (cur.c.getY() + 20) + " " + cur.c.getZ());
        Cmd.run(s, "title " + cur.pname + " title \"Menyiapkan FFA...\"");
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
        int alive = 0, totems = 0;
        for (P p : cur.parts) { if (!p.elim) alive++; totems += p.totems; }
        return "peserta=" + cur.parts.size() + " hidup=" + alive + " sisa_totem=" + totems;
    }

    private P find(Entity e) {
        for (P p : parts) if (p.ent == e) return p;
        return null;
    }

    private void set(BlockPos pos, BlockState s) { MapKit.set(level, log, pos, s); }

    private void begin(ServerPlayer pl) {
        boolean cr = mode == Mode.CRYSTAL;
        BlockState stone = cr ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState();
        for (int x = -40; x <= 40; x++) for (int z = -40; z <= 40; z++) {
            if (x * x + z * z > 1600) continue;
            set(c.offset(x, 0, z), cr ? stone : Blocks.GRASS_BLOCK.defaultBlockState());
            set(c.offset(x, -1, z), cr ? stone : Blocks.DIRT.defaultBlockState());
            set(c.offset(x, -2, z), cr ? stone : Blocks.STONE.defaultBlockState());
        }
        for (int i = 0; i < (cr ? 0 : 8); i++) {   // menara tinggi untuk terbang dan menghantam
            double a = i * Math.PI / 4 + 0.4;
            BlockPos b = c.offset((int) Math.round(Math.cos(a) * 22), 1, (int) Math.round(Math.sin(a) * 22));
            int h = 14 + (i % 4) * 7;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int y = 0; y < h; y++) set(b.offset(dx, y, dz), stone);
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) set(b.offset(dx, h, dz), stone);
            set(b.offset(0, h + 1, 0), Blocks.LANTERN.defaultBlockState());
        }
        for (int i = 0; i < (cr ? 30 : 14); i++) {
            BlockPos b = c.offset(RANDOM.nextInt(61) - 30, 1, RANDOM.nextInt(61) - 30);
            if (b.getX() * 0 + (b.getX() - c.getX()) * (b.getX() - c.getX()) + (b.getZ() - c.getZ()) * (b.getZ() - c.getZ()) < 900) MapKit.pillar(level, log, b, 4 + RANDOM.nextInt(5), stone);
        }
        int total = 20 + RANDOM.nextInt(11);   // 20-30 peserta
        for (int i = 0; i < total; i++) {
            double a = i * Math.PI * 2 / total;
            double x = c.getX() + 0.5 + Math.cos(a) * 33, z = c.getZ() + 0.5 + Math.sin(a) * 33;
            for (int y = 1; y <= 3; y++) set(BlockPos.containing(x, c.getY() + y, z), Blocks.AIR.defaultBlockState());
            P p = new P();
            if (i == 0) {
                p.player = pl;
                p.ent = pl;
                Cmd.run(server, "tp " + pname + " " + x + " " + (c.getY() + 1) + " " + z);
                kit(pname, true);
            } else {
                BotEntity m = new BotEntity(ModEntities.BOT, level);
                m.setPos(x, c.getY() + 1, z);
                m.setCustomName(Component.literal(BotNames.ALL.get(i - 1)));
                m.setCustomNameVisible(true);
                m.setPersistenceRequired();
                level.addFreshEntity(m);
                p.bot = m;
                p.ent = m;
                kit(m.getStringUUID(), false);
                m.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
            }
            parts.add(p);
        }
        started = true;
        ticks = 0;
        Cmd.run(server, "worldborder center " + c.getX() + " " + c.getZ());
        Cmd.run(server, "worldborder set 84");
        Cmd.run(server, "gamemode survival " + pname);
        Cmd.run(server, "title " + pname + " title \"FFA " + mode + "\"");
        say(total + " peserta, semua lawan semua. Mulai dalam 10 detik! Zona mengecil setelah 30 detik. Yang terakhir hidup menang.");
    }

    /** Isi inventory. Pemain mendapat semuanya; bot hanya armor dan mace. */
    private void kitCrystal(String who, boolean player) {
        String e = "item replace entity " + who + " ";
        String prot = "[enchantments={\"minecraft:protection\":4,\"minecraft:unbreaking\":3,\"minecraft:mending\":1}]";
        Cmd.run(server, e + "armor.head with minecraft:netherite_helmet" + prot);
        Cmd.run(server, e + "armor.chest with minecraft:netherite_chestplate" + prot);
        Cmd.run(server, e + "armor.legs with minecraft:netherite_leggings" + prot);
        Cmd.run(server, e + "armor.feet with minecraft:netherite_boots" + prot);
        Cmd.run(server, e + "weapon.mainhand with minecraft:netherite_sword[enchantments={\"minecraft:sharpness\":5,\"minecraft:fire_aspect\":2,\"minecraft:looting\":3,\"minecraft:sweeping_edge\":3,\"minecraft:knockback\":2,\"minecraft:unbreaking\":3,\"minecraft:mending\":1}]");
        if (!player) return;
        Cmd.run(server, e + "weapon.offhand with minecraft:totem_of_undying");
        Cmd.run(server, e + "hotbar.0 with minecraft:netherite_sword[enchantments={\"minecraft:sharpness\":5,\"minecraft:fire_aspect\":2,\"minecraft:looting\":3,\"minecraft:sweeping_edge\":3,\"minecraft:knockback\":2,\"minecraft:unbreaking\":3,\"minecraft:mending\":1}]");
        Cmd.run(server, e + "hotbar.1 with minecraft:end_crystal 64");
        Cmd.run(server, e + "hotbar.2 with minecraft:obsidian 64");
        Cmd.run(server, e + "hotbar.3 with minecraft:golden_apple 32");
        Cmd.run(server, e + "hotbar.4 with minecraft:ender_pearl 16");
        Cmd.run(server, e + "hotbar.5 with minecraft:splash_potion[potion_contents={potion:\"minecraft:strong_healing\"}]");
        Cmd.run(server, e + "hotbar.6 with minecraft:splash_potion[potion_contents={potion:\"minecraft:strong_strength\"}]");
        Cmd.run(server, e + "hotbar.7 with minecraft:splash_potion[potion_contents={potion:\"minecraft:strong_swiftness\"}]");
        for (int i = 0; i < 10; i++) Cmd.run(server, e + "inventory." + i + " with minecraft:totem_of_undying");
        Cmd.run(server, e + "inventory.20 with minecraft:cooked_beef 64");
        Cmd.run(server, e + "inventory.21 with minecraft:golden_carrot 64");
    }

    private void kit(String who, boolean player) {
        if (mode == Mode.CRYSTAL) { kitCrystal(who, player); return; }
        String e = "item replace entity " + who + " ";
        String prot = "[enchantments={\"minecraft:protection\":4,\"minecraft:unbreaking\":3,\"minecraft:mending\":1}]";
        Cmd.run(server, e + "armor.head with minecraft:netherite_helmet" + prot);
        Cmd.run(server, e + "armor.legs with minecraft:netherite_leggings" + prot);
        Cmd.run(server, e + "armor.feet with minecraft:netherite_boots[enchantments={\"minecraft:protection\":4,\"minecraft:unbreaking\":3,\"minecraft:feather_falling\":4}]");
        String mace = "minecraft:mace[enchantments={\"minecraft:wind_burst\":3,\"minecraft:density\":5,\"minecraft:unbreaking\":3,\"minecraft:mending\":1}]";
        if (!player) {
            Cmd.run(server, e + "armor.chest with minecraft:netherite_chestplate" + prot);
            Cmd.run(server, e + "weapon.mainhand with " + mace);
            return;
        }
        Cmd.run(server, e + "armor.chest with minecraft:elytra[enchantments={\"minecraft:unbreaking\":3,\"minecraft:mending\":1}]");
        Cmd.run(server, e + "weapon.offhand with minecraft:totem_of_undying");
        Cmd.run(server, e + "hotbar.0 with " + mace);
        Cmd.run(server, e + "hotbar.1 with minecraft:netherite_sword[enchantments={\"minecraft:sharpness\":5,\"minecraft:fire_aspect\":2,\"minecraft:looting\":3,\"minecraft:sweeping_edge\":3,\"minecraft:knockback\":2,\"minecraft:unbreaking\":3,\"minecraft:mending\":1}]");
        Cmd.run(server, e + "hotbar.2 with minecraft:netherite_spear[enchantments={\"minecraft:lunge\":3,\"minecraft:sharpness\":5,\"minecraft:unbreaking\":3,\"minecraft:mending\":1}]");
        Cmd.run(server, e + "hotbar.3 with minecraft:firework_rocket[fireworks={flight_duration:3}] 64");
        Cmd.run(server, e + "hotbar.4 with minecraft:wind_charge 64");
        Cmd.run(server, e + "hotbar.5 with minecraft:golden_apple 32");
        String[] potions = {"strong_healing", "strong_swiftness", "strong_strength", "strong_healing", "fire_resistance", "strong_healing"};
        for (int i = 0; i < potions.length; i++) {
            Cmd.run(server, e + (i < 3 ? "hotbar." + (6 + i) : "inventory." + (10 + i)) + " with minecraft:splash_potion[potion_contents={potion:\"minecraft:" + potions[i] + "\"}]");
        }
        for (int i = 0; i < 10; i++) Cmd.run(server, e + "inventory." + i + " with minecraft:totem_of_undying");
        Cmd.run(server, e + "inventory.20 with minecraft:cooked_beef 64");
        Cmd.run(server, e + "inventory.21 with minecraft:golden_carrot 64");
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
        if (ticks == FIGHT + 600) Cmd.run(server, "worldborder set 20 240s");
        for (int i = 0; i < parts.size(); i++) {
            P p = parts.get(i);
            if (p.bot != null && !p.elim && (ticks + i) % 5 == 0) think(p);
        }
        if (ticks % 20 == 0) second();
    }

    private void second() {
        int alive = 0;
        P last = null;
        for (P p : parts) {
            if (p.elim) continue;
            if (!p.ent.isAlive()) { p.elim = true; say(p.ent.getName().getString() + " tumbang!"); continue; }
            if (p.ent.getY() < c.getY() - 30) p.ent.hurtServer(level, level.damageSources().generic(), 1000f);
            alive++;
            last = p;
        }
        Cmd.run(server, "title " + pname + " actionbar \"Pemain tersisa: " + alive + "\"");
        String result = alive <= 1 ? (last != null && last.player != null ? "KAMU MENANG!" : "KAMU KALAH") : ticks > FIGHT + LIMIT ? "WAKTU HABIS" : null;
        if (result != null) {
            Cmd.run(server, "title " + pname + " title \"" + result + "\"");
            if (last != null) say(last.ent.getName().getString() + " menang!");
            endAt = ticks + 100;
        }
    }

    // ---------- otak bot ----------

    private LivingEntity nearest(P me) {
        LivingEntity best = null;
        double bd = Double.MAX_VALUE;
        for (P o : parts) {
            if (o == me || o.elim || !o.ent.isAlive()) continue;
            if (o.player != null && (o.player.isSpectator() || o.player.isCreative())) continue;
            double d = me.bot.distanceToSqr(o.ent);
            if (d < bd) { bd = d; best = o.ent; }
        }
        return best;
    }

    private void think(P b) {
        BotEntity m = b.bot;
        b.cd = Math.max(0, b.cd - 5);
        b.lunge = Math.max(0, b.lunge - 5);
        b.heal = Math.max(0, b.heal - 5);
        if (ticks < FIGHT) return;
        if (m.getOffhandItem().isEmpty() && b.totems > 0) {
            m.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
            b.totems--;
        }
        if (m.getHealth() < 10 && b.apples > 0 && b.heal == 0) { m.heal(6.0f); b.apples--; b.heal = 60; }
        if (mode == Mode.CRYSTAL) { crystalAi(b); return; }
        LivingEntity en = nearest(b);
        if (en == null) return;
        double dx = en.getX() - m.getX(), dz = en.getZ() - m.getZ();
        double d = Math.sqrt(m.distanceToSqr(en));
        m.getLookControl().setLookAt(en, 30.0f, 30.0f);
        if (d < 3.2) {
            if (b.cd == 0 && m.hasLineOfSight(en)) {
                m.swing(InteractionHand.MAIN_HAND);
                m.doHurtTarget(level, en);
                b.cd = 15;
            }
        } else if (d < 10 && b.lunge == 0 && m.onGround()) {
            double len = Math.max(0.1, Math.hypot(dx, dz));   // lompat tinggi lalu menghantam dari atas (smash mace)
            m.setDeltaMovement(dx / len * 0.45, 0.85, dz / len * 0.45);
            b.lunge = 60;
        } else {
            m.getNavigation().moveTo(en, 1.2);
        }
    }

    /** Bot crystal: pasang crystal di belakang musuh lalu ledakkan dari jarak aman. */
    private void crystalAi(P b) {
        BotEntity m = b.bot;
        b.ccd = Math.max(0, b.ccd - 5);
        if (b.crystal != null) {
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
            m.getNavigation().moveTo(en, 1.0);
        }
    }

    private boolean placeCrystal(P b, LivingEntity en) {
        double dx = en.getX() - b.bot.getX(), dz = en.getZ() - b.bot.getZ();
        double len = Math.max(0.1, Math.hypot(dx, dz));
        double x = Math.floor(en.getX() + dx / len) + 0.5, z = Math.floor(en.getZ() + dz / len) + 0.5, y = c.getY() + 1;
        if (b.bot.distanceToSqr(x, y, z) < 9) return false;
        EndCrystal cr = new EndCrystal(level, x, y, z);
        cr.setShowBottom(false);
        level.addFreshEntity(cr);
        b.crystal = cr;
        return true;
    }

    private void cleanup() {
        Cmd.run(server, "kill @e[type=minecraft:end_crystal,x=" + c.getX() + ",y=" + c.getY() + ",z=" + c.getZ() + ",distance=..70]");
        Cmd.run(server, "kill @e[type=perang:bot]");
        for (BlockPos p : new ArrayList<>(log)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        Cmd.run(server, "kill @e[type=minecraft:item,x=" + c.getX() + ",y=" + c.getY() + ",z=" + c.getZ() + ",distance=..70]");
        Cmd.run(server, "worldborder center 0 0");
        Cmd.run(server, "worldborder set 59999968");
        Cmd.run(server, "forceload remove " + (c.getX() - 48) + " " + (c.getZ() - 48) + " " + (c.getX() + 48) + " " + (c.getZ() + 48));
        Cmd.run(server, "gamerule spawn_mobs true");
        ServerPlayer pl = server.getPlayerList().getPlayer(pid);
        if (pl != null) pl.getInventory().clearContent();
        Cmd.run(server, "clear " + pname);
        Cmd.run(server, "gamemode survival " + pname);
        Cmd.run(server, String.format(Locale.ROOT, "execute in minecraft:overworld run tp %s %.2f %.2f %.2f", pname, home.x, home.y, home.z));
    }
}
