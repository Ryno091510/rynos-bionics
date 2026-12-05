package com.rynotime.rynosbionics.event;

import com.rynotime.rynosbionics.RynosBionics;
import com.rynotime.rynosbionics.registry.ModAttachments;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = RynosBionics.MODID)
public class ThrusterEvents {

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (player.getData(ModAttachments.THRUSTER_LAUNCHED)) {
                // Consume the flag so normal falls afterward still deal damage
                player.setData(ModAttachments.THRUSTER_LAUNCHED, false);

                event.setDamageMultiplier(event.getDamageMultiplier() * 0.15F); // Only take 15% Fall Damage when landing from the thruster
                
                if (player.level() instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(
                            ParticleTypes.SCULK_CHARGE_POP,
                            player.getX(), player.getY() + 0.1, player.getZ(),
                            15,
                            0.4, 0.05, 0.4,
                            0.02
                    );
                }
            }
        }
    }

    // Cleanup: clear the flag if the player lands in water, grabs a ladder, or flies
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (player.getData(ModAttachments.THRUSTER_LAUNCHED)) {
                if (player.isInWater() || player.onClimbable() || player.getAbilities().flying || player.isFallFlying()) {
                    player.setData(ModAttachments.THRUSTER_LAUNCHED, false);
                }
            }
        }
    }
}
