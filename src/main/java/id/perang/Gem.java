package id.perang;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.core.component.DataComponents;

/** Survival Gem: kamu + 8 bot saling bunuh. Tiap peserta pegang 1 dari 9 gem; bunuh orang 3x = ambil gemnya. Ada uang, /shop, /sell. */
final class Gem {
    record Def(String name, String color, Item item, String ability) {}

    static final Def[] GEMS = {
        new Def("Api", "red", Items.REDSTONE, "Membakar musuh di sekitar"),
        new Def("Es", "blue", Items.LAPIS_LAZULI, "Memperlambat musuh di sekitar"),
        new Def("Racun", "green", Items.EMERALD, "Meracuni musuh di sekitar"),
        new Def("Petir", "yellow", Items.GOLD_INGOT, "Menyambar musuh terdekat dengan petir"),
        new Def("Kekuatan", "gold", Items.COPPER_INGOT, "Kuat dan tahan serangan 15 detik"),
        new Def("Teleport", "dark_purple", Items.AMETHYST_SHARD, "Teleport 12 blok ke depan"),
        new Def("Angin", "aqua", Items.DIAMOND, "Lompat tinggi dan jatuh pelan"),
        new Def("Gelap", "dark_gray", Items.COAL, "Membutakan musuh di sekitar"),
        new Def("Penyembuh", "light_purple", Items.QUARTZ, "Sembuhkan dirimu"),
    };
    static final int PEACE = 200, COOLDOWN = 300, START_MONEY = 1000, BOTS = 8;
    private static final Random RANDOM = new Random();
    private static Gem cur;

    private static final class B {
        String name;
        BotEntity mob;
        int cd, respawn;
    }

    final MinecraftServer server;
    final ServerLevel level;
    final ServerPlayer player;
    final String pname;
    final List<B> bots = new ArrayList<>();
    final Map<String, List<Integer>> gems = new HashMap<>();
    final Map<String, Integer> money = new HashMap<>();
    final Map<String, Integer> kills = new HashMap<>();
    final Map<String, Integer> lastUse = new HashMap<>();
    int ticks;

    private Gem(ServerPlayer p) {
        player = p;
        level = (ServerLevel) p.level();
        server = level.getServer();
        pname = p.getScoreboardName();
    }

    static boolean active() { return cur != null; }

    static void start(ServerPlayer p) {
        ServerLevel level = (ServerLevel) p.level();
        MinecraftServer s = level.getServer();
        String msg = null;
        if (level != s.overworld()) msg = "Mulai dari Overworld dulu.";
        else if (cur != null || Match.current() != null || Bedwars.active() || Skywars.active() || CrystalPvp.active() || Duels.active()) msg = "Ketik /practice stop dulu.";
        else if (!p.getInventory().isEmpty()) msg = "Simpan barangmu dulu: inventory harus kosong (atau /practice gem hapus).";
        if (msg != null) { p.sendSystemMessage(Component.literal(msg)); return; }
        Gem g = new Gem(p);
        cur = g;
        Cmd.run(s, "gamerule spawn_mobs false");
        Cmd.run(s, "gamemode survival " + g.pname);
        g.money.put(g.pname, START_MONEY);
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < GEMS.length; i++) order.add(i);
        java.util.Collections.shuffle(order, RANDOM);
        g.gems.put(g.pname, new ArrayList<>(List.of(order.get(0))));
        for (int i = 0; i < BOTS; i++) {
            B b = new B();
            b.name = BotNames.ALL.get(i);
            g.money.put(b.name, START_MONEY);
            g.gems.put(b.name, new ArrayList<>(List.of(order.get(i + 1))));
            g.spawn(b, 8);
            g.bots.add(b);
        }
        g.giveGems();
        p.sendSystemMessage(Component.literal("SURVIVAL GEM! Gem-mu: " + GEMS[order.get(0)].name() + " (" + GEMS[order.get(0)].ability()
            + "). Klik kanan untuk pakai. Bunuh musuh 3x untuk ambil gemnya. /shop /sell /practice tp <nama>. 10 detik damai."));
    }

    static void stop(MinecraftServer server) {
        if (cur == null) return;
        for (B b : cur.bots) if (b.mob != null) b.mob.discard();
        strip(cur.player);
        Cmd.run(server, "gamerule spawn_mobs true");
        cur = null;
    }

    static void tick(MinecraftServer server) {
        if (cur == null) return;
        if (cur.server != server) { cur = null; return; }
        cur.update();
    }

    static boolean allowDamage(LivingEntity victim, Entity attacker) {
        if (cur == null || cur.ticks >= PEACE) return true;
        return cur.who(victim) == null;
    }

    static String report() {
        if (cur == null) return null;
        int alive = 0;
        for (B b : cur.bots) if (b.mob != null && b.mob.isAlive()) alive++;
        StringBuilder hp = new StringBuilder();
        for (B b : cur.bots) if (b.mob != null) hp.append(Math.round(b.mob.getHealth())).append('@').append(Math.round(b.mob.getX())).append(',').append(Math.round(b.mob.getZ())).append(' ');
        return "hp=" + hp + " botHidup=" + alive + " uang=" + cur.money + " gem=" + cur.gems + " kill=" + cur.kills;
    }

    static int balance(String who) { return cur == null ? 0 : cur.money.getOrDefault(who, 0); }
    static void add(String who, int n) { if (cur != null) cur.money.merge(who, n, Integer::sum); }

    // ---------- peserta ----------
    String who(Entity e) {
        if (e == null) return null;
        if (e == player) return pname;
        for (B b : bots) if (b.mob == e) return b.name;
        return null;
    }

    Entity ent(String name) {
        if (name.equals(pname)) return player;
        for (B b : bots) if (b.name.equalsIgnoreCase(name) && b.mob != null) return b.mob;
        return null;
    }

    static String sel(Entity e) { return e instanceof ServerPlayer p ? p.getScoreboardName() : e.getStringUUID(); }

    private void spawn(B b, int radius) {
        BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            player.blockPosition().offset(RANDOM.nextInt(radius * 2 + 1) - radius, 0, RANDOM.nextInt(radius * 2 + 1) - radius));
        BotEntity m = new BotEntity(ModEntities.BOT, level);
        m.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        m.setCustomName(Component.literal(b.name));
        m.setCustomNameVisible(true);
        m.setPersistenceRequired();
        m.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        m.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        m.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        m.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        m.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        level.addFreshEntity(m);
        b.mob = m;
    }

    // ---------- gem ----------
    static boolean isGem(ItemStack s) {
        if (!s.has(DataComponents.CUSTOM_NAME)) return false;
        for (Def d : GEMS) if (s.is(d.item())) return true;
        return false;
    }

    static int gemIndex(ItemStack s) {
        for (int i = 0; i < GEMS.length; i++) if (s.is(GEMS[i].item())) return i;
        return -1;
    }

    private void giveGem(int idx) {
        Def d = GEMS[idx];
        Cmd.run(server, "give " + pname + " " + BuiltInRegistriesKey.id(d.item()) + "[custom_name={text:\"Gem " + d.name() + "\",color:\"" + d.color()
            + "\",italic:false},enchantment_glint_override=true,lore=[{text:\"" + d.ability() + "\",color:\"gray\",italic:false}]]");
    }

    private void giveGems() { for (int idx : gems.get(pname)) giveGem(idx); }

    private static void strip(ServerPlayer p) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (isGem(inv.getItem(i))) inv.getItem(i).shrink(64);
    }

    /** Klik kanan gem. */
    static boolean use(ServerPlayer p, ItemStack held) {
        if (cur == null || !isGem(held)) return false;
        int idx = gemIndex(held);
        String me = cur.who(p);
        if (me == null || !cur.gems.get(me).contains(idx)) return true;
        if (!cur.activate(me, p, idx)) p.sendSystemMessage(Component.literal("Gem " + GEMS[idx].name() + " masih cooldown."));
        return true;
    }

    private List<LivingEntity> enemiesNear(Entity me, double range) {
        List<LivingEntity> r = new ArrayList<>();
        if (player != me && player.isAlive() && !player.isSpectator() && player.distanceToSqr(me) <= range * range) r.add(player);
        for (B b : bots) if (b.mob != null && b.mob != me && b.mob.isAlive() && b.mob.distanceToSqr(me) <= range * range) r.add(b.mob);
        return r;
    }

    private boolean activate(String me, LivingEntity user, int idx) {
        int last = lastUse.getOrDefault(me + idx, -COOLDOWN);
        if (ticks - last < COOLDOWN) return false;
        lastUse.put(me + idx, ticks);
        String s = sel(user);
        List<LivingEntity> en = enemiesNear(user, 12);
        switch (idx) {
            case 0 -> { for (LivingEntity e : en) e.igniteForSeconds(8); }
            case 1 -> { for (LivingEntity e : en) Cmd.run(server, "effect give " + sel(e) + " minecraft:slowness 8 3"); }
            case 2 -> { for (LivingEntity e : en) Cmd.run(server, "effect give " + sel(e) + " minecraft:poison 10 1"); }
            case 3 -> {
                LivingEntity t = null;
                for (LivingEntity e : en) if (t == null || e.distanceToSqr(user) < t.distanceToSqr(user)) t = e;
                if (t != null) Cmd.run(server, "execute at " + sel(t) + " run summon minecraft:lightning_bolt");
            }
            case 4 -> {
                Cmd.run(server, "effect give " + s + " minecraft:strength 15 1");
                Cmd.run(server, "effect give " + s + " minecraft:resistance 15 1");
            }
            case 5 -> Cmd.run(server, "execute as " + s + " at @s run tp @s ^ ^ ^12");
            case 6 -> {
                Cmd.run(server, "effect give " + s + " minecraft:jump_boost 10 5");
                Cmd.run(server, "effect give " + s + " minecraft:slow_falling 12 0");
            }
            case 7 -> { for (LivingEntity e : en) Cmd.run(server, "effect give " + sel(e) + " minecraft:blindness 8 0"); }
            default -> {
                Cmd.run(server, "effect give " + s + " minecraft:instant_health 1 2");
                Cmd.run(server, "effect give " + s + " minecraft:regeneration 10 1");
            }
        }
        return true;
    }

    // ---------- kematian ----------
    static void onDeath(LivingEntity victim, DamageSource source) {
        if (cur == null) return;
        String v = cur.who(victim);
        if (v == null) return;
        String k = cur.who(source.getEntity());
        int lost = cur.money.getOrDefault(v, 0) / 2;
        cur.money.merge(v, -lost, Integer::sum);
        for (B b : cur.bots) if (b.mob == victim) b.respawn = 100;
        if (k == null || k.equals(v)) return;
        cur.money.merge(k, lost, Integer::sum);
        cur.tell(k + " membunuh " + v + " (+$" + lost + ")");
        String key = k + ">" + v;
        int n = cur.kills.merge(key, 1, Integer::sum);
        List<Integer> vg = cur.gems.get(v);
        if (n >= 3 && !vg.isEmpty()) {
            cur.kills.put(key, 0);
            int idx = vg.remove(0);
            cur.gems.get(k).add(idx);
            cur.tell(k + " mengambil Gem " + GEMS[idx].name() + " dari " + v + "!");
            if (k.equals(cur.pname)) cur.giveGem(idx);
            if (v.equals(cur.pname)) strip(cur.player);
            if (v.equals(cur.pname)) for (int g : vg) cur.giveGem(g);
        }
    }

    void tell(String text) { player.sendSystemMessage(Component.literal(text)); }

    // ---------- tick ----------
    private void update() {
        ticks++;
        if (ticks % 5 == 0) for (B b : bots) think(b);
        if (ticks % 20 == 0) {
            StringBuilder g = new StringBuilder();
            for (int i : gems.get(pname)) g.append(GEMS[i].name()).append(' ');
            Cmd.run(server, "title " + pname + " actionbar \"Uang: $" + money.get(pname) + " | Gem: " + g + "\"");
            if (player.isAlive()) {
                for (int idx : gems.get(pname)) {
                    boolean has = false;
                    var inv = player.getInventory();
                    for (int i = 0; i < inv.getContainerSize(); i++) if (isGem(inv.getItem(i)) && gemIndex(inv.getItem(i)) == idx) has = true;
                    if (!has) giveGem(idx);
                }
            }
        }
    }

    private void think(B b) {
        if (b.mob == null) return;
        if (!b.mob.isAlive()) {
            if (b.respawn > 0 && (b.respawn -= 5) <= 0) {
                b.respawn = 0;
                spawn(b, 25);
            }
            return;
        }
        b.cd = Math.max(0, b.cd - 5);
        Entity target = null;
        double best = 30 * 30;
        for (LivingEntity e : enemiesNear(b.mob, 30)) {
            double d = e.distanceToSqr(b.mob);
            if (d < best) { best = d; target = e; }
        }
        // Bot sekarat memakai gem penyembuh kalau punya, atau kabur
        if (b.mob.getHealth() < 6) {
            if (gems.get(b.name).contains(8)) activate(b.name, b.mob, 8);
            if (target != null) {
                double dx = b.mob.getX() - target.getX(), dz = b.mob.getZ() - target.getZ();
                double len = Math.max(1, Math.sqrt(dx * dx + dz * dz));
                b.mob.getNavigation().moveTo(b.mob.getX() + dx / len * 14, b.mob.getY(), b.mob.getZ() + dz / len * 14, 1.3);
                return;
            }
        }
        if (ticks < PEACE) target = null;
        if (target == null) {
            if (b.mob.getNavigation().isDone() && RANDOM.nextInt(4) == 0) {
                b.mob.getNavigation().moveTo(player.getX() + RANDOM.nextInt(31) - 15, player.getY(), player.getZ() + RANDOM.nextInt(31) - 15, 0.8);
            }
            return;
        }
        b.mob.getLookControl().setLookAt(target, 30.0f, 30.0f);
        if (best > 2.3 * 2.3) {
            b.mob.getNavigation().moveTo(target, 1.05);
            List<Integer> mine = gems.get(b.name);
            if (best < 10 * 10 && !mine.isEmpty() && RANDOM.nextInt(4) == 0) {
                int idx = mine.get(RANDOM.nextInt(mine.size()));
                if (idx != 8 && idx != 5) activate(b.name, b.mob, idx);
            }
        } else if (b.cd == 0 && b.mob.hasLineOfSight(target)) {
            b.mob.swing(InteractionHand.MAIN_HAND);
            if (RANDOM.nextInt(100) >= 25) b.mob.doHurtTarget(level, target);
            b.cd = 25 + RANDOM.nextInt(3) * 5;
        }
    }

    /** /practice tp [nama]: teleport ke peserta. */
    static void teleport(ServerPlayer p, String name) {
        if (cur == null) { p.sendSystemMessage(Component.literal("Mode gem belum berjalan.")); return; }
        Entity t = null;
        if (name == null) {
            List<B> alive = new ArrayList<>();
            for (B b : cur.bots) if (b.mob != null && b.mob.isAlive()) alive.add(b);
            if (!alive.isEmpty()) t = alive.get(RANDOM.nextInt(alive.size())).mob;
        } else t = cur.ent(name);
        if (t == null || t == p) { p.sendSystemMessage(Component.literal("Peserta tidak ditemukan.")); return; }
        Cmd.run(cur.server, "tp " + cur.pname + " " + t.getX() + " " + t.getY() + " " + t.getZ());
    }

    static List<String> names() {
        List<String> r = new ArrayList<>();
        if (cur != null) for (B b : cur.bots) r.add(b.name);
        return r;
    }

    private static final class BuiltInRegistriesKey {
        static String id(Item i) { return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i).toString(); }
    }
}
