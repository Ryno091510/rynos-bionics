package com.rynotime.rynosbionics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.rynotime.rynosbionics.RynosBionics;
import com.rynotime.rynosbionics.client.model.BionicArmModel;
import com.rynotime.rynosbionics.client.render.BionicArmLayer;
import com.rynotime.rynosbionics.config.ServerConfig;
import com.rynotime.rynosbionics.item.ArmMode;
import com.rynotime.rynosbionics.item.BionicArmItem;
import com.rynotime.rynosbionics.network.FireCannonPayload;
import com.rynotime.rynosbionics.network.FireThrusterPayload;
import com.rynotime.rynosbionics.network.SetChargingCannonPayload;
import com.rynotime.rynosbionics.network.SwitchArmModePayload;
import com.rynotime.rynosbionics.registry.ModAttachments;
import com.rynotime.rynosbionics.registry.ModDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = RynosBionics.MODID, value = Dist.CLIENT)
public class ClientGameEvents {
    private static int chargeTicks = 0;
    private static boolean isCharging = false;

    private static final int MAX_RECOIL_TICKS = 8; // 0.4 seconds total kick + return
    private static final Map<Integer, Integer> PLAYER_RECOIL_TICKS = new HashMap<>();

    private static BionicArmModel firstPersonArmModel;
    private static boolean offhandClickApproved = false;

    private static void setChargingState(boolean charging, boolean hasPlayer) {
        if (isCharging != charging) {
            isCharging = charging;
            if (hasPlayer) {
                PacketDistributor.sendToServer(new SetChargingCannonPayload(charging));
            }
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();

        boolean inMain = player.getMainHandItem().is(RynosBionics.BIONIC_ARM.get());
        boolean inOff = player.getOffhandItem().is(RynosBionics.BIONIC_ARM.get());
        HumanoidArm mainArm = player.getMainArm();

        boolean isBlocking = player.isBlocking();
        InteractionHand usedHand = player.getUsedItemHand();
        boolean blockingMain = isBlocking && usedHand == InteractionHand.MAIN_HAND;
        boolean blockingOff = isBlocking && usedHand == InteractionHand.OFF_HAND;

        boolean chargingOff = player.getData(ModAttachments.IS_CHARGING_CANNON);

        if ((inMain && mainArm == HumanoidArm.LEFT) || (inOff && mainArm == HumanoidArm.RIGHT)) {
            boolean blockingLeft = (blockingMain && mainArm == HumanoidArm.LEFT)
                    || (blockingOff && mainArm == HumanoidArm.RIGHT);
            boolean chargingLeft = chargingOff && mainArm == HumanoidArm.RIGHT;

            model.leftArm.visible = false;
            model.leftSleeve.visible = false;

            if (blockingLeft) {
                model.leftArmPose = HumanoidModel.ArmPose.BLOCK;
            } else if (chargingLeft) {
                model.leftArmPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
            } else {
                model.leftArmPose = HumanoidModel.ArmPose.EMPTY;
            }
        }

        if ((inMain && mainArm == HumanoidArm.RIGHT) || (inOff && mainArm == HumanoidArm.LEFT)) {
            boolean blockingRight = (blockingMain && mainArm == HumanoidArm.RIGHT)
                    || (blockingOff && mainArm == HumanoidArm.LEFT);
            boolean chargingRight = chargingOff && mainArm == HumanoidArm.LEFT;

            model.rightArm.visible = false;
            model.rightSleeve.visible = false;

            if (blockingRight) {
                model.rightArmPose = HumanoidModel.ArmPose.BLOCK;
            } else if (chargingRight) {
                model.rightArmPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
            } else {
                model.rightArmPose = HumanoidModel.ArmPose.EMPTY;
            }
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (!event.getItemStack().is(RynosBionics.BIONIC_ARM.get()))
            return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null)
            return;

        event.setCanceled(true);

        if (firstPersonArmModel == null) {
            firstPersonArmModel = new BionicArmModel(mc.getEntityModels().bakeLayer(BionicArmModel.LAYER_LOCATION),
                    mc.getEntityModels().bakeLayer(BionicArmModel.SHIELD_LAYER_LOCATION));
        }

        HumanoidArm armSide = (event.getHand() == InteractionHand.MAIN_HAND)
                ? mc.player.getMainArm()
                : mc.player.getMainArm().getOpposite();

        boolean isBlockingThisHand = mc.player.isBlocking() && mc.player.getUsedItemHand() == event.getHand();

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();

        float side = (armSide == HumanoidArm.RIGHT) ? 1.0F : -1.0F;
        float equip = event.getEquipProgress();

        // Clean first-person arm placement (lower-left for offhand, lower-right for
        // main hand)
        poseStack.translate(side * 0.52F, -0.42F - (equip * 0.6F), -0.40F);

        if (isBlockingThisHand) {
            poseStack.translate(side * -0.18F, -0.02F, -0.20F);
            poseStack.mulPose(Axis.XP.rotationDegrees(0.0F));
            poseStack.mulPose(Axis.YP.rotationDegrees(side * -25.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(side * 65.0F));
        } else {
            // Steady aiming stance
            poseStack.mulPose(Axis.XP.rotationDegrees(-75.0F));
            poseStack.mulPose(Axis.YP.rotationDegrees(side * -12.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(side * 10.0F));
        }

        // Center the arm model on its pivot and apply muzzle recoil
        firstPersonArmModel.arm.setPos(0.0F, 0.0F, 0.0F);
        firstPersonArmModel.arm.setRotation(0.0F, 0.0F, 0.0F);

        float recoil = getRecoilOffset(mc.player.getId(), event.getPartialTick());
        firstPersonArmModel.muzzle.setPos(0.0F, -recoil, 0.0F);

        // Pass 1: Solid armor
        VertexConsumer consumer = event.getMultiBufferSource()
                .getBuffer(RenderType.entityCutoutNoCull(BionicArmLayer.TEXTURE));
        firstPersonArmModel.arm.render(poseStack, consumer, event.getPackedLight(), OverlayTexture.NO_OVERLAY);

        // Pass 2: Emissive vents & emitter tip
        int glowColor = BionicArmItem.getMode(event.getItemStack()).getGlowColor();
        VertexConsumer glowConsumer = event.getMultiBufferSource()
                .getBuffer(RenderType.entityTranslucentEmissive(BionicArmLayer.GLOW_TEXTURE));
        firstPersonArmModel.arm.render(poseStack, glowConsumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                glowColor);

        // Pass 3: Translucent gold energy shield
        firstPersonArmModel.shield.visible = isBlockingThisHand;
        if (isBlockingThisHand) {
            firstPersonArmModel.shield.setPos(0.0F, 0.0F, 0.0F);
            firstPersonArmModel.shield.setRotation(0.0F, 0.0F, 0.0F);

            VertexConsumer shieldConsumer = event.getMultiBufferSource()
                    .getBuffer(RenderType.entityTranslucentEmissive(BionicArmLayer.SHIELD_TEXTURE));
            firstPersonArmModel.shield.render(poseStack, shieldConsumer, LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, 0x75FFB300);
        }

        poseStack.popPose();
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide()
                && event.getHand() == InteractionHand.OFF_HAND
                && event.getItemStack().is(RynosBionics.BIONIC_ARM.get())) {
            offhandClickApproved = true;
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;

        armTickProcess(mc, player, event);
    }

    private static void armTickProcess(Minecraft mc, Player player, ClientTickEvent.Post event) {

        if (!PLAYER_RECOIL_TICKS.isEmpty()) {
            PLAYER_RECOIL_TICKS.replaceAll((id, ticks) -> ticks - 1);
            PLAYER_RECOIL_TICKS.values().removeIf(ticks -> ticks <= 0);
        }

        if (player == null || mc.screen != null) {
            chargeTicks = 0;
            setChargingState(false, player != null);
            offhandClickApproved = false;
            return;
        }

        ItemStack offhand = player.getOffhandItem();
        boolean holdingArm = offhand.is(RynosBionics.BIONIC_ARM.get());

        // 1. Handle Mode-Switch Keypress
        while (ClientModEvents.SWITCH_ARM_MODE_KEY.consumeClick()) {
            if (holdingArm) {
                chargeTicks = 0;
                setChargingState(false, true);
                offhandClickApproved = false;
                PacketDistributor.sendToServer(new SwitchArmModePayload());
            }
        }
        if (!holdingArm || player.isUsingItem()) {
            chargeTicks = 0;
            setChargingState(false, true);
            offhandClickApproved = false;
            return;
        }
        // 2. Branch right-click behavior based on the active ArmMode
        ArmMode mode = BionicArmItem.getMode(offhand);
        boolean useKeyDown = mc.options.keyUse.isDown();
        if (!useKeyDown) {
            offhandClickApproved = false;
        }
        switch (mode) {
            case CANNON -> {
                var cannonConfig = ServerConfig.INSTANCE.arm.cannon;
                if (!useKeyDown) {
                    if (isCharging && chargeTicks > 0) {
                        PacketDistributor.sendToServer(new FireCannonPayload(chargeTicks));
                        triggerArmRecoil(player.getId());
                    }
                    chargeTicks = 0;
                    setChargingState(false, true);
                    return;
                }
                // Only allow charging to begin once the item cooldown finishes
                if (!isCharging && offhandClickApproved && !player.getCooldowns().isOnCooldown(offhand.getItem())) {
                    setChargingState(true, true);
                }
                if (isCharging) {
                    chargeTicks = Math.min(chargeTicks + 1, cannonConfig.fullChargeTicks);

                    int percent = (int) ((chargeTicks / (float) cannonConfig.fullChargeTicks) * 100);
                    player.displayClientMessage(Component.literal("Charge: ").withStyle(ChatFormatting.AQUA)
                            .append(Component.literal(percent + "%").withStyle(ChatFormatting.GRAY)), true);
                }
            }
            case SHIELD -> {
            }
            case THRUSTER -> {
                var thrusterConfig = ServerConfig.INSTANCE.arm.thruster;
                if (offhandClickApproved && !player.getCooldowns().isOnCooldown(offhand.getItem())) {
                    int charges = offhand.getOrDefault(ModDataComponents.THRUSTER_CHARGES,
                            thrusterConfig.maxCharges);
                    if (charges > 0 || player.getAbilities().instabuild) {
                        PacketDistributor.sendToServer(new FireThrusterPayload());
                        triggerArmRecoil(player.getId());
                    }
                    offhandClickApproved = false;
                }
            }
        }
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        if (player.isUsingItem()
                && player.getUseItem().is(RynosBionics.BIONIC_ARM.get())
                && BionicArmItem.getMode(player.getUseItem()) == ArmMode.SHIELD) {
            var input = event.getInput();
            input.forwardImpulse *= 3.5F;
            input.leftImpulse *= 3.5F;
        }
    }

    public static void triggerArmRecoil(int entityId) {
        PLAYER_RECOIL_TICKS.put(entityId, MAX_RECOIL_TICKS);
    }

    public static float getRecoilOffset(int entityId, float partialTick) {
        Integer ticks = PLAYER_RECOIL_TICKS.get(entityId);
        if (ticks == null || ticks <= 0)
            return 0.0F;
        float progress = 1.0F - ((ticks - partialTick) / (float) MAX_RECOIL_TICKS);
        progress = Mth.clamp(progress, 0.0F, 1.0F);
        float curve = (progress < 0.25F)
                ? (progress / 0.25F)
                : (1.0F - ((progress - 0.25F) / 0.75F));
        return curve * 2.0F;
    }

    public static boolean isChargingCannon() {
        return isCharging;
    }

}
