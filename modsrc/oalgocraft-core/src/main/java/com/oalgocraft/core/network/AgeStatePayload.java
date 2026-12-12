package com.oalgocraft.core.network;

import com.oalgocraft.core.OalgoCraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record AgeStatePayload(int age) implements CustomPacketPayload {
    public static final Type<AgeStatePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OalgoCraft.MOD_ID, "age_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AgeStatePayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, AgeStatePayload::age, AgeStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
