package net.ellivers.pettable;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record PetPayload(int actor, int target, boolean healed) implements CustomPayload {
    public static final Id<PetPayload> ID = new Id<>(Identifier.of("pettable","pet"));
    public static final PacketCodec<RegistryByteBuf,PetPayload> CODEC = PacketCodec.tuple(
        PacketCodecs.VAR_INT, PetPayload::actor, PacketCodecs.VAR_INT, PetPayload::target,
        PacketCodecs.BOOL, PetPayload::healed, PetPayload::new);
    public Id<PetPayload> getId() { return ID; }
}
