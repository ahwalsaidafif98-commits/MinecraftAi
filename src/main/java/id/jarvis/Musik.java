package id.jarvis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;

/** Disc berisi lagu dari file .wav milik pemain di config/jarvis-musik. */
public final class Musik implements Hadiah {
    private static final String TAG = "jarvis_lagu";
    private final String lagu;

    private Musik(String lagu) {
        this.lagu = lagu;
    }

    private static Path folder() {
        return FabricLoader.getInstance().getConfigDir().resolve("jarvis-musik");
    }

    public static List<String> daftar() {
        try {
            Files.createDirectories(folder());
            try (Stream<Path> files = Files.list(folder())) {
                return files.map(p -> p.getFileName().toString())
                    .filter(n -> n.toLowerCase().endsWith(".wav"))
                    .map(n -> n.substring(0, n.length() - 4)).sorted().toList();
            }
        } catch (IOException e) {
            return List.of();
        }
    }

    private static String polos(String s) {
        return s.toLowerCase().replaceAll("[^\\p{L}\\p{N}]", "");
    }

    /** Nama hanya dicocokkan dengan isi folder, tidak pernah dipakai sebagai path. */
    public static Musik cari(String nama) {
        String q = polos(nama);
        if (q.isEmpty()) return null;
        return daftar().stream().filter(n -> polos(n).contains(q)).findFirst().map(Musik::new).orElse(null);
    }

    @Override
    public String nama() {
        return "music disc \"" + lagu + "\"";
    }

    @Override
    public void beri(ServerPlayer player) {
        ItemStack disc = new ItemStack(Items.MUSIC_DISC_CAT);
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG, lagu);
        disc.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        disc.set(DataComponents.CUSTOM_NAME, Component.literal("Disc: " + lagu));
        disc.remove(DataComponents.JUKEBOX_PLAYABLE); // supaya jukebox tidak memutar lagu aslinya
        player.getInventory().add(disc);
        if (!disc.isEmpty()) player.drop(disc, false);
        Actions.say(player, "Klik kanan jukebox sambil memegang disc itu untuk memutar atau menghentikan.");
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            BlockPos pos = hit.getBlockPos();
            if (!(player instanceof ServerPlayer p) || !(level instanceof ServerLevel s)
                || !level.getBlockState(pos).is(Blocks.JUKEBOX)) return InteractionResult.PASS;
            CustomData data = player.getItemInHand(hand).get(DataComponents.CUSTOM_DATA);
            String lagu = data == null ? "" : data.copyTag().getStringOr(TAG, "");
            if (lagu.isEmpty()) return InteractionResult.PASS;
            if (!FabricLoader.getInstance().isModLoaded("voicechat")) {
                Actions.say(p, "Memutar disc butuh mod Simple Voice Chat.");
            } else {
                Voice.putar(p, s, pos, folder(), lagu);
            }
            return InteractionResult.SUCCESS;
        });
    }
}
