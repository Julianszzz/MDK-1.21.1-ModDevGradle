package com.example.tribunal;

import java.util.List;
import java.util.UUID;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ConocidosPayload(List<UUID> uuids) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ConocidosPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(TribunalMod.MODID, "conocidos"));

    public static final StreamCodec<ByteBuf, ConocidosPayload> CODEC =
            UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list())
                    .map(ConocidosPayload::new, ConocidosPayload::uuids);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}