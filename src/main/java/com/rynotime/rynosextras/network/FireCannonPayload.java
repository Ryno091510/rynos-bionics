package com.rynotime.rynosextras.network;

import com.rynotime.rynosextras.RynosExtras;
import com.rynotime.rynosextras.ServerConfig;
import com.rynotime.rynosextras.entity.BionicFireballEntity;
import com.rynotime.rynosextras.item.ArmMode;
import com.rynotime.rynosextras.item.BionicArmItem;
import com.rynotime.rynosextras.registry.ModAttachments;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record FireCannonPayload(int chargeTicks) implements CustomPacketPayload {
    public static final Type<FireCannonPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RynosExtras.MODID, "fire_cannon"));

    public static final StreamCodec<FriendlyByteBuf, FireCannonPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            FireCannonPayload::chargeTicks,
            FireCannonPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(final FireCannonPayload payload, final IPayloadContext context) {
        context.enqueueWork(() -> {

            var cannonConfig = ServerConfig.INSTANCE.arm.cannon;

            if (context.player() instanceof ServerPlayer player) {
                var launcherItem = RynosExtras.BIONIC_ARM.get();
                ItemStack offhandStack = player.getOffhandItem();

                if (offhandStack.is(launcherItem) && BionicArmItem.getMode(offhandStack) == ArmMode.CANNON) {
                    // 1. Block firing if the cooldown is still active
                    if (player.getCooldowns().isOnCooldown(launcherItem)) {
                        return;
                    }

                    // Clamp between 0 and 40 ticks (2 seconds max charge)
                    int clampedTicks = Mth.clamp(payload.chargeTicks(), 0, (int) cannonConfig.fullChargeTicks);
                    float chargeRatio = cannonConfig.fullChargeTicks > 0
                            ? (float) clampedTicks / cannonConfig.fullChargeTicks
                            : 1.0f;

                    // Scale damage from 6.0 -> 18.0 and explosion power from 1.5 -> 4.0
                    float directDamage = Mth.lerp(chargeRatio, cannonConfig.minDirectDamage,
                            cannonConfig.maxDirectDamage);
                    float explosionPower = Mth.lerp(chargeRatio, cannonConfig.minExplosionDamage,
                            cannonConfig.maxExplosionDamage);

                    Vec3 lookVec = player.getLookAngle();
                    Vec3 initialVelocity = lookVec.scale(Mth.lerp(chargeRatio, 0.1D, 0.25D));

                    BionicFireballEntity fireball = new BionicFireballEntity(
                            player.level(),
                            player,
                            initialVelocity,
                            directDamage,
                            explosionPower);

                    fireball.setPos(player.getX() + lookVec.x * 0.5D, player.getEyeY(),
                            player.getZ() + lookVec.z * 0.5D);
                    player.level().addFreshEntity(fireball);

                    player.getCooldowns().addCooldown(launcherItem, cannonConfig.cooldownTicks);

                    player.setData(ModAttachments.IS_CHARGING_CANNON, false);
                    PacketDistributor.sendToPlayersTrackingEntity(player, new ArmRecoilPayload(player.getId()));
                }
            }
        });
    }
}
