package de.teamlapen.library.api.world.items;

import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

/**
 * Simple interface for tileInventory that exist in different tiers.
 */
public interface IItemWithTier extends ItemLike {

    default void addTierInformation(@NotNull Consumer<Component> tooltip) {
        Tier tier = getTier();
        if (tier != Tier.NORMAL) {
            ChatFormatting format = tier == Tier.ENHANCED ? ChatFormatting.YELLOW : ChatFormatting.AQUA;
            tooltip.accept(Component.translatable("tooltip.factionapi.tier." + tier.getSerializedName().toLowerCase()).withStyle(format));
        }
    }

    /**
     * @return The tier of the item stack
     */
    Tier getTier();

    enum Tier implements StringRepresentable {
        NORMAL("normal"),
        ENHANCED("enhanced"),
        ULTIMATE("ultimate");

        private final String name;

        public static final Codec<Tier> CODEC = StringRepresentable.fromEnum(Tier::values);
        public static final StreamCodec<? super RegistryFriendlyByteBuf, Tier> STREAM_CODEC = NeoForgeStreamCodecs.enumCodec(Tier.class);

        Tier(String name) {
            this.name = name;
        }

        public @NotNull String getName() {
            return this.getSerializedName();
        }

        @NotNull
        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
