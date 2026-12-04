package com.rynotime.rynosextras.client;

import com.rynotime.rynosextras.RynosExtras;
import com.rynotime.rynosextras.client.model.BionicArmModel;
import com.rynotime.rynosextras.client.render.BionicArmLayer;
import com.rynotime.rynosextras.entity.BionicFireballEntity;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = RynosExtras.MODID, value = Dist.CLIENT)
public class ClientModEvents {
    
    public static final KeyMapping SWITCH_ARM_MODE_KEY = new KeyMapping(
        "key.rynosextras.switch_arm_mode", 
        GLFW.GLFW_KEY_X, 
        "key.categories.rynosextras"
    );

    @SubscribeEvent
    public static void registerKeys(net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent event) {
        event.register(SWITCH_ARM_MODE_KEY);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        net.minecraft.world.entity.EntityType<BionicFireballEntity> castedType = 
            (net.minecraft.world.entity.EntityType<BionicFireballEntity>) RynosExtras.BIONIC_FIREBALL_TYPE.get();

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
