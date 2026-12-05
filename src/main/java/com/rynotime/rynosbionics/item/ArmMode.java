package com.rynotime.rynosbionics.item;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

import java.util.function.IntFunction;

public enum ArmMode implements StringRepresentable {
    CANNON(0, "cannon", "Cannon", ChatFormatting.AQUA, 0xFF00D7FF),     // Bright Cyan
    SHIELD(1, "shield", "Shield", ChatFormatting.GOLD, 0xFFFFB300),     // Radiant Gold
    THRUSTER(2, "thruster", "Thruster", ChatFormatting.RED, 0xFFFF2A2A); // Thruster Red

    // ... keep your existing BY_ID, CODEC, and STREAM_CODEC ...

    private final int id;
    private final String serializedName;
    private final String displayName;
    private final ChatFormatting color;
    private final int glowColor;

    ArmMode(int id, String serializedName, String displayName, ChatFormatting color, int glowColor) {
        this.id = id;
        this.serializedName = serializedName;
        this.displayName = displayName;
        this.color = color;
        this.glowColor = glowColor;
    }

    public int getGlowColor() {
        return this.glowColor;
    }

    // 1. Maps an integer ID (0, 1, 2) back to the enum safely for networking
    public static final IntFunction<ArmMode> BY_ID =
        ByIdMap.continuous(ArmMode::getId, values(), ByIdMap.OutOfBoundsStrategy.WRAP);

    // 2. Codec for saving/loading the mode to disk (world save / NBT)
    public static final Codec<ArmMode> CODEC = StringRepresentable.fromEnum(ArmMode::values);

    // 3. StreamCodec for syncing the mode over the network between server and client
    public static final StreamCodec<ByteBuf, ArmMode> STREAM_CODEC =
        ByteBufCodecs.idMapper(BY_ID, ArmMode::getId);

    public int getId() {
        return this.id;
    }

    public ChatFormatting getFormattingColor() {
        return this.color;
    }

    @Override
    public String getSerializedName() {
        return this.serializedName;
    }

    public Component getDisplayComponent() {
        return Component.literal(this.displayName).withStyle(this.color);
    }

    // Cycles CANNON -> SHIELD -> THRUSTER -> CANNON
    public ArmMode next() {
        ArmMode[] modes = values();
        return modes[(this.ordinal() + 1) % modes.length];
    }
}
