package de.teamlapen.vampirism.common.integration.jei;

import de.teamlapen.faction.api.factions.tasks.Task;
import de.teamlapen.faction.common.factions.tasks.TaskUtil;
import de.teamlapen.vampirism.REFERENCE;
import de.teamlapen.vampirism.VampirismMod;
import de.teamlapen.vampirism.api.VampirismApi;
import de.teamlapen.vampirism.api.util.VIdentifier;
import de.teamlapen.vampirism.common.integration.jei.subtypes.RitualKnifeInterpreter;
import de.teamlapen.vampirism.common.integration.jei.subtypes.SerumInjectionSubtypeInterpreter;
import de.teamlapen.vampirism.common.world.items.recipes.IWeaponTableRecipe;
import de.teamlapen.vampirism.client.gui.screens.*;
import de.teamlapen.vampirism.client.gui.screens.diffuser.FogDiffuserScreen;
import de.teamlapen.vampirism.client.gui.screens.diffuser.GarlicDiffuserScreen;
import de.teamlapen.vampirism.common.core.*;
import de.teamlapen.vampirism.common.integration.jei.categories.*;
import de.teamlapen.vampirism.common.integration.jei.recipes.*;
import de.teamlapen.vampirism.common.integration.jei.recipes.maker.*;
import de.teamlapen.vampirism.common.integration.jei.subtypes.BloodContainerInterpreter;
import de.teamlapen.vampirism.common.world.inventory.AlchemicalCauldronMenu;
import de.teamlapen.vampirism.common.world.inventory.WeaponTableMenu;
import de.teamlapen.vampirism.common.world.items.recipes.AlchemicalCauldronRecipe;
import de.teamlapen.vampirism.common.world.items.recipes.AlchemyTableRecipe;
import de.teamlapen.vampirism.common.world.items.recipes.InfuserRecipe;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.*;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.registries.DeferredHolder;


@JeiPlugin
public class VampirismJEIPlugin implements IModPlugin {
    public static final IRecipeType<RecipeHolder<IWeaponTableRecipe>> WEAPON_TABLE = createFromModded(ModRecipes.WEAPONTABLE_CRAFTING_TYPE);
    public static final IRecipeType<RecipeHolder<AlchemicalCauldronRecipe>> ALCHEMICAL_CAULDRON = createFromModded(ModRecipes.ALCHEMICAL_CAULDRON_TYPE);
    public static final IRecipeType<Task> TASK = IRecipeType.create("vampirism", "task", Task.class);
    public static final IRecipeType<BlessableRecipe> BLESSING = IRecipeType.create("vampirism", "blessing", BlessableRecipe.class);
    public static final IRecipeType<JEIPotionMix> DISTILLING = IRecipeType.create("vampirism", "distilling", JEIPotionMix.class);
    public static final IRecipeType<RecipeHolder<AlchemyTableRecipe>> ALCHEMY_TABLE = createFromModded(ModRecipes.ALCHEMICAL_TABLE_TYPE);
    public static final IRecipeType<GarlicDiffuserRecipe> GARLIC_DIFFUSER = IRecipeType.create(REFERENCE.MODID, "garlic_diffuser", GarlicDiffuserRecipe.class);
    public static final IRecipeType<FogDiffuserRecipe> FOG_DIFFUSER = IRecipeType.create(REFERENCE.MODID, "fog_diffuser", FogDiffuserRecipe.class);
    public static final IRecipeType<GrinderRecipe> GRINDER_RECIPE = IRecipeType.create(REFERENCE.MODID, "grinder", GrinderRecipe.class);
    public static final IRecipeType<BloodSieveRecipe> BLOOD_SIEVE_CONVERSION = IRecipeType.create(REFERENCE.MODID, "blood_sieve", BloodSieveRecipe.class);
    public static final IRecipeType<RecipeHolder<InfuserRecipe>> INFUSER = createFromModded(ModRecipes.INFUSER_TYPE);

    @Override
    public Identifier getPluginUid() {
        return VIdentifier.mod("vampirism");
    }

    public static <R extends Recipe<?>> IRecipeType<RecipeHolder<R>> createFromModded(DeferredHolder<net.minecraft.world.item.crafting.RecipeType<?>, net.minecraft.world.item.crafting.RecipeType<R>> vanillaRecipeType) {
        return IRecipeHolderType.create(vanillaRecipeType.getId());
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper helper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new AlchemicalCauldronRecipeCategory(helper),
                new WeaponTableRecipeCategory(helper),
                new TaskRecipeCategory(helper),
                new VaporStillRecipeCategory(helper),
                new AlchemyTableRecipeCategory(helper),
                new BlessingRecipeCategory(helper),
                new GarlicDiffuserRecipeCategory(helper),
                new FogDiffuserRecipeCategory(helper),
                new GrinderRecipeCategory(helper),
                new BloodSieveRecipeCategory(helper),
                new InfuserRecipeCategory(helper));
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(AlchemicalCauldronScreen.class, 80, 34, 20, 15, ALCHEMICAL_CAULDRON);
        registration.addRecipeClickArea(WeaponTableScreen.class, 114, 46, 20, 15, WEAPON_TABLE);
        registration.addRecipeClickArea(VaporStillScreen.class, 102, 16, 9, 29, DISTILLING, RecipeTypes.BREWING);
        registration.addRecipeClickArea(AlchemyTableScreen.class, 73, 57, 28, 8, ALCHEMY_TABLE);
        registration.addRecipeClickArea(AlchemyTableScreen.class, 104, 36, 32, 32, ALCHEMY_TABLE);
        registration.addRecipeClickArea(GarlicDiffuserScreen.class, 45, 55, 14, 14, GARLIC_DIFFUSER);
        registration.addRecipeClickArea(FogDiffuserScreen.class, 45, 55, 14, 14, FOG_DIFFUSER);
        registration.addRecipeClickArea(BloodGrinderScreen.class, 80, 55, 16, 16, GRINDER_RECIPE);
        registration.addRecipeClickArea(InfuserScreen.class, 117, 41, 24, 16, INFUSER);
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(AlchemicalCauldronMenu.class, ModMenus.ALCHEMICAL_CAULDRON.get(), ALCHEMICAL_CAULDRON, 0, 2, 4, 36);
        registration.addRecipeTransferHandler(AlchemicalCauldronMenu.class, ModMenus.ALCHEMICAL_CAULDRON.get(), RecipeTypes.BLASTING, 3, 1, 4, 36);
        registration.addRecipeTransferHandler(WeaponTableMenu.class, ModMenus.WEAPON_TABLE.get(), WEAPON_TABLE, 1, 16, 17, 36);
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerFromDataComponentTypes(ModItems.OIL_BOTTLE.get(), ModDataComponents.OIL.get());
        registration.registerFromDataComponentTypes(ModItems.BLOOD_BOTTLE.get(), ModDataComponents.BOTTLE_BLOOD.get());
        registration.registerFromDataComponentTypes(ModItems.CURSED_SPRUCE_WOOD.get(), ModDataComponents.ACTIVE.get());
        registration.registerFromDataComponentTypes(ModItems.CURSED_SPRUCE_LOG.get(), ModDataComponents.ACTIVE.get());
        registration.registerSubtypeInterpreter(ModItems.BLOOD_CONTAINER.get(), BloodContainerInterpreter.INSTANCE);
        registration.registerSubtypeInterpreter(ModItems.SERUM_INJECTION.get(), SerumInjectionSubtypeInterpreter.INSTANCE);
        registration.registerSubtypeInterpreter(ModItems.RITUAL_KNIFE.get(), RitualKnifeInterpreter.INSTANCE);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var recipes = VampirismMod.services().recipes().getRecipes();
        var level = Minecraft.getInstance().level;
        if (level == null) return;

        registration.addRecipes(ALCHEMICAL_CAULDRON, recipes.byType(ModRecipes.ALCHEMICAL_CAULDRON_TYPE.get()).stream().toList());
        registration.addRecipes(WEAPON_TABLE, recipes.byType(ModRecipes.WEAPONTABLE_CRAFTING_TYPE.get()).stream().toList());
        registration.addRecipes(TASK, TaskUtil.getItemRewardTasks(level.registryAccess()));
        registration.addRecipes(DISTILLING, JEIPotionMix.createFromMixes(VampirismApi.services().extendedBrewingRecipeRegistry().getPotionMixes()));
        registration.addRecipes(RecipeTypes.ANVIL, RepairRecipeMaker.getRecipes(registration.getVanillaRecipeFactory(), registration.getIngredientManager()));
        registration.addRecipes(ALCHEMY_TABLE, recipes.byType(ModRecipes.ALCHEMICAL_TABLE_TYPE.get()).stream().toList());
        registration.addRecipes(RecipeTypes.CRAFTING, SpecialRecipeMaker.getAllCraftingRecipes());
        registration.addRecipes(BLESSING, BlessableRecipeMaker.getRecipes(registration.getIngredientManager()));
        registration.addRecipes(GARLIC_DIFFUSER, GarlicDiffuserRecipeMaker.getRecipes(registration.getIngredientManager()));
        registration.addRecipes(FOG_DIFFUSER, FogDiffuserRecipeMaker.getRecipes(registration.getIngredientManager()));
        registration.addRecipes(GRINDER_RECIPE, GrinderRecipeMaker.getRecipes(registration.getIngredientManager()));
        registration.addRecipes(BLOOD_SIEVE_CONVERSION, BloodSieveRecipeMaker.getRecipes(registration.getIngredientManager()));
        registration.addRecipes(INFUSER, recipes.byType(ModRecipes.INFUSER_TYPE.get()).stream().toList());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(DISTILLING, ModBlocks.VAPOR_STILL);
        registration.addCraftingStation(RecipeTypes.BREWING, ModBlocks.VAPOR_STILL);
        registration.addCraftingStation(GRINDER_RECIPE, ModBlocks.BLOOD_GRINDER);
        registration.addCraftingStation(BLOOD_SIEVE_CONVERSION, ModBlocks.BLOOD_SIEVE);
        registration.addCraftingStation(INFUSER, ModBlocks.INFUSER);
        registration.addCraftingStation(WEAPON_TABLE, ModBlocks.WEAPON_TABLE);
        registration.addCraftingStation(ALCHEMICAL_CAULDRON, ModBlocks.ALCHEMICAL_CAULDRON);
        registration.addCraftingStation(ALCHEMY_TABLE, ModBlocks.ALCHEMY_TABLE);
        registration.addCraftingStation(BLESSING, ModBlocks.ALTAR_CLEANSING);
        registration.addCraftingStation(FOG_DIFFUSER, ModBlocks.FOG_DIFFUSER);
        registration.addCraftingStation(GARLIC_DIFFUSER, ModBlocks.GARLIC_DIFFUSER_NORMAL, ModBlocks.GARLIC_DIFFUSER_STRONG, ModBlocks.GARLIC_DIFFUSER_LONG);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        runtime.getRecipeManager()
                .createRecipeLookup(RecipeTypes.BREWING)
                .get()
                .forEach(recipe -> PotionBrewingStepCounter.INSTANCE.addVanillaRecipe(
                        recipe.getPotionInputs(),
                        recipe.getPotionOutput()
                ));
    }
}
