package com.rynotime.rynosbionics.network;

import com.rynotime.rynosbionics.RynosBionics;
import com.rynotime.rynosbionics.config.ServerConfig;
import com.rynotime.rynosbionics.entity.BionicFireballEntity;
import com.rynotime.rynosbionics.item.ArmMode;
import com.rynotime.rynosbionics.item.BionicArmItem;
import com.rynotime.rynosbionics.registry.ModAttachments;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record FireCannonPayload(int chargeTicks) implements CustomPacketPayload {
    public static final Type<FireCannonPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RynosBionics.MODID, "fire_cannon"));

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
                var launcherItem = RynosBionics.BIONIC_ARM.get();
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

                    Vec3 look = player.getViewVector(1.0F).normalize();
                    Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
                    Vec3 right = look.cross(up);
                    if (right.lengthSqr() < 0.0001D) {
                        // Looking almost straight up/down: use the player's body direction
                        // so the arm-side offset remains stable.
                        float bodyYaw = player.getYRot() * ((float) Math.PI / 180.0F);
                        right = new Vec3(Math.cos(bodyYaw), 0.0D, -Math.sin(bodyYaw));
                    } else {
                        right = right.normalize();
                    }

                    // The cannon is held in the offhand. Move from the body toward that arm,
                    // then forward to the muzzle and slightly down from the eyes.
                    double armSide = player.getMainArm() == HumanoidArm.RIGHT ? -1.0D : 1.0D;
                    Vec3 muzzle = player.getEyePosition()
                            .add(right.scale(armSide * 0.25D)) // Out
                            .add(look.scale(0.8D)) // Forward
                            .add(0.0D, -0.35D, 0.0D); // Vertical

                    fireball.setPos(muzzle.x, muzzle.y, muzzle.z);
                    player.level().addFreshEntity(fireball);

                    player.getCooldowns().addCooldown(launcherItem, cannonConfig.cooldownTicks);

                    player.setData(ModAttachments.IS_CHARGING_CANNON, false);
                    PacketDistributor.sendToPlayersTrackingEntity(player, new ArmRecoilPayload(player.getId()));
                }
            }
        });
    }
}
