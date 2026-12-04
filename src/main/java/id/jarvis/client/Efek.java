package id.jarvis.client;

import id.jarvis.Config;
import id.jarvis.JarvisMod;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Partikel saat pukulan atau tembakan pemain kena. Hanya terlihat oleh pemain itu sendiri. */
final class Efek {
    static final String[] NAMA = {"Kritikal", "Sihir", "Hati", "Api jiwa", "Bintang", "Sakura"};
    private static final SimpleParticleType[] JENIS = {ParticleTypes.CRIT, ParticleTypes.ENCHANTED_HIT,
        ParticleTypes.HEART, ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.END_ROD, ParticleTypes.CHERRY_LEAVES};

    private static final Map<Integer, Integer> SAKIT = new HashMap<>();
    private static final Random RANDOM = new Random();

    private Efek() {
    }

    static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            SAKIT.clear();
            return;
        }
        Config c = JarvisMod.config;
        Map<Integer, Integer> sekarang = new HashMap<>();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity target) || target == mc.player || target.hurtTime <= 0) continue;
            sekarang.put(target.getId(), target.hurtTime);
            // hurtTime naik = baru saja kena
            if (!c.particleHit || target.hurtTime <= SAKIT.getOrDefault(target.getId(), 0)) continue;
            DamageSource sumber = target.getLastDamageSource();
            if (sumber == null || sumber.getEntity() != mc.player) continue;
            SimpleParticleType jenis = JENIS[Math.floorMod(c.jenisParticle, JENIS.length)];
            for (int i = 0; i < c.jumlahParticle; i++) {
                mc.level.addParticle(jenis, target.getRandomX(0.8), target.getRandomY(), target.getRandomZ(0.8),
                    RANDOM.nextGaussian() * 0.12, RANDOM.nextDouble() * 0.15, RANDOM.nextGaussian() * 0.12);
            }
        }
        SAKIT.clear();
        SAKIT.putAll(sekarang);
    }
}
