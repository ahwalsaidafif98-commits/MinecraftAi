package id.perang;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Bot Survival Games ngobrol di chat, jual beli pakai diamond, mining, dan bikin farm seperti pemain biasa. */
final class Chatter {
    private static final Random R = new Random();
    private static final String[] PEACE = {"gas looting dulu bro", "chest tengah isinya mantap", "ada yang punya armor lebih? tukar diamond dong",
        "jangan nyerang dulu masih damai", "gue butuh pedang", "wah dapet iron nih", "siapa yang mau teaming?", "santai dulu, nanti baru war"};
    private static final String[] FREE = {"mau cari diamond ah", "ada yang jual makanan?", "awas banyak yang ngincer lo", "gue bikin base di sini",
        "yang mau trade chat gue", "hati-hati bot sebelah agresif", "udah full armor belum?", "gg bro tadi seru"};
    private static final Object[][] WARES = {
        {Items.IRON_SWORD, 2}, {Items.IRON_CHESTPLATE, 3}, {Items.DIAMOND_HELMET, 4}, {Items.GOLDEN_APPLE, 2},
        {Items.BOW, 2}, {Items.ENDER_PEARL, 2}, {Items.COBWEB, 1}, {Items.DIAMOND_BOOTS, 3}};

    private record Msg(int at, String who, String text, Runnable run) {}
    private static final List<Msg> pending = new ArrayList<>();
    private static Match last;
    private static int sec;

    static void say(MinecraftServer s, String who, String text) {
        s.getPlayerList().broadcastSystemMessage(Component.literal("<" + who + "> " + text), false);
    }

    private static void later(int delay, String who, String text, Runnable run) { pending.add(new Msg(sec + delay, who, text, run)); }

    private static String name(Bot b) { return b.mob.getCustomName() == null ? "bot" : b.mob.getCustomName().getString(); }

    private static String itemName(Item i) { return new ItemStack(i).getHoverName().getString(); }

    static void tick(Match m, ServerPlayer player) {
        if (m != last) { last = m; pending.clear(); sec = 0; }
        sec++;
        MinecraftServer server = player.level().getServer();
        for (Msg p : new ArrayList<>(pending)) {
            if (p.at > sec) continue;
            pending.remove(p);
            if (p.text != null) say(server, p.who, p.text);
            if (p.run != null) p.run.run();
        }
        boolean social = m.phase() == Match.Phase.PEACE || m.phase() == Match.Phase.FREE;
        List<Bot> ok = new ArrayList<>();
        for (Bot b : m.bots()) if (b.mob.isAlive() && b.enemy == null && !b.ally) ok.add(b);
        if (!social || ok.size() < 2) { for (Bot b : m.bots()) b.task = null; return; }

        for (Bot b : m.bots()) { if (b.task != null) work(m, server, b); }
        if (R.nextInt(8) == 0) {
            Bot b = ok.get(R.nextInt(ok.size()));
            String[] pool = m.phase() == Match.Phase.PEACE ? PEACE : FREE;
            say(server, name(b), pool[R.nextInt(pool.length)]);
        }
        if (R.nextInt(25) == 0) trade(server, ok);
        if (m.phase() == Match.Phase.FREE && R.nextInt(40) == 0) {
            Bot b = ok.get(R.nextInt(ok.size()));
            if (b.task == null) startTask(server, b);
        }
    }

    // ---------- jual beli antar bot ----------
    private static void trade(MinecraftServer server, List<Bot> ok) {
        Bot a = ok.get(R.nextInt(ok.size())), b = ok.get(R.nextInt(ok.size()));
        if (a == b) return;
        Object[] w = WARES[R.nextInt(WARES.length)];
        Item item = (Item) w[0];
        int price = (Integer) w[1];
        if (b.diamonds < price) return;
        say(server, name(a), "WTS " + itemName(item) + ", bayar " + price + " diamond. ada yang minat?");
        later(2, name(b), "gue ambil " + name(a) + ", nih " + price + " diamond", null);
        later(4, name(a), "thanks bro, trade sukses!", () -> {
            b.diamonds -= price;
            a.diamonds += price;
            int slot = Gear.upgradeSlot(b.mob, new ItemStack(item));
            if (slot >= 0) b.mob.setItemSlot(Gear.SLOTS[slot], new ItemStack(item));
        });
    }

    // ---------- mining & farm ----------
    private static void startTask(MinecraftServer server, Bot b) {
        b.taskStep = 0;
        BlockPos at = b.mob.blockPosition();
        if (R.nextBoolean()) {
            b.task = "mine";
            b.taskPos = at.offset(2, 0, 0);
            say(server, name(b), "mau mining dulu cari diamond");
        } else {
            b.task = "farm";
            b.taskPos = at.offset(2, -1, 2);
            say(server, name(b), "bikin farm gandum dulu biar ada makanan");
        }
        b.mob.getNavigation().moveTo(at.getX() + 1.5, at.getY(), at.getZ() + 1.5, 1.0);
    }

    private static void work(Match m, MinecraftServer server, Bot b) {
        ServerLevel level = m.level();
        b.taskStep++;
        if (b.task.equals("mine")) {
            BlockPos p = b.taskPos.below(b.taskStep);
            var state = level.getBlockState(p);
            if (!state.isAir() && !state.is(Blocks.BEDROCK)) {
                level.destroyBlock(p, true);
                if (R.nextInt(4) == 0) {
                    b.diamonds++;
                    say(server, name(b), "nemu diamond! total gue " + b.diamonds);
                }
            }
            if (b.taskStep >= 6) { b.task = null; say(server, name(b), "udah dalem, balik dulu"); }
        } else {
            int row = b.taskStep - 1;
            for (int x = 0; x < 5; x++) {
                BlockPos g = b.taskPos.offset(x, 0, row);
                level.setBlock(g, Blocks.FARMLAND.defaultBlockState(), 2);
                level.setBlock(g.above(), Blocks.WHEAT.defaultBlockState().setValue(BlockStateProperties.AGE_7, 7), 2);
            }
            if (b.taskStep >= 5) { b.task = null; say(server, name(b), "farm gandum jadi, siapa mau roti?"); }
        }
    }

    // ---------- balas chat pemain ----------
    private static String norm(String s) { return s.toLowerCase().replaceAll("[^a-z0-9]", ""); }

    static void onChat(ServerPlayer sender, String text) {
        Match m = Match.current();
        if (m == null || text == null) return;
        MinecraftServer server = sender.level().getServer();
        String t = norm(text);
        for (Bot b : m.bots()) {
            if (!b.mob.isAlive() || b.ally && false) continue;
            String n = norm(name(b));
            if (!t.contains(n)) continue;
            if (b.offer != null && (t.contains("ok") || t.contains("deal"))) {
                int have = Shop.count(sender, Items.DIAMOND);
                if (have >= b.offerPrice) {
                    Shop.take(sender, Items.DIAMOND, b.offerPrice);
                    sender.getInventory().add(new ItemStack(b.offer));
                    b.diamonds += b.offerPrice;
                    later(1, name(b), "mantap, makasih bro! " + itemName(b.offer) + " buat lo", null);
                    b.offer = null;
                } else later(1, name(b), "diamond lo kurang bro, butuh " + b.offerPrice, null);
            } else if (t.contains("beli") || t.contains("jual") || t.contains("trade")) {
                Object[] w = WARES[R.nextInt(WARES.length)];
                b.offer = (Item) w[0];
                b.offerPrice = (Integer) w[1];
                later(1, name(b), "gue jual " + itemName(b.offer) + " " + b.offerPrice + " diamond. ketik 'ok " + name(b) + "' kalau mau", null);
            } else {
                String[] r = {"sibuk bro lagi looting", "yo, ada apa?", "mau trade? bilang aja 'beli'", "gas lah", "jangan serang gue ya"};
                later(1, name(b), r[R.nextInt(r.length)], null);
            }
            return;
        }
    }
}
