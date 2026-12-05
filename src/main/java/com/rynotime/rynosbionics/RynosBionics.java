package com.rynotime.rynosbionics;

import com.rynotime.rynosbionics.config.ServerConfig;
import com.rynotime.rynosbionics.entity.BionicFireballEntity;
import com.rynotime.rynosbionics.item.ArmMode;
import com.rynotime.rynosbionics.item.BionicArmItem;
import com.rynotime.rynosbionics.network.ArmRecoilPayload;
import com.rynotime.rynosbionics.network.FireCannonPayload;
import com.rynotime.rynosbionics.network.FireThrusterPayload;
import com.rynotime.rynosbionics.network.SetChargingCannonPayload;
import com.rynotime.rynosbionics.network.SwitchArmModePayload;
import com.rynotime.rynosbionics.registry.ModAttachments;
import com.rynotime.rynosbionics.registry.ModDataComponents;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod("rynosbionics")
public class RynosBionics {
    public static final String MODID = "rynosbionics";
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);

    public static final DeferredItem<BionicArmItem> BIONIC_ARM = ITEMS.registerItem("bionic_arm",
            properties -> new BionicArmItem(properties
                    .stacksTo(1)
                    .component(ModDataComponents.ARM_MODE.get(), ArmMode.CANNON)
                    .component(ModDataComponents.THRUSTER_CHARGES, Integer.MAX_VALUE)
                    .component(ModDataComponents.THRUSTER_RECHARGE_TICKS, 0)
                    .component(ModDataComponents.SHIELD_COOLDOWN_TICKS, 0)
                    .component(ModDataComponents.MODE_SWITCH_COOLDOWN_TICKS, 0)));
    public static final DeferredItem<Item> BIONIC_FIREBALL_ITEM = ITEMS.registerSimpleItem("bionic_fireball",
            new Item.Properties());

    // 2. Standard Universal Entities Register (Fixes your error!)
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister
            .create(BuiltInRegistries.ENTITY_TYPE, MODID);

    // 3. Registers the bionic fireball configuration safely using a DeferredHolder
    // wrapper
    public static final DeferredHolder<EntityType<?>, EntityType<BionicFireballEntity>> BIONIC_FIREBALL_TYPE = ENTITY_TYPES
            .register("bionic_fireball",
                    () -> EntityType.Builder.<BionicFireballEntity>of(BionicFireballEntity::new, MobCategory.MISC)
                            .sized(0.3125F, 0.3125F)
                            .clientTrackingRange(4)
                            .updateInterval(10)
                            .build("bionic_fireball"));

    public RynosBionics(IEventBus modEventBus, ModContainer modContainer) {
        ENTITY_TYPES.register(modEventBus); // Mounts the corrected entity registry
        ITEMS.register(modEventBus);
        ModAttachments.register(modEventBus);
        ModDataComponents.register(modEventBus);

        // Register server config and bake listeners
        modContainer.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        modEventBus.addListener(this::onConfigLoading);
        modEventBus.addListener(this::onConfigReloading);

        modEventBus.addListener(RegisterPayloadHandlersEvent.class, event -> {
            var registrar = event.registrar("1.0.0");

            registrar.playToServer(FireCannonPayload.TYPE, FireCannonPayload.CODEC, FireCannonPayload::handleServer);

            registrar.playToServer(FireThrusterPayload.TYPE, FireThrusterPayload.CODEC,
                    FireThrusterPayload::handleServer);

            registrar.playToServer(SwitchArmModePayload.TYPE, SwitchArmModePayload.CODEC,
                    SwitchArmModePayload::handleServer);

            registrar.playToClient(ArmRecoilPayload.TYPE, ArmRecoilPayload.CODEC, ArmRecoilPayload::handleClient);

            registrar.playToServer(SetChargingCannonPayload.TYPE, SetChargingCannonPayload.CODEC,
                    SetChargingCannonPayload::handleServer);
        });

        modEventBus.addListener(this::addCreative);
    }

    private void onConfigLoading(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == ServerConfig.SPEC) {
            ServerConfig.bake();
        }
    }

    private void onConfigReloading(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == ServerConfig.SPEC) {
            ServerConfig.bake();
        }
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(BIONIC_ARM);
        }
    }
}
