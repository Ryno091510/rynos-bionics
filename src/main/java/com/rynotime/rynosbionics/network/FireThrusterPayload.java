package com.rynotime.rynosbionics.network;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SimpleExplosionDamageCalculator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;

import com.rynotime.rynosbionics.RynosBionics;
import com.rynotime.rynosbionics.config.ServerConfig;
import com.rynotime.rynosbionics.item.ArmMode;
import com.rynotime.rynosbionics.item.BionicArmItem;
import com.rynotime.rynosbionics.registry.ModAttachments;
import com.rynotime.rynosbionics.registry.ModDataComponents;

public record FireThrusterPayload() implements CustomPacketPayload {
    public static final FireThrusterPayload INSTANCE = new FireThrusterPayload();
    public static final Type<FireThrusterPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(RynosBionics.MODID, "fire_thruster"));
    public static final StreamCodec<FriendlyByteBuf, FireThrusterPayload> CODEC = StreamCodec.unit(INSTANCE);

    // Replicates vanilla WindCharge knockback & block-toggling behavior without block destruction or damage
    private static final ExplosionDamageCalculator THRUSTER_DAMAGE_CALCULATOR = new SimpleExplosionDamageCalculator(
            false,
            false,
            Optional.of(1.0F),
            Optional.empty()
    );
    private static final Holder<SoundEvent> FIRE_CHARGE_SOUND = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.FIRECHARGE_USE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(final FireThrusterPayload payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            var thrusterConfig = ServerConfig.INSTANCE.arm.thruster;
            if (context.player() instanceof ServerPlayer player) {
                var launcherItem = RynosBionics.BIONIC_ARM.get();
                ItemStack offhandStack = player.getOffhandItem();

                if (offhandStack.is(launcherItem) && BionicArmItem.getMode(offhandStack) == ArmMode.THRUSTER) {
                    if (player.getCooldowns().isOnCooldown(launcherItem)) {
                        return;
                    }

                    int charges = offhandStack.getOrDefault(ModDataComponents.THRUSTER_CHARGES, thrusterConfig.maxCharges);
                    if (charges <= 0 && !player.getAbilities().instabuild) {
                        return;
                    }

                    // 2. Consume 1 charge and apply the 10-tick (0.5s) fire cooldown
                    if (!player.getAbilities().instabuild) {
                        offhandStack.set(ModDataComponents.THRUSTER_CHARGES, charges - 1);
                    }
                    player.getCooldowns().addCooldown(launcherItem, thrusterConfig.cooldownTicks);

                    ServerLevel level = player.serverLevel();

                    Vec3 playerLookAngle = player.getLookAngle();
                    Vec3 playerEyePos = player.getEyePosition();
                    Vec3 maxReachPos = playerEyePos.add(playerLookAngle.scale(1.5F));

                    BlockHitResult hitResult = level.clip(new ClipContext(
                            playerEyePos,
                            maxReachPos,
                            ClipContext.Block.COLLIDER,
                            ClipContext.Fluid.NONE,
                            player
                    ));
                    Vec3 pos = hitResult.getLocation().subtract(playerLookAngle.scale(0.1));

                    float radius = 3.0F; // Vanilla WindCharge radius is 1.2F; Breeze is 3.0F

                    // 1. Trigger the wind-burst explosion
                    level.explode(
                            player,
                            null,
                            THRUSTER_DAMAGE_CALCULATOR,
                            pos.x(), pos.y(), pos.z(),
                            radius,
                            false,
                            Level.ExplosionInteraction.NONE,
                            ParticleTypes.SONIC_BOOM,
                            ParticleTypes.SONIC_BOOM,
                            FIRE_CHARGE_SOUND
                    );

                    Vec3 launchVec = playerLookAngle.scale(-1.5F).add(0.0, 0.1, 0.0);
                    player.setDeltaMovement(player.getDeltaMovement().add(launchVec));
                    player.hurtMarked = true;
                    player.setData(ModAttachments.THRUSTER_LAUNCHED, true);
                    player.resetFallDistance();

                    // 2. Ignite all entities in the blast radius except the firing player
                    AABB blastArea = AABB.ofSize(pos, radius * 2.0, radius * 2.0, radius * 2.0);
                    for (Entity target : level.getEntities(player, blastArea)) {
                        if (target.distanceToSqr(pos) <= (radius * radius)) {
                            target.igniteForSeconds(5.0F);
                        }
                    }
                    
                    PacketDistributor.sendToPlayersTrackingEntity(player, new ArmRecoilPayload(player.getId()));
                }
            }
        });
    }
}
