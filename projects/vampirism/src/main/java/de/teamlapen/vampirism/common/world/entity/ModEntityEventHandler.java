package de.teamlapen.vampirism.common.world.entity;

import de.teamlapen.faction.common.factions.minions.MinionEntity;
import de.teamlapen.faction.common.util.TotemHelper;
import de.teamlapen.faction.common.world.blockentity.TotemBlockEntity;
import de.teamlapen.vampirism.api.VEnums;
import de.teamlapen.library.api.difficulty.Difficulty;
import de.teamlapen.library.api.difficulty.IAdjustableLevel;
import de.teamlapen.vampirism.api.world.entity.IExtendedCreatureVampirism;
import de.teamlapen.vampirism.api.world.entity.convertible.IConvertedCreature;
import de.teamlapen.vampirism.common.world.entity.converted.CurableConvertedCreature;
import de.teamlapen.vampirism.api.world.items.oil.IWeaponOil;
import de.teamlapen.vampirism.common.config.ModConfig;
import de.teamlapen.vampirism.common.core.*;
import de.teamlapen.vampirism.common.tags.ModBlockTags;
import de.teamlapen.vampirism.common.tags.ModDamageTypeTags;
import de.teamlapen.library.common.difficulty.DifficultyCalculator;
import de.teamlapen.vampirism.common.util.Helper;
import de.teamlapen.vampirism.common.util.OilUtils;
import de.teamlapen.vampirism.common.world.entity.ai.goals.AvoidBlockGoal;
import de.teamlapen.vampirism.common.world.entity.ai.goals.GolemTargetNonVillageFactionGoal;
import de.teamlapen.vampirism.common.world.entity.player.hunter.HunterPlayer;
import de.teamlapen.vampirism.common.world.entity.player.hunter.skills.HunterSkills;
import de.teamlapen.vampirism.common.world.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.common.world.items.HunterAxeItem;
import de.teamlapen.vampirism.common.world.items.VampireSwordItem;
import de.teamlapen.vampirism.common.world.items.crossbow.HunterCrossbowItem;
import de.teamlapen.vampirism.common.world.items.oil.EvasionOil;
import de.teamlapen.vampirism.data.ModDataPacks;
import de.teamlapen.vampirism.misc.extension.INearestTargetGoal;
import de.teamlapen.vampirism.misc.mixin.accessor.NearestAttackableTargetGoalAccessor;
import it.unimi.dsi.fastutil.objects.Object2BooleanArrayMap;
import it.unimi.dsi.fastutil.objects.Object2BooleanMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Arrays;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Event handler for all entity related events
 */
public class ModEntityEventHandler {

    private final static Logger LOGGER = LogManager.getLogger(ModEntityEventHandler.class);
    private static final Object2BooleanMap<String> entityAIReplacementWarnMap = new Object2BooleanArrayMap<>();

    public static <T extends Mob, S extends LivingEntity, Q extends NearestAttackableTargetGoal<S>> void makeVampireFriendly(String name, T e, Class<Q> targetClass, Class<S> targetEntityClass, int attackPriority, Predicate<EntityType<? extends T>> typeCheck) {
        Goal target = null;
        for (WrappedGoal t : e.targetSelector.getAvailableGoals()) {
            Goal g = t.getGoal();
            if (targetClass.equals(g.getClass()) && t.getPriority() == attackPriority && targetEntityClass.equals(((NearestAttackableTargetGoalAccessor<?>) g).getTargetType())) {
                target = g;
                break;
            }
        }
        if (target != null) {
            @SuppressWarnings("unchecked")
            EntityType<? extends T> type = (EntityType<? extends T>) e.getType();
            if (typeCheck.test(type)) {
                ((INearestTargetGoal) target).vampirism$ignoreVampires(e);
            }
        } else {
            if (entityAIReplacementWarnMap.getOrDefault(name, true)) {
                LOGGER.warn("Could not modify {} attack target task for {}", name, e.getType().getDescription());
                entityAIReplacementWarnMap.put(name, false);
            }

        }
    }

    private boolean warnAboutGolem = true;

    /**
     * Breeding with at least one vampire parent produces a vampire child
     */
    @SubscribeEvent
    public void onBabySpawn(BabyEntitySpawnEvent event) {
        if (event.getParentA() instanceof IConvertedCreature<?> || event.getParentB() instanceof IConvertedCreature<?>) {
            AgeableMob child = event.getChild();
            if (child != null && !child.level().isClientSide()) {
                event.setChild(CurableConvertedCreature.convertOffspring(child));
            }
        }
    }

    @SubscribeEvent
    public void onFinalizeSpawn(FinalizeSpawnEvent event) {
        BlockPos pos = new BlockPos((int) (event.getX() - 0.6f), (int) event.getY(), (int) (event.getZ() - 0.6f)).below();
        if (!event.getLevel().hasChunkAt(pos)) return;
        BlockState blockState = event.getLevel().getBlockState(pos);

        if (blockState.is(ModBlockTags.NO_SPAWN) || (blockState.is(ModBlockTags.VAMPIRE_SPAWN) && event.getEntity().getClassification(false) != VEnums.VAMPIRE_CATEGORY.getValue())) {
            if (!event.getEntity().isAddedToLevel()) { //Entity may already be added to the level which would lead to UnsupportedOperationException
                event.setSpawnCancelled(true);
            }
        }
    }

    @SubscribeEvent
    public void onEntityEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getSlot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR && event.getEntity() instanceof Player player) {
            VampirePlayer.get(player).requestNaturalArmorUpdate();
        }
    }

    @SubscribeEvent
    public void onEntityJoinWorld(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide()) {
            if (event.getEntity() instanceof IAdjustableLevel entity) {
                int l2 = entity.getEntityLevel();
                if (entity.getEntityLevel() == -1) {
                    Difficulty d = DifficultyCalculator.findDifficultyForPos(event.getLevel(), event.getEntity().blockPosition(), 30);
                    int l = entity.suggestEntityLevel(d);
                    if (l > entity.getMaxEntityLevel()) {
                        l = entity.getMaxEntityLevel();
                    } else if (l < 0) {
                        event.setCanceled(true);
                    }
                    entity.setEntityLevel(l);
                    if (entity instanceof PathfinderMob) {
                        ((PathfinderMob) entity).setHealth(((PathfinderMob) entity).getMaxHealth());
                    }
                }
            }

            if (event.getEntity() instanceof Creeper creeper) {
                creeper.goalSelector.addGoal(3, new AvoidBlockGoal(creeper, ModVillage.CREEPER_REPELLENT, 6, 1.0));
            }


            //------------------------------------------
            //  Individual entity class changes below. Will return once processed

            //Creeper AI changes for AvoidedByCreepers Skill
            if (ModConfig.balance().creeperIgnoreVampire.get()) {
                if (event.getEntity() instanceof Creeper) {
                    ((Creeper) event.getEntity()).goalSelector.addGoal(3, new AvoidEntityGoal<>((Creeper) event.getEntity(), Player.class, 20, 1.1, 1.3, (target) -> Helper.appearsAsVampire(target, event.getEntity())));
                    //noinspection unchecked
                    makeVampireFriendly("creeper", (Creeper) event.getEntity(), NearestAttackableTargetGoal.class, Player.class, 1, type -> type == EntityType.CREEPER);

                    return;
                }
            }

            //Zombie AI changes
            if (ModConfig.balance().zombieIgnoreVampire.get()) {
                if (event.getEntity() instanceof Zombie) {
                    //noinspection unchecked
                    makeVampireFriendly("zombie", (Zombie) event.getEntity(), NearestAttackableTargetGoal.class, Player.class, 2, type -> type == EntityType.ZOMBIE || type == EntityType.HUSK || type == EntityType.ZOMBIE_VILLAGER || type == EntityType.DROWNED);
                    //Also replace attack villager task for entities that have it
                    //noinspection unchecked
                    makeVampireFriendly("villager zombie", (Zombie) event.getEntity(), NearestAttackableTargetGoal.class, AbstractVillager.class, 3, type -> type == EntityType.ZOMBIE || type == EntityType.HUSK || type == EntityType.ZOMBIE_VILLAGER || type == EntityType.DROWNED);
                    return;
                }
            }

            if (ModConfig.balance().skeletonIgnoreVampire.get()) {
                if (event.getEntity() instanceof AbstractSkeleton skeleton) {
                    //noinspection unchecked
                    makeVampireFriendly("skeleton", skeleton, NearestAttackableTargetGoal.class, Player.class, 2, type -> type == EntityType.SKELETON || type == EntityType.STRAY || type == EntityType.BOGGED || type == EntityType.WITHER_SKELETON || type == EntityType.PARCHED);
                }
            }

            if (event.getEntity() instanceof IronGolem) {
                ((IronGolem) event.getEntity()).targetSelector.addGoal(4, new GolemTargetNonVillageFactionGoal((IronGolem) event.getEntity()));

                Goal mobTarget = null;

                for (WrappedGoal t : ((IronGolem) event.getEntity()).targetSelector.getAvailableGoals()) {
                    if (t.getGoal() instanceof NearestAttackableTargetGoal && t.getPriority() == 3 && Mob.class.equals(((NearestAttackableTargetGoalAccessor<?>) t.getGoal()).getTargetType())) {
                        mobTarget = t.getGoal();
                        break;
                    }
                }
                if (mobTarget != null) {
                    ((INearestTargetGoal) mobTarget).vampirism$ignoreFactionEntities();
                } else {
                    if (warnAboutGolem) {
                        LOGGER.warn("Could not replace villager iron golem target task");
                        warnAboutGolem = false;
                    }
                }
                return;
            }

            if (event.getEntity() instanceof Villager) {
                Optional<TotemBlockEntity> tile = TotemHelper.getTotemNearPos(((ServerLevel) event.getLevel()), event.getEntity().blockPosition(), true);
                if (tile.filter(t -> ModFactions.HUNTER.match(t.getControllingFaction())).isPresent()) {
                    ExtendedCreature.getSafe(event.getEntity()).ifPresent(e -> e.setPoisonousBlood(ExtendedCreature.POISONOUS_BLOOD_DOSE_DURATION));
                }
                //noinspection UnnecessaryReturnStatement
                return;
            }
        }
    }

    @SubscribeEvent
    public void checkUndeadVampireEffect(MobEffectEvent.Applicable event) {
        if (event.getEffectSource() instanceof Player player && ModDataPacks.isEnabled(ModDataPacks.UNDEAD_VAMPIRES) && Helper.isVampire(player) && (event.getEffectInstance().is(MobEffects.REGENERATION) || event.getEffectInstance().is(MobEffects.POISON))) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    @SubscribeEvent
    public void onEntityVisibilityCheck(LivingEvent.LivingVisibilityEvent event) {
        if (event.getEntity() instanceof Player player) {
            HunterPlayer hunter = HunterPlayer.get(player);
            if (hunter.isDisguised()) {
                event.modifyVisibility((hunter.get(ModDataComponents.HUNTER_COAT_TIER) != null ? 0.5 : 1) * ModConfig.balance().haCamouflageVisibilityMod.get());
            }
        }
    }

    @SubscribeEvent
    public void onItemUseFinish(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof MinionEntity) {
            if (event.getItem().getItem() instanceof PotionItem) {
                ItemStack stack = event.getResultStack();
                stack.shrink(1);
                if (stack.isEmpty()) {
                    event.setResultStack(new ItemStack(Items.GLASS_BOTTLE));
                    return;
                }
                ((MinionEntity) event.getEntity()).getInventory().ifPresent(inv -> inv.addItemStack(new ItemStack(Items.GLASS_BOTTLE)));
            }
        }
    }

    @SubscribeEvent
    public void onItemStartUsing(LivingEntityUseItemEvent.Start event) {
        if (event.getItem().getItem() instanceof HunterCrossbowItem crossbowItem) {
            event.setDuration(crossbowItem.getCombinedUseDuration(event.getItem(), event.getEntity(), event.getEntity().getUsedItemHand()));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onLivingEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getTo().getItem() instanceof VampireSwordItem) {
            ((VampireSwordItem) event.getTo().getItem()).updateTrainedCached(event.getTo(), event.getEntity());
        }
    }

    @SubscribeEvent
    public void onLivingUpdate(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof PathfinderMob) {
            ExtendedCreature.getSafe(event.getEntity()).ifPresent(IExtendedCreatureVampirism::tick);

        }
    }

    @SubscribeEvent
    public void onStartAttackHit(AttackEntityEvent event) {
        if (!Helper.isHunter(event.getEntity()) && OilUtils.getAppliedOil(event.getEntity().getMainHandItem()).isPresent()) {
            event.setCanceled(true);
            event.getEntity().sendOverlayMessage(Component.translatable("message.vampirism.restriction.oiled"));
        }
    }

    @SubscribeEvent
    public void onActuallyHurt(LivingDamageEvent.Pre event) {
        DamageContainer d = event.getContainer();
        if (d.getSource().is(DamageTypes.PLAYER_ATTACK) && d.getSource().getEntity() instanceof Player player) {
            ItemStack stack = player.getMainHandItem();
            OilUtils.getAppliedOil(stack).ifPresent(oil -> {
                if (oil instanceof IWeaponOil) {
                    d.setNewDamage(d.getNewDamage() + ((IWeaponOil) oil).onHit(stack, d.getNewDamage(), ((IWeaponOil) oil), event.getEntity(), player));
                    oil.reduceDuration(stack, oil, oil.getDurationReduction());
                }
            });
        }
    }

    @SubscribeEvent
    public void onLivingDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypes.PLAYER_ATTACK) && event.getSource().getEntity() instanceof Player player) {
            ItemStack stack = player.getMainHandItem();
            OilUtils.getAppliedOil(stack).ifPresent(oil -> {
                if (oil instanceof IWeaponOil) {
                    event.setAmount(event.getAmount() + ((IWeaponOil) oil).onDamage(stack, event.getAmount(), ((IWeaponOil) oil), event.getEntity(), player));
                }
            });
            if (Helper.isHunter(player) && Helper.isVampire(event.getEntity())) {
                Item item = stack.getItem();
                if (item instanceof HunterAxeItem && HunterPlayer.get(player).getSkillHandler().isSkillEnabled(HunterSkills.HOW_TO_ACTUALLY_USE_AXE)) {
                    event.getEntity().addEffect(new MobEffectInstance(ModEffects.BLEEDING, 20, 0, false, false, true));
                } else if (item == ModItems.STAKE.get() && HunterPlayer.get(player).getSkillHandler().isSkillEnabled(HunterSkills.HOW_TO_ACTUALLY_USE_STAKE)) {
                    event.getEntity().addEffect(new MobEffectInstance(ModEffects.BLEEDING, 40, 0, false, false, true));
                }
            }
        }
        if (event.getSource().is(ModDamageTypeTags.ENTITY_PHYSICAL) && !event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) {
            for (ItemStack armorStack : Arrays.stream(EquipmentSlot.values()).filter(x -> x.getType() == EquipmentSlot.Type.HUMANOID_ARMOR).map(x -> event.getEntity().getItemBySlot(x)).toList()) {
                if (OilUtils.getAppliedOil(armorStack).map(oil -> {
                    if (oil instanceof EvasionOil evasionOil && evasionOil.evasionChance() > Optional.ofNullable(event.getSource().getEntity()).map(entity -> entity.level().getRandom().nextFloat()).orElse(1f)) {
                        event.setAmount(0);
                        oil.reduceDuration(armorStack, oil, oil.getDurationReduction());
                        return true;
                    }
                    return false;
                }).orElse(false)) {
                    break;
                }
            }
        }
    }

    @SubscribeEvent
    public void onExposedDamage(LivingIncomingDamageEvent event) {
        MobEffectInstance exposed = event.getEntity().getEffect(ModEffects.EXPOSED);
        if (exposed != null) {
            float multiplier = 1.0f + (float) ModConfig.balance().efExposedPerLevelMultiplier.getAsDouble() * (exposed.getAmplifier() + 1);
            event.setAmount(event.getAmount() * multiplier);
        }
    }

    @SubscribeEvent
    public void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() != null && event.getEntity().hasEffect(ModEffects.DISORIENTATION)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onDisorientedDamage(LivingIncomingDamageEvent event) {
        if (!event.getSource().is(ModDamageTypeTags.KEEPS_DISORIENTATION) && event.getEntity().hasEffect(ModEffects.DISORIENTATION)) {
            event.getEntity().removeEffect(ModEffects.DISORIENTATION);
        }
    }
}
