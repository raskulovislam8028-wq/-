package dev.hexlite;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Client -> server: a drawn pattern (turn signature) or a reset of the stack. */
public record CastPayload(boolean reset, String sig) implements CustomPayload {
    public static final CustomPayload.Id<CastPayload> ID =
            new CustomPayload.Id<>(Identifier.of(HexLite.MOD_ID, "cast"));

    public static final PacketCodec<RegistryByteBuf, CastPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOLEAN, CastPayload::reset,
            PacketCodecs.STRING, CastPayload::sig,
            CastPayload::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
