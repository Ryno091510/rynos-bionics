package com.rynotime.rynosbionics.event;

import com.rynotime.rynosbionics.RynosBionics;
import com.rynotime.rynosbionics.config.ServerConfig;
import com.rynotime.rynosbionics.item.ArmMode;
import com.rynotime.rynosbionics.item.BionicArmItem;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;

@EventBusSubscriber(modid = RynosBionics.MODID)
public class ShieldEvents {

    @SubscribeEvent
    public static void onShieldBlock(LivingShieldBlockEvent event) {
        var shieldConfig = ServerConfig.INSTANCE.arm.shield;
        // 1. Ensure the block wasn't canceled or disabled
        if (!event.getBlocked()) {
            return;
        }

        LivingEntity blocker = event.getEntity();
        // Run damage logic only on the server side
        if (blocker.level().isClientSide()) {
            return;
        }

        // 2. Verify the player/entity is blocking with your custom shield
        ItemStack activeShield = blocker.getUseItem();
        if (!activeShield.is(RynosBionics.BIONIC_ARM.get())) {
            return;
        }

        if (!(BionicArmItem.getMode(activeShield) == ArmMode.SHIELD)) {
            return;
        }

        // 3. Identify the attacker from the DamageSource
        DamageSource source = event.getDamageSource();
        Entity attacker = source.getEntity();

        // Check that an entity caused the damage and prevent self-damage loops
        if (attacker instanceof LivingEntity livingAttacker && livingAttacker != blocker) {
            float blockedAmount = event.getOriginalBlockedDamage();
            float reflectedDamage = blockedAmount * (shieldConfig.damageReflectPct / 100.0F);

            if (reflectedDamage > 0.0f) {
                // 4. Deal thorns-style damage back to the attacker
                livingAttacker.hurt(blocker.damageSources().thorns(blocker), reflectedDamage);
            }
        }
    }
}
