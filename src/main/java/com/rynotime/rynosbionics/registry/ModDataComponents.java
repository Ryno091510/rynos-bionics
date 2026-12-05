package com.rynotime.rynosbionics.registry;

import com.mojang.serialization.Codec;
import com.rynotime.rynosbionics.RynosBionics;
import com.rynotime.rynosbionics.item.ArmMode;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, RynosBionics.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> THRUSTER_CHARGES =
            DATA_COMPONENTS.registerComponentType("thruster_charges", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> THRUSTER_RECHARGE_TICKS =
            DATA_COMPONENTS.registerComponentType("thruster_recharge_ticks", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
    );
    
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ArmMode>> ARM_MODE =
        DATA_COMPONENTS.registerComponentType("arm_mode", builder -> builder
            .persistent(ArmMode.CODEC)
            .networkSynchronized(ArmMode.STREAM_CODEC)
        );
    
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> MODE_SWITCH_COOLDOWN_TICKS =
        DATA_COMPONENTS.registerComponentType("mode_switch_cooldown_ticks", builder -> builder
            .persistent(Codec.INT)
            .networkSynchronized(ByteBufCodecs.VAR_INT)
        );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SHIELD_COOLDOWN_TICKS =
        DATA_COMPONENTS.registerComponentType("shield_cooldown_ticks", builder -> builder
                .persistent(Codec.INT)
                .networkSynchronized(ByteBufCodecs.VAR_INT)
        );

    public static void register(IEventBus modEventBus) {
        DATA_COMPONENTS.register(modEventBus);
    }
}
