package id.izumi.mod;

import java.util.List;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** Paket server -> client: Izumi bicara, mulai/stop menuntun, dan menandai posisi chest. */
public final class IzumiNet {
    private IzumiNet() {}

    public record SpeakPayload(String text, int emotion, List<String> clips) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<SpeakPayload> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(IzumiMod.MOD_ID, "speak"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SpeakPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, SpeakPayload::text,
                ByteBufCodecs.VAR_INT, SpeakPayload::emotion,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), SpeakPayload::clips,
                SpeakPayload::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record GuidePayload(boolean active, int x, int z, String label) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<GuidePayload> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(IzumiMod.MOD_ID, "guide"));
        public static final StreamCodec<RegistryFriendlyByteBuf, GuidePayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, GuidePayload::active,
                ByteBufCodecs.INT, GuidePayload::x,
                ByteBufCodecs.INT, GuidePayload::z,
                ByteBufCodecs.STRING_UTF8, GuidePayload::label,
                GuidePayload::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record MarkPayload(List<BlockPos> positions) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<MarkPayload> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(IzumiMod.MOD_ID, "mark"));
        public static final StreamCodec<RegistryFriendlyByteBuf, MarkPayload> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), MarkPayload::positions,
                MarkPayload::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(SpeakPayload.TYPE, SpeakPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(GuidePayload.TYPE, GuidePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(MarkPayload.TYPE, MarkPayload.CODEC);
    }

    public static void speak(ServerPlayer player, Reply reply) {
        ServerPlayNetworking.send(player, new SpeakPayload(reply.text(), reply.emotion(), reply.clips()));
    }

    public static void guide(ServerPlayer player, boolean active, int x, int z, String label) {
        ServerPlayNetworking.send(player, new GuidePayload(active, x, z, label));
    }

    public static void mark(ServerPlayer player, List<BlockPos> positions) {
        ServerPlayNetworking.send(player, new MarkPayload(positions));
    }
}
