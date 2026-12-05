package id.izumi.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mojang.datafixers.util.Pair;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.Structure;

/** Mencari struktur terdekat memakai mesin generator dunia (sama akuratnya dengan /locate). */
public final class StructureFinder {
    public record Kind(String label, String[] aliases, String[] ids) {}

    private static String[] a(String... s) {
        return s;
    }

    private static final List<Kind> KINDS = List.of(
            new Kind("Nether Fortress", a("nether fortress", "fortress", "benteng nether"), a("fortress")),
            new Kind("Bastion Remnant", a("bastion"), a("bastion_remnant")),
            new Kind("Stronghold", a("stronghold", "benteng", "end portal", "portal end"), a("stronghold")),
            new Kind("Village", a("village", "desa", "kampung"),
                    a("village_plains", "village_desert", "village_savanna", "village_snowy", "village_taiga")),
            new Kind("Woodland Mansion", a("mansion", "istana hutan", "rumah besar"), a("mansion")),
            new Kind("Ocean Monument", a("monument", "monumen"), a("monument")),
            new Kind("Pillager Outpost", a("outpost", "pos pillager"), a("pillager_outpost")),
            new Kind("Ancient City", a("ancient city", "kota kuno"), a("ancient_city")),
            new Kind("Trial Chambers", a("trial chamber", "ruang uji"), a("trial_chambers")),
            new Kind("Desert Temple", a("desert temple", "pyramid", "piramid", "kuil gurun"), a("desert_pyramid")),
            new Kind("Jungle Temple", a("jungle temple", "kuil hutan"), a("jungle_temple")),
            new Kind("Igloo", a("igloo"), a("igloo")),
            new Kind("Witch Hut", a("swamp hut", "witch hut", "rumah penyihir"), a("swamp_hut")),
            new Kind("Shipwreck", a("shipwreck", "kapal karam"), a("shipwreck", "shipwreck_beached")),
            new Kind("Ocean Ruins", a("ocean ruin", "reruntuhan laut"), a("ocean_ruin_cold", "ocean_ruin_warm")),
            new Kind("Ruined Portal", a("ruined portal", "portal rusak"),
                    a("ruined_portal", "ruined_portal_desert", "ruined_portal_jungle", "ruined_portal_swamp",
                            "ruined_portal_mountain", "ruined_portal_ocean", "ruined_portal_nether")),
            new Kind("Mineshaft", a("mineshaft", "tambang"), a("mineshaft", "mineshaft_mesa")),
            new Kind("End City", a("end city", "kota end"), a("end_city")),
            new Kind("Trail Ruins", a("trail ruins", "reruntuhan jejak"), a("trail_ruins")));

    private StructureFinder() {}

    /** Cocokkan teks dengan jenis struktur (alias terpanjang menang). */
    public static Kind match(String text) {
        String t = " " + text.toLowerCase(Locale.ROOT) + " ";
        Kind best = null;
        int bestLen = 0;
        for (Kind k : KINDS) {
            for (String alias : k.aliases()) {
                if (t.contains(" " + alias) && alias.length() > bestLen) {
                    best = k;
                    bestLen = alias.length();
                }
            }
        }
        return best;
    }

    /** Posisi struktur terdekat di dimensi ini (radius ~100 chunk), atau null. */
    public static BlockPos find(ServerLevel level, BlockPos from, Kind kind) {
        var lookup = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        List<Holder<Structure>> holders = new ArrayList<>();
        for (String id : kind.ids()) {
            lookup.get(ResourceKey.create(Registries.STRUCTURE, Identifier.withDefaultNamespace(id)))
                    .ifPresent(holders::add);
        }
        if (holders.isEmpty()) {
            return null;
        }
        Pair<BlockPos, Holder<Structure>> result = level.getChunkSource().getGenerator()
                .findNearestMapStructure(level, HolderSet.direct(holders), from, 100, false);
        return result == null ? null : result.getFirst();
    }
}
