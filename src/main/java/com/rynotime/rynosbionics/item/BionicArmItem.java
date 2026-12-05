package com.rynotime.rynosbionics.item;

import java.util.List;

import com.rynotime.rynosbionics.config.ServerConfig;
import static com.rynotime.rynosbionics.config.ServerConfig.Arm.Shield.StunBehaviors;
import com.rynotime.rynosbionics.registry.ModDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

public class BionicArmItem extends Item {

    public BionicArmItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        var armConfig = ServerConfig.INSTANCE.arm;
        if (!level.isClientSide() && entity instanceof Player player) {
            if (getMode(stack) == ArmMode.SHIELD && player.getCooldowns().isOnCooldown(this)
                    && armConfig.shield.stunBehavior != StunBehaviors.STUN_FULL_ARM) {
                // Check if the cooldown is longer than your normal 20-tick Cannon/Thruster
                // cooldowns
                int cooldownTicks = getRemainingCooldownTicks(player, this);

                if (cooldownTicks > 30) {
                    player.getCooldowns().removeCooldown(this);

                    if (armConfig.shield.stunBehavior == StunBehaviors.STUN_SHIELD_ONLY) {
                        stack.set(ModDataComponents.SHIELD_COOLDOWN_TICKS,
                                (armConfig.shield.stunCooldownTicks == 0 ? cooldownTicks : armConfig.shield.stunCooldownTicks));
                    }
                }
            }

            int shieldCooldown = stack.getOrDefault(ModDataComponents.SHIELD_COOLDOWN_TICKS, 0);
            if (shieldCooldown > 0) {
                stack.set(ModDataComponents.SHIELD_COOLDOWN_TICKS, shieldCooldown - 1);
            }

            int charges = stack.getOrDefault(ModDataComponents.THRUSTER_CHARGES, armConfig.thruster.maxCharges);
            if (charges < armConfig.thruster.maxCharges) {
                int ticks = stack.getOrDefault(ModDataComponents.THRUSTER_RECHARGE_TICKS, 0) + 1;
                if (ticks >= armConfig.thruster.reloadTicks) {
                    stack.set(ModDataComponents.THRUSTER_CHARGES, charges + 1);
                    stack.set(ModDataComponents.THRUSTER_RECHARGE_TICKS, 0);
                } else {
                    stack.set(ModDataComponents.THRUSTER_RECHARGE_TICKS, ticks);
                }
            }

            if (charges > armConfig.thruster.maxCharges) {
                stack.set(ModDataComponents.THRUSTER_CHARGES, armConfig.thruster.maxCharges);
                stack.set(ModDataComponents.THRUSTER_RECHARGE_TICKS, 0);
            }
        }
    }

    public static ArmMode getMode(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.ARM_MODE.get(), ArmMode.CANNON);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents,
            TooltipFlag tooltipFlag) {
        ArmMode mode = getMode(stack);
        tooltipComponents.add(
                Component.literal("Mode: ").withStyle(ChatFormatting.GRAY).append(mode.getDisplayComponent()));
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (getMode(stack) == ArmMode.SHIELD) {
            int shieldCooldown = stack.getOrDefault(ModDataComponents.SHIELD_COOLDOWN_TICKS, 0);
            if (shieldCooldown > 0) {
                return InteractionResultHolder.fail(stack);
            }
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        } else {
            return InteractionResultHolder.pass(stack);
        }
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        if (getMode(stack) == ArmMode.SHIELD) {
            return 72000;
        } else {
            return 0;
        }
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        if (getMode(stack) == ArmMode.SHIELD) {
            return UseAnim.BLOCK;
        } else {
            return UseAnim.NONE;
        }
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility itemAbility) {
        if (getMode(stack) == ArmMode.SHIELD && itemAbility == ItemAbilities.SHIELD_BLOCK) {
            return true;
        } else {
            return super.canPerformAction(stack, itemAbility);
        }
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        var armConfig = ServerConfig.INSTANCE.arm;
        ArmMode mode = getMode(stack);
        if (mode == ArmMode.SHIELD) {
            return stack.getOrDefault(ModDataComponents.SHIELD_COOLDOWN_TICKS, 0) > 0;
        }
        if (mode == ArmMode.THRUSTER) {
            int charges = stack.getOrDefault(ModDataComponents.THRUSTER_CHARGES, armConfig.thruster.maxCharges);
            return charges < armConfig.thruster.maxCharges; // Visible whenever recharging
        }
        return false;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        var armConfig = ServerConfig.INSTANCE.arm;
        ArmMode mode = getMode(stack);
        if (mode == ArmMode.SHIELD) {
            int remaining = stack.getOrDefault(ModDataComponents.SHIELD_COOLDOWN_TICKS, 0);
            return Math.round(13.0F * (1.0F - (remaining / 100.0F)));
        }
        if (mode == ArmMode.THRUSTER) {
            int charges = stack.getOrDefault(ModDataComponents.THRUSTER_CHARGES, armConfig.thruster.maxCharges);
            int ticks = stack.getOrDefault(ModDataComponents.THRUSTER_RECHARGE_TICKS, 0);
            float totalProgress = (charges * armConfig.thruster.reloadTicks + ticks)
                    / (float) (armConfig.thruster.maxCharges * armConfig.thruster.reloadTicks);
            return Math.round(13.0F * totalProgress);
        }
        return 0;
    }

    @Override
    public int getBarColor(ItemStack stack) {
        var armConfig = ServerConfig.INSTANCE.arm;
        ArmMode mode = getMode(stack);
        if (mode == ArmMode.SHIELD) {
            return 0xFF5555; // Red for broken shield
        }
        if (mode == ArmMode.THRUSTER) {
            int charges = stack.getOrDefault(ModDataComponents.THRUSTER_CHARGES, armConfig.thruster.maxCharges);
            return (charges >= 1) ? 0x00E5FF : 0xFF8800; // Cyan if 1+ charge is usable, Orange if completely empty
        }
        return super.getBarColor(stack);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack) || getMode(oldStack) != getMode(newStack);
    }

    public static int getRemainingCooldownTicks(Player player, Item item) {
        ItemCooldowns cooldowns = player.getCooldowns();
        ItemCooldowns.CooldownInstance instance = cooldowns.cooldowns.get(item);

        if (instance == null) {
            return 0;
        }

        return Math.max(0, instance.endTime - cooldowns.tickCount);
    }
}
