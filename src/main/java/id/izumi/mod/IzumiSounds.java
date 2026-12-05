package id.izumi.mod;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Semua suara Izumi (dibuat oleh tools/izumi_voice.py). Nama = file assets/izumi/sounds/NAMA.ogg.
 * Angka kedua = durasi klip dalam tick (20 tick = 1 detik), dipakai untuk antrean bicara & animasi island.
 */
public final class IzumiSounds {
    private static final Map<String, SoundEvent> BY_NAME = new HashMap<>();
    private static final Map<SoundEvent, Integer> TICKS = new HashMap<>();

    public static final SoundEvent ADA = register("ada", 12);
    public static final SoundEvent BAKA = register("baka", 18);
    public static final SoundEvent BUAH = register("buah", 10);
    public static final SoundEvent DEATH = register("death", 25);
    public static final SoundEvent FORGIVE = register("forgive", 44);
    public static final SoundEvent FOUND = register("found", 25);
    public static final SoundEvent GIGGLE = register("giggle", 20);
    public static final SoundEvent GIVE = register("give", 30);
    public static final SoundEvent GOODNIGHT = register("goodnight", 48);
    public static final SoundEvent GREET = register("greet", 23);
    public static final SoundEvent HURT = register("hurt", 15);
    public static final SoundEvent KANAN = register("kanan", 20);
    public static final SoundEvent KIRI = register("kiri", 21);
    public static final SoundEvent LOVE = register("love", 66);
    public static final SoundEvent LURUS = register("lurus", 28);
    public static final SoundEvent N_BELAS = register("n_belas", 10);
    public static final SoundEvent N_DELAPAN = register("n_delapan", 14);
    public static final SoundEvent N_DUA = register("n_dua", 12);
    public static final SoundEvent N_EMPAT = register("n_empat", 12);
    public static final SoundEvent N_ENAM = register("n_enam", 12);
    public static final SoundEvent N_LIMA = register("n_lima", 13);
    public static final SoundEvent N_NOL = register("n_nol", 7);
    public static final SoundEvent N_PULUH = register("n_puluh", 10);
    public static final SoundEvent N_RATUS = register("n_ratus", 10);
    public static final SoundEvent N_RIBU = register("n_ribu", 12);
    public static final SoundEvent N_SATU = register("n_satu", 13);
    public static final SoundEvent N_SEBELAS = register("n_sebelas", 14);
    public static final SoundEvent N_SEMBILAN = register("n_sembilan", 17);
    public static final SoundEvent N_SEPULUH = register("n_sepuluh", 14);
    public static final SoundEvent N_SERATUS = register("n_seratus", 14);
    public static final SoundEvent N_SERIBU = register("n_seribu", 16);
    public static final SoundEvent N_TIGA = register("n_tiga", 12);
    public static final SoundEvent N_TUJUH = register("n_tujuh", 10);
    public static final SoundEvent NOTFOUND = register("notfound", 52);
    public static final SoundEvent PROTECT = register("protect", 53);
    public static final SoundEvent PUTAR = register("putar", 35);
    public static final SoundEvent SAMPAI = register("sampai", 33);
    public static final SoundEvent SHY = register("shy", 39);
    public static final SoundEvent SLEEPY = register("sleepy", 45);
    public static final SoundEvent SULK = register("sulk", 26);
    public static final SoundEvent THANKS = register("thanks", 26);
    public static final SoundEvent THINK = register("think", 32);
    public static final SoundEvent TSUN = register("tsun", 58);
    public static final SoundEvent UNKNOWN = register("unknown", 68);
    public static final SoundEvent UNYA = register("unya", 13);

    private IzumiSounds() {}

    private static SoundEvent register(String name, int ticks) {
        Identifier id = Identifier.fromNamespaceAndPath(IzumiMod.MOD_ID, name);
        SoundEvent event = Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
        BY_NAME.put(name, event);
        TICKS.put(event, ticks);
        return event;
    }

    public static SoundEvent byName(String name) {
        return BY_NAME.get(name);
    }

    public static int ticksOf(SoundEvent event) {
        return TICKS.getOrDefault(event, 20);
    }

    /** Memaksa class ter-load sehingga semua suara terdaftar. */
    public static void init() {}
}
