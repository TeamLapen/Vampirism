package de.teamlapen.vampirism.common.core;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import de.teamlapen.library.api.world.items.IItemWithTier;
import de.teamlapen.vampirism.REFERENCE;
import de.teamlapen.vampirism.api.VampirismDataComponents;
import de.teamlapen.vampirism.api.world.items.components.IVampireBook;
import de.teamlapen.vampirism.common.components.predicates.VampireBookPredicate;
import de.teamlapen.vampirism.common.world.items.component.*;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.predicates.DataComponentPredicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStackTemplate;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModDataComponents {

    public static final DeferredRegister.DataComponents ITEM_DATA_COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, REFERENCE.MODID);
    public static final DeferredRegister<DataComponentPredicate.Type<?>> ITEM_DATA_COMPONENTS_PREDICATES = DeferredRegister.create(Registries.DATA_COMPONENT_PREDICATE_TYPE, REFERENCE.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<OilContent>> OIL = ITEM_DATA_COMPONENTS.register(VampirismDataComponents.Keys.OIL_CONTENTS.getPath(), () -> DataComponentType.<OilContent>builder().persistent(OilContent.CODEC).networkSynchronized(OilContent.STREAM_CODEC).cacheEncoding().build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<AppliedOilContent>> APPLIED_OIL = ITEM_DATA_COMPONENTS.register(VampirismDataComponents.Keys.APPLIED_OIL.getPath(), () -> DataComponentType.<AppliedOilContent>builder().persistent(AppliedOilContent.CODEC).networkSynchronized(AppliedOilContent.STREAM_CODEC).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<IVampireBook>> VAMPIRE_BOOK = ITEM_DATA_COMPONENTS.register(VampirismDataComponents.Keys.VAMPIRE_BOOK.getPath(), () -> DataComponentType.<IVampireBook>builder().persistent(VampireBook.CODEC).networkSynchronized(VampireBook.STREAM_CODEC).cacheEncoding().build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SimpleFluidContent>> BLOOD_CONTAINER = ITEM_DATA_COMPONENTS.registerComponentType(VampirismDataComponents.Keys.BLOOD_CONTAINER.getPath(), builder -> builder.persistent(SimpleFluidContent.CODEC).networkSynchronized(SimpleFluidContent.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> DO_NOT_NAME = ITEM_DATA_COMPONENTS.registerComponentType(VampirismDataComponents.Keys.DO_NOT_NAME.getPath(), builder -> builder.persistent(MapCodec.unitCodec(Unit.INSTANCE)).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SwordTraining>> VAMPIRE_SWORD = ITEM_DATA_COMPONENTS.registerComponentType(VampirismDataComponents.Keys.VAMPIRE_SWORD.getPath(), builder -> builder.persistent(SwordTraining.CODEC).networkSynchronized(SwordTraining.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BloodCharged>> BLOOD_CHARGED = ITEM_DATA_COMPONENTS.registerComponentType(VampirismDataComponents.Keys.BLOOD_CHARGED.getPath(), builder -> builder.persistent(BloodCharged.CODEC).networkSynchronized(BloodCharged.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> TRAINING_CACHE = ITEM_DATA_COMPONENTS.registerComponentType(VampirismDataComponents.Keys.TRAINING_CACHE.getPath(), builder -> builder.persistent(Codec.FLOAT).networkSynchronized(ByteBufCodecs.FLOAT));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SelectedAmmunition>> SELECTED_AMMUNITION = ITEM_DATA_COMPONENTS.registerComponentType(VampirismDataComponents.Keys.SELECTED_AMMUNITION.getPath(), builder -> builder.persistent(SelectedAmmunition.CODEC).networkSynchronized(SelectedAmmunition.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BottleBlood>> BOTTLE_BLOOD = ITEM_DATA_COMPONENTS.registerComponentType(VampirismDataComponents.Keys.BOTTLE_BLOOD.getPath(), builder -> builder.persistent(BottleBlood.CODEC).networkSynchronized(BottleBlood.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> CROSSBOW_FRUGALITY_TRIGGERED = ITEM_DATA_COMPONENTS.registerComponentType("crossbow_frugality_triggered", builder -> builder.persistent(MapCodec.unitCodec(Unit.INSTANCE)).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> DROP_VAMPIRE_SOUL = ITEM_DATA_COMPONENTS.registerComponentType(VampirismDataComponents.Keys.DROP_VAMPIRE_SOUL.getPath(), builder -> builder.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PureLevel>> PURE_LEVEL = ITEM_DATA_COMPONENTS.registerComponentType(VampirismDataComponents.Keys.PURE_LEVEL.getPath(), builder -> builder.persistent(PureLevel.CODEC).networkSynchronized(PureLevel.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<QuarrelPouchContents>> QUARREL_POUCH_CONTENTS = ITEM_DATA_COMPONENTS.registerComponentType(VampirismDataComponents.Keys.QUARREL_POUCH_CONTENTS.getPath(), builder -> builder.persistent(QuarrelPouchContents.CODEC).networkSynchronized(QuarrelPouchContents.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> ACTIVE = ITEM_DATA_COMPONENTS.registerComponentType(VampirismDataComponents.Keys.ACTIVE.getPath(), builder -> builder.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CompoundTag>> HELD_ENTITY = ITEM_DATA_COMPONENTS.registerComponentType(VampirismDataComponents.Keys.HELD_ENTITY.getPath(), builder -> builder.persistent(CompoundTag.CODEC).networkSynchronized(ByteBufCodecs.COMPOUND_TAG));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<RitualKnifeType>> RITUAL_KNIFE_TYPE = ITEM_DATA_COMPONENTS.registerComponentType(VampirismDataComponents.Keys.RITUAL_KNIFE_TYPE.getPath(), builder -> builder.persistent(RitualKnifeType.CODEC).networkSynchronized(RitualKnifeType.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemStackTemplate>> CONTAINED_PROJECTILES = ITEM_DATA_COMPONENTS.registerComponentType(VampirismDataComponents.Keys.CONTAINED_PROJECTILES.getPath(), builder -> builder.persistent(ItemStackTemplate.CODEC).networkSynchronized(ItemStackTemplate.STREAM_CODEC).cacheEncoding());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<EnchantmentOverride>> ENCHANTMENT_OVERRIDE = ITEM_DATA_COMPONENTS.registerComponentType(VampirismDataComponents.Keys.ENCHANTMENT_OVERRIDE.getPath(), builder -> builder.persistent(EnchantmentOverride.CODEC).networkSynchronized(EnchantmentOverride.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemStackTemplate>> SHATTERED_ARMOR = ITEM_DATA_COMPONENTS.registerComponentType(VampirismDataComponents.Keys.SHATTERED_ARMOR.getPath(), builder -> builder.persistent(ItemStackTemplate.CODEC).networkSynchronized(ItemStackTemplate.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<HeritageResearch>> HERITAGE_RESEARCH = ITEM_DATA_COMPONENTS.registerComponentType(VampirismDataComponents.Keys.HERITAGE_RESEARCH.getPath(), builder -> builder.persistent(HeritageResearch.CODEC).networkSynchronized(HeritageResearch.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> HUNTER_CAMOUFLAGE = ITEM_DATA_COMPONENTS.registerComponentType("hunter_camouflage", builder -> builder.networkSynchronized(ByteBufCodecs.FLOAT).persistent(Codec.FLOAT));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Double>> HUNTER_SIXTH_SENSE = ITEM_DATA_COMPONENTS.registerComponentType("hunter_sixth_sense", builder -> builder.networkSynchronized(ByteBufCodecs.DOUBLE).persistent(Codec.DOUBLE));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<IItemWithTier.Tier>> HUNTER_COAT_TIER = ITEM_DATA_COMPONENTS.registerComponentType("hunter_full_hunter_coat", builder -> builder.networkSynchronized(IItemWithTier.Tier.STREAM_CODEC).persistent(IItemWithTier.Tier.CODEC));

    public static final DeferredHolder<DataComponentPredicate.Type<?>, DataComponentPredicate.Type<VampireBookPredicate>> VAMPIRE_BOOK_PREDICATE = ITEM_DATA_COMPONENTS_PREDICATES.register("vampire_book", () -> new DataComponentPredicate.ConcreteType<>(VampireBookPredicate.CODEC));

    static void register(IEventBus eventBus) {
        ITEM_DATA_COMPONENTS.register(eventBus);
        ITEM_DATA_COMPONENTS_PREDICATES.register(eventBus);
    }
}
