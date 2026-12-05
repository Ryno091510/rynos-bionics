package com.rynotime.rynosbionics.registry;

import com.mojang.serialization.Codec;
import com.rynotime.rynosbionics.RynosBionics;

import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister
            .create(NeoForgeRegistries.ATTACHMENT_TYPES, RynosBionics.MODID);

    public static final Supplier<AttachmentType<Boolean>> THRUSTER_LAUNCHED = ATTACHMENT_TYPES
            .register("thruster_launched", () -> AttachmentType.builder(() -> false)
                    .serialize(Codec.BOOL)
                    .build());

    public static final Supplier<AttachmentType<Boolean>> IS_CHARGING_CANNON = ATTACHMENT_TYPES
            .register("is_charging_cannon", () -> AttachmentType.builder(() -> false)
                    .sync(ByteBufCodecs.BOOL) // Automatically syncs to all tracking clients!
                    .build());

    public static void register(IEventBus modEventBus) {
        ATTACHMENT_TYPES.register(modEventBus);
    }
}
