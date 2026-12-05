package com.rynotime.rynosbionics.network;

import com.rynotime.rynosbionics.RynosBionics;
import com.rynotime.rynosbionics.config.ServerConfig;
import com.rynotime.rynosbionics.item.ArmMode;
import com.rynotime.rynosbionics.registry.ModDataComponents;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SwitchArmModePayload() implements CustomPacketPayload {
    public static final Type<SwitchArmModePayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(RynosBionics.MODID, "switch_arm_mode"));

    public static final StreamCodec<ByteBuf, SwitchArmModePayload> CODEC =
        StreamCodec.unit(new SwitchArmModePayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(final SwitchArmModePayload payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            var armConfig = ServerConfig.INSTANCE.arm;
            if (context.player() instanceof ServerPlayer player) {
                var launcherItem = RynosBionics.BIONIC_ARM.get();
                ItemStack offhand = player.getItemInHand(InteractionHand.OFF_HAND);
                if (offhand.is(launcherItem)) {
                    
                    if (player.getCooldowns().isOnCooldown(launcherItem)) {
                        return;
                    }

                    ArmMode current = offhand.getOrDefault(ModDataComponents.ARM_MODE.get(), ArmMode.CANNON);
                    ArmMode next = current.next();

                    // Updates the ItemStack on the server and automatically syncs to the client
                    offhand.set(ModDataComponents.ARM_MODE.get(), next);

                    player.displayClientMessage(
                        Component.literal("Arm Mode: ").append(next.getDisplayComponent()),
                        true
                    );
                    player.level().playSound(null, player.blockPosition(),
                        SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.6F, 1.4F);
                    
                    player.getCooldowns().addCooldown(launcherItem, armConfig.modeSwitchSpeed);
                }
            }
        });
    }
}
