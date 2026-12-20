package de.teamlapen.vampirism.data;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismDataMaps;
import de.teamlapen.vampirism.api.datamaps.IFluidBloodConversion;
import de.teamlapen.vampirism.api.datamaps.IItemBlood;
import de.teamlapen.vampirism.api.general.IBloodConversionRegistry;
import de.teamlapen.vampirism.api.world.items.components.IBottleBlood;
import de.teamlapen.vampirism.common.core.ModDataComponents;
import de.teamlapen.vampirism.common.core.ModDataMaps;
import de.teamlapen.vampirism.common.core.ModFluids;
import de.teamlapen.vampirism.common.datamaps.FluidBloodConversion;
import de.teamlapen.vampirism.common.datamaps.ItemBlood;
import de.teamlapen.vampirism.common.tags.ModFluidTags;
import de.teamlapen.vampirism.common.world.items.component.BottleBlood;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

public class BloodConversionRegistry implements IBloodConversionRegistry {

    private final IItemBlood EMPTY = new ItemBlood(0);
    private final Map<Item, IItemBlood> CALCULATED = new HashMap<>();

    @Override
    public boolean canBeConverted(@NotNull ItemStack stack) {
        return getItemBlood(stack).blood() > 0;
    }

    @Override
    public boolean canBeConverted(@NotNull ItemResource resource) {
        return getItemBlood(resource.toStack()).blood() > 0;
    }

    @Override
    public @NotNull IItemBlood getItemBlood(@NotNull ItemStack stack) {
        BottleBlood bottleBlood = stack.get(ModDataComponents.BOTTLE_BLOOD);
        if (bottleBlood != null) {
            return new ItemBlood(bottleBlood.blood() * IBottleBlood.MULTIPLIER);
        }
        IItemBlood data = stack.typeHolder().getData(ModDataMaps.ITEM_BLOOD_MAP);
        if (data == null) {
            data = CALCULATED.get(stack.getItem());
        }
        if (data == null) {
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (food != null && stack.is(ItemTags.MEAT) && !id(stack.getItem()).getPath().contains("cooked")) {
                data = new ItemBlood(food.nutrition() * 10);
            } else {
                data = EMPTY;
            }
            CALCULATED.put(stack.getItem(), data);
        }
        return data;
    }

    private float getBloodValue(@NotNull FluidStack fluid) {
        return getFluidConversion(fluid.getFluid()).conversionRate();
    }

    @Override
    public @NotNull IFluidBloodConversion getFluidConversion(@NotNull Fluid fluid) {
        var conversion = BuiltInRegistries.FLUID.wrapAsHolder(fluid).getData(ModDataMaps.FLUID_BLOOD_CONVERSION_MAP);
        if (conversion != null) {
            return conversion;
        }
        return FluidBloodConversion.NONE;
    }

    @Override
    public boolean hasConversion(@NotNull Fluid fluid) {
        return getFluidConversion(fluid).conversionRate() != 0;
    }

    @Override
    public @NotNull FluidStack getBloodFromFluid(@NotNull FluidStack fluid) {
        if (fluid.getFluid().isSame(ModFluids.BLOOD.get())) {
            return fluid;
        }
        return new FluidStack(ModFluids.BLOOD.get(), (int) (getBloodValue(fluid) * fluid.getAmount()));
    }

    private static @NotNull Identifier id(Item item) {
        return BuiltInRegistries.ITEM.getKey(item);
    }

    private static @NotNull Identifier id(Fluid block) {
        return BuiltInRegistries.FLUID.getKey(block);
    }

    public void reload() {
        CALCULATED.clear();
    }
}
