package com.rynotime.rynosbionics.network;

import com.rynotime.rynosbionics.RynosBionics;
import com.rynotime.rynosbionics.client.ClientGameEvents;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ArmRecoilPayload(int entityId) implements CustomPacketPayload {
    public static final Type<ArmRecoilPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RynosBionics.MODID, "arm_recoil"));
    public static final StreamCodec<FriendlyByteBuf, ArmRecoilPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, ArmRecoilPayload::entityId, ArmRecoilPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleClient(final ArmRecoilPayload payload, final IPayloadContext context) {
        context.enqueueWork(() -> ClientGameEvents.triggerArmRecoil(payload.entityId()));
    }
}
