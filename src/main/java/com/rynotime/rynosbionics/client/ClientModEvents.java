package com.rynotime.rynosbionics.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

import org.lwjgl.glfw.GLFW;

import com.rynotime.rynosbionics.RynosBionics;
import com.rynotime.rynosbionics.client.model.BionicArmModel;
import com.rynotime.rynosbionics.client.render.BionicArmLayer;
import com.rynotime.rynosbionics.entity.BionicFireballEntity;
import com.rynotime.rynosbionics.item.ArmMode;
import com.rynotime.rynosbionics.registry.ModDataComponents;

@EventBusSubscriber(modid = RynosBionics.MODID, value = Dist.CLIENT)
public class ClientModEvents {
    
    public static final KeyMapping SWITCH_ARM_MODE_KEY = new KeyMapping(
        "key.rynosbionics.switch_arm_mode", 
        GLFW.GLFW_KEY_X, 
        "key.categories.rynosbionics"
    );

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemProperties.register(
                RynosBionics.BIONIC_ARM.get(),
                ResourceLocation.fromNamespaceAndPath(RynosBionics.MODID, "arm_mode"),
                (stack, level, entity, seed) -> {
                    ArmMode mode = stack.getOrDefault(ModDataComponents.ARM_MODE.get(), ArmMode.CANNON);
                    return (float) mode.getId();
                }
            );
        });
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            // Only tint layer1 (the glowing parts); leave layer0 (the metal arm) untinted
            if (tintIndex == 1) {
                ArmMode mode = stack.getOrDefault(ModDataComponents.ARM_MODE.get(), ArmMode.CANNON);
                return mode.getGlowColor();
            }
            return 0xFFFFFFFF; // White = no tint
        }, RynosBionics.BIONIC_ARM.get());
    }

    @SubscribeEvent
    public static void registerKeys(net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent event) {
        event.register(SWITCH_ARM_MODE_KEY);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        net.minecraft.world.entity.EntityType<BionicFireballEntity> castedType = 
            (net.minecraft.world.entity.EntityType<BionicFireballEntity>) RynosBionics.BIONIC_FIREBALL_TYPE.get();

        // The compiler will now accept ThrownItemRenderer because BionicFireballEntity implements ItemSupplier!
        event.registerEntityRenderer(castedType, ThrownItemRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BionicArmModel.LAYER_LOCATION, BionicArmModel::createBodyLayer);
        event.registerLayerDefinition(BionicArmModel.SHIELD_LAYER_LOCATION, BionicArmModel::createShieldLayer);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skinType : event.getSkins()) {
            if (event.getSkin(skinType) instanceof PlayerRenderer playerRenderer) {
                playerRenderer.addLayer(new BionicArmLayer(playerRenderer, event.getEntityModels()));
            }
    }
}
}
