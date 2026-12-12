package com.oalgocraft.core.network;

import com.oalgocraft.core.OalgoCraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record RulesSyncPayload(String json) implements CustomPacketPayload {
    public static final Type<RulesSyncPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OalgoCraft.MOD_ID, "age_rules"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RulesSyncPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> buffer.writeUtf(payload.json(), 65535),
            buffer -> new RulesSyncPayload(buffer.readUtf(65535)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
