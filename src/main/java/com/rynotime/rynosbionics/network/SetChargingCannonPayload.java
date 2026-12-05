package com.rynotime.rynosbionics.network;

import com.rynotime.rynosbionics.RynosBionics;
import com.rynotime.rynosbionics.item.ArmMode;
import com.rynotime.rynosbionics.item.BionicArmItem;
import com.rynotime.rynosbionics.registry.ModAttachments;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SetChargingCannonPayload(boolean charging) implements CustomPacketPayload {
    public static final Type<SetChargingCannonPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RynosBionics.MODID, "set_charging_cannon"));
    public static final StreamCodec<FriendlyByteBuf, SetChargingCannonPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.BOOL, SetChargingCannonPayload::charging, SetChargingCannonPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleServer(final SetChargingCannonPayload payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                boolean holdingCannon = player.getOffhandItem().is(RynosBionics.BIONIC_ARM.get())
                        && BionicArmItem.getMode(player.getOffhandItem()) == ArmMode.CANNON;
                player.setData(ModAttachments.IS_CHARGING_CANNON, payload.charging() && holdingCannon);
            }
        });
    }
}
