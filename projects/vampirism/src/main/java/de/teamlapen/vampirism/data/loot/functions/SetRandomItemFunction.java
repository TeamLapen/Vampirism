package de.teamlapen.vampirism.data.loot.functions;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.List;

/**
 * Replaces the item of the stack with a random item from the given set (e.g. an item tag), keeping count and components.
 * Leaves the stack unchanged if the set is empty.
 */
public class SetRandomItemFunction extends LootItemConditionalFunction {

    public static final MapCodec<SetRandomItemFunction> CODEC = RecordCodecBuilder.mapCodec(inst ->
            commonFields(inst).and(
                    RegistryCodecs.homogeneousList(Registries.ITEM).fieldOf("items").forGetter(f -> f.items)
            ).apply(inst, SetRandomItemFunction::new));

    private final HolderSet<Item> items;

    private SetRandomItemFunction(List<LootItemCondition> conditions, HolderSet<Item> items) {
        super(conditions);
        this.items = items;
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        return this.items.getRandomElement(context.getRandom()).map(item -> stack.transmuteCopy(item.value())).orElse(stack);
    }

    public static LootItemConditionalFunction.Builder<?> randomItem(HolderSet<Item> items) {
        return simpleBuilder(conditions -> new SetRandomItemFunction(conditions, items));
    }

    @Override
    public MapCodec<? extends LootItemConditionalFunction> codec() {
        return CODEC;
    }
}
