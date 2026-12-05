package com.rynotime.rynosbionics.event;

import com.rynotime.rynosbionics.RynosBionics;
import com.rynotime.rynosbionics.config.ServerConfig;
import com.rynotime.rynosbionics.registry.ModAttachments;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = RynosBionics.MODID)
public class CannonEvents {
    private static final Map<UUID, Integer> CHARGE_START_TICKS = new HashMap<>();

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        boolean charging = player.getData(ModAttachments.IS_CHARGING_CANNON);
        if (!charging) {
            CHARGE_START_TICKS.remove(player.getUUID());
            return;
        }

        int startTick = CHARGE_START_TICKS.computeIfAbsent(player.getUUID(), id -> player.tickCount);
        int fullChargeTicks = ServerConfig.INSTANCE.arm.cannon.fullChargeTicks;
        int elapsedTicks = Math.max(0, player.tickCount - startTick);
        float chargeRatio = fullChargeTicks > 0
                ? Mth.clamp(elapsedTicks / (float) fullChargeTicks, 0.0F, 1.0F)
                : 1.0F;
        int particleCount = Mth.floor(Mth.lerp(chargeRatio, 1.0F, 10.0F));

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

        for (int i = 0; i < particleCount; i++) {
            double offsetX = (player.getRandom().nextDouble() - 0.5D) * 0.28D;
            double offsetY = (player.getRandom().nextDouble() - 0.5D) * 0.28D;
            double offsetZ = (player.getRandom().nextDouble() - 0.5D) * 0.28D;

            serverLevel.sendParticles(
                    ParticleTypes.SCULK_CHARGE_POP,
                    muzzle.x + offsetX,
                    muzzle.y + offsetY,
                    muzzle.z + offsetZ,
                    1,
                    0.0D, 0.0D, 0.0D,
                    0.02D
            );
        }
    }
}
