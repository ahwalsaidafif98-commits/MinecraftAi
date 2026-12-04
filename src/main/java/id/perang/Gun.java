package id.perang;

/** Statistik senjata. Ubah angkanya kalau mau mengatur keseimbangan. */
enum Gun {
    //     nama      id         damage jeda(tick) jarak sebar peluru-per-tembakan
    PISTOL ("Pistol",  "pistol",  5.0f,  12, 32, 0.02, 1),
    RIFLE  ("Rifle",   "rifle",   6.0f,  10, 48, 0.03, 1),
    SHOTGUN("Shotgun", "shotgun", 2.5f,  24, 16, 0.10, 8),
    SNIPER ("Sniper",  "sniper",  18.0f, 40, 96, 0.0,  1);

    final String label;
    final String id;
    final float damage;
    final int cooldown;
    final double range;
    final double spread;
    final int pellets;

    Gun(String label, String id, float damage, int cooldown, double range, double spread, int pellets) {
        this.label = label;
        this.id = id;
        this.damage = damage;
        this.cooldown = cooldown;
        this.range = range;
        this.spread = spread;
        this.pellets = pellets;
    }

    /** Teks item untuk perintah /give dan /item. */
    String item() {
        return "minecraft:stick[custom_name=\"" + label + "\",item_model=\"perang:" + id + "\",max_stack_size=1]";
    }

    static final String AMMO = "minecraft:iron_nugget[custom_name=\"Peluru\",item_model=\"perang:peluru\"]";
}
