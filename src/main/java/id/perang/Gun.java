package id.perang;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Statistik senjata. Ubah angkanya kalau mau mengatur keseimbangan. */
enum Gun {
    //      nama           id          damage jeda jarak sebar butir ledakan damageBot jedaBot
    PISTOL  ("Pistol",      "pistol",    5.0f, 12,  32, 0.02,  1, 0, 2.0f, 30),
    REVOLVER("Revolver",    "revolver",  9.0f, 20,  40, 0.015, 1, 0, 3.0f, 40),
    SMG     ("SMG",         "smg",       3.0f,  4,  28, 0.05,  1, 0, 1.0f, 12),
    RIFLE   ("Rifle",       "rifle",     6.0f,  8,  48, 0.025, 1, 0, 2.5f, 28),
    AK47    ("AK-47",       "ak47",      7.0f,  8,  44, 0.04,  1, 0, 3.0f, 32),
    LMG     ("Machine Gun", "lmg",       4.0f,  4,  40, 0.06,  1, 0, 1.5f, 14),
    SHOTGUN ("Shotgun",     "shotgun",   2.5f, 24,  16, 0.10,  8, 0, 4.0f, 45),
    SNIPER  ("Sniper",      "sniper",   18.0f, 40,  96, 0.0,   1, 0, 6.0f, 70),
    BAZOOKA ("Bazooka",     "bazooka",  16.0f, 60,  64, 0.0,   1, 4, 0.0f, 80);

    final String label;
    final String id;
    final float damage;
    final int cooldown;
    final double range;
    final double spread;
    final int pellets;
    final double blast;
    final float botDamage;
    final int botCooldown;

    Gun(String label, String id, float damage, int cooldown, double range, double spread, int pellets,
            double blast, float botDamage, int botCooldown) {
        this.label = label;
        this.id = id;
        this.damage = damage;
        this.cooldown = cooldown;
        this.range = range;
        this.spread = spread;
        this.pellets = pellets;
        this.blast = blast;
        this.botDamage = botDamage;
        this.botCooldown = botCooldown;
    }

    ItemStack stack() {
        ItemStack stack = named(label, id, 1);
        stack.set(DataComponents.MAX_STACK_SIZE, 1);
        return stack;
    }

    /** Model terpisah untuk bot, karena bot mengangkat lengan saat memegang senjata. */
    ItemStack botStack() {
        ItemStack stack = stack();
        stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("perang", id + "_bot"));
        return stack;
    }

    static ItemStack grenade(int count) {
        return named("Granat", "granat", count);
    }

    static ItemStack medkit(int count) {
        return named("Medkit", "medkit", count);
    }

    static ItemStack ammo(int count) {
        return named("Peluru", "peluru", count);
    }

    private static ItemStack named(String label, String model, int count) {
        ItemStack stack = new ItemStack(model.equals("peluru") ? Items.IRON_NUGGET : Items.STICK, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(label));
        stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("perang", model));
        return stack;
    }
}
