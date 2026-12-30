package de.teamlapen.vampirism.common.world.entity.player;

import de.teamlapen.faction.api.event.PlayerFactionEvent;
import de.teamlapen.faction.api.factions.IFaction;
import de.teamlapen.faction.api.factions.IFactionHelper;
import de.teamlapen.faction.api.factions.actions.IActionHandler;
import de.teamlapen.faction.common.components.FactionRestriction;
import de.teamlapen.faction.common.components.FactionSlayer;
import de.teamlapen.faction.common.core.FactionDataComponents;
import de.teamlapen.faction.common.factions.FactionPlayerHandler;
import de.teamlapen.vampirism.api.world.items.IHunterCrossbow;
import de.teamlapen.vampirism.api.world.entity.player.vampire.IDraculaPlayer;
import de.teamlapen.vampirism.api.world.items.components.IBottleBlood;
import de.teamlapen.vampirism.common.config.BalanceConfig;
import de.teamlapen.vampirism.common.config.ModConfig;
import de.teamlapen.vampirism.common.core.*;
import de.teamlapen.vampirism.common.network.packets.client.ClientboundPlayEventPacket;
import de.teamlapen.vampirism.common.tags.ModItemTags;
import de.teamlapen.vampirism.common.util.Helper;
import de.teamlapen.vampirism.common.world.attachments.LevelFog;
import de.teamlapen.vampirism.common.world.attachments.LevelGarlic;
import de.teamlapen.vampirism.common.world.blocks.BloodContainerBlock;
import de.teamlapen.vampirism.common.world.blocks.CoffinBlock;
import de.teamlapen.vampirism.common.world.effects.VampirismPoisonMobEffect;
import de.teamlapen.vampirism.common.world.entity.QuarrelEntity;
import de.teamlapen.vampirism.common.world.entity.player.hunter.HunterPlayer;
import de.teamlapen.vampirism.common.world.entity.player.hunter.skills.HunterSkills;
import de.teamlapen.vampirism.common.world.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.common.world.entity.player.vampire.actions.BatFormAction;
import de.teamlapen.vampirism.common.features.heritage.HeritageLectern;
import de.teamlapen.vampirism.common.features.heritage.HeritageManager;
import de.teamlapen.vampirism.common.world.items.HunterCoatItem;
import de.teamlapen.vampirism.common.world.items.component.AppliedOilContent;
import de.teamlapen.vampirism.common.world.items.crossbow.HunterCrossbowItem;
import de.teamlapen.vampirism.common.world.potions.BasePotion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.TriState;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.common.util.ClockAdjustment;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.StreamSupport;

/**
 * Event handler for player related events
 */
public class ModPlayerEventHandler {

    @SubscribeEvent
    public void eyeHeight(EntityEvent.Size event) {
        //noinspection ConstantValue
        if (event.getEntity() instanceof Player && ((Player) event.getEntity()).getInventory() != null /*make sure we are not in the player's contructor*/ && (!(event.getEntity() instanceof ServerPlayer serverPlayer) || serverPlayer.connection != null)) {
            if (event.getEntity().isAlive() && event.getEntity().position().lengthSqr() != 0 && event.getEntity().getVehicle() == null) { //Do not attempt to get capability while entity is being initialized
                if (VampirePlayer.get((Player) event.getEntity()).getSkillProperties().bat) {
                    event.setNewSize(BatFormAction.BAT_SIZE);
                } else if (VampirePlayer.get((Player) event.getEntity()).getSkillProperties().isDBNO) {
                    event.setNewSize(EntityDimensions.fixed(0.6f, 0.95f).withEyeHeight(0.725f));
                }
            }
        }
    }

    @SubscribeEvent
    public void onTryMount(EntityMountEvent event) {
        if (event.getEntity() instanceof Player player && VampirePlayer.get(player).getSkillProperties().isCannotInteract()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onSanguinareRemoved(MobEffectEvent.Remove event) {
        if (event.getEffect().is(ModEffects.SANGUINARE) && event.getEntity() instanceof ServerPlayer player && !Helper.isVampire(player)) {
            HeritageManager.cancelPendingTransition(player);
        }
    }

    @SubscribeEvent
    public void onFactionLevelChanged(PlayerFactionEvent.FactionLevelChanged event) {
        boolean wasVampire = IFaction.is(event.getOldFaction(), ModFactions.VAMPIRE) && event.getOldLevel() > 0;
        boolean isVampire = IFaction.is(event.getCurrentFaction(), ModFactions.VAMPIRE) && event.getNewLevel() > 0;
        if (!wasVampire && isVampire && event.getPlayerHandler().asEntity() instanceof ServerPlayer player) {
            player.connection.send(new ClientboundPlayEventPacket(ClientboundPlayEventPacket.Event.SHOW_APPEARANCE_HINT));
        }
    }

    @SubscribeEvent
    public void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HeritageManager.updatePlayerName(player);
        }
    }

    @SubscribeEvent
    public void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        HeritageLectern.forget(event.getEntity());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (player.isAlive()) {
            if (VampirePlayer.get(player).getSkillProperties().hasForm()) {
                event.setCanceled(true);
            }
            HunterPlayer.get(player).breakDisguise();
            if (!FactionRestriction.canUse(player, player.getMainHandItem(), true)) {
                event.setCanceled(true);
            }
        }

    }

    @SubscribeEvent
    public void onBlockBreak(BreakBlockEvent event) {
        HunterPlayer.get(event.getPlayer()).breakDisguise();
    }

    @SubscribeEvent
    public void onBlockPlaced(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof Player player) || !event.getEntity().isAlive()) return;
        if (event.getPlacedBlock().isAir()) return; //If for some reason, cough Create cough, a block is removed (so air is placed) we don't want to prevent that.
        try {
            if (VampirePlayer.get(player).getSkillProperties().isCannotInteract()) {
                event.setCanceled(true);

                //Workaround for https://github.com/MinecraftForge/MinecraftForge/issues/7609 or https://github.com/TeamLapen/Vampirism/issues/1021
                //Chest drops content when restoring snapshot
                if (event.getPlacedBlock().hasBlockEntity()) {
                    BlockEntity t = event.getLevel().getBlockEntity(event.getPos());
                    if (t instanceof Container) {
                        ((Container) t).clearContent();
                    }
                }

                if (event.getEntity() instanceof ServerPlayer) { //For some reason this event is only run serverside. Therefore, we have to make sure the client is notified about the not-placed block.
                    MinecraftServer server = event.getEntity().level().getServer();
                    if (server != null) {
                        server.getPlayerList().sendAllPlayerInfo((ServerPlayer) event.getEntity()); //Would probably suffice to just sent a SHeldItemChangePacket
                    }
                }
            }
            HunterPlayer.get((Player) event.getEntity()).breakDisguise();
        } catch (Exception e) {
            // Added try catch to prevent any exception in case some other mod uses auto placers or so
        }
    }

    @SubscribeEvent
    public void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (VampirePlayer.get(event.getEntity()).getSkillProperties().isCannotInteract()) {
            event.setCanceled(true);
        } else if ((ModBlocks.GARLIC_DIFFUSER_NORMAL.get() == event.getState().getBlock() || ModBlocks.GARLIC_DIFFUSER_LONG.get() == event.getState().getBlock() || ModBlocks.GARLIC_DIFFUSER_STRONG.get() == event.getState().getBlock()) && VampirePlayer.get(event.getEntity()).getLevel() > 0) {
            event.setNewSpeed(event.getOriginalSpeed() * 0.1F);
        }
    }

    @SubscribeEvent
    public void onItemPickupPre(ItemEntityPickupEvent.Pre event) {
        if (VampirePlayer.get(event.getPlayer()).getSkillProperties().isDBNO) {
            event.setCanPickup(TriState.FALSE);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onItemRightClick(PlayerInteractEvent.RightClickItem event) {
        if (VampirePlayer.get(event.getEntity()).getSkillProperties().isCannotInteract()) {
            event.setCancellationResult(InteractionResult.SUCCESS_SERVER);
            event.setCanceled(true);
        }
        var oilContent = event.getItemStack().get(ModDataComponents.APPLIED_OIL);
        if (oilContent != null && !FactionRestriction.canUse(event.getEntity(), AppliedOilContent.HUNTER_RESTRICTION, false)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onItemUse(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof Player player) {
            if (VampirePlayer.get(player).getSkillProperties().isCannotInteract()) {
                event.setCanceled(true);
            }
            if (event.getItem().getItem() instanceof HunterCrossbowItem && HunterPlayer.get(player).getSkillHandler().isSkillEnabled(HunterSkills.CROSSBOW_TECHNIQUE)) {
                event.setDuration((int) (event.getDuration() * 0.5f));
            }
        }

    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onBlockRightClicked(PlayerInteractEvent.RightClickBlock event) {
        if (Helper.isVampire(event.getEntity()) && VampirePlayer.get(event.getEntity()).getSkillProperties().isCannotInteract()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onItemUse(LivingEntityUseItemEvent.Finish event) {
        if (!Helper.isHunter(event.getEntity())) {
            ItemStack stack = event.getItem();
            if (stack.getItem() == Items.POTION) {
                PotionContents contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
                if (contents.potion().map(s -> s.value() instanceof BasePotion.HunterPotion).orElse(false) && StreamSupport.stream(contents.getAllEffects().spliterator(), false).map(MobEffectInstance::getEffect).map(Holder::value).anyMatch(MobEffect::isBeneficial)) {
                    event.getEntity().addEffect(new MobEffectInstance(ModEffects.TOXICANT, Integer.MAX_VALUE, VampirismPoisonMobEffect.DEADLY_AMPLIFIER));
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onLivingAttack(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player) {
            if (event.getEntity().isAlive() && FactionPlayerHandler.get((Player) event.getEntity()).onEntityAttacked(event.getSource(), event.getAmount())) {
                event.setCanceled(true);
            }
        }
        if (event.getSource().getEntity() instanceof Player attacker) {
            HunterPlayer.get(attacker).breakDisguise();
            if (!attacker.level().isClientSide()) {
                VampirePlayer.get(attacker).getDisguise().onAttack(event.getEntity());
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onLivingDeathFirst(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (VampirePlayer.get(player).onDeadlyHit(event.getSource())) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public void onVampireKilledWithCrossbow(LivingDeathEvent event) {
        if (event.getSource().getDirectEntity() instanceof QuarrelEntity quarrel && quarrel.getOwner() instanceof ServerPlayer player && quarrel.getWeaponItem() != null && quarrel.getWeaponItem().getItem() instanceof IHunterCrossbow && Helper.isVampire(event.getEntity())) {
            player.awardStat(ModStats.VAMPIRE_KILLED_WITH_CROSSBOW.get());
        }
    }

    @SubscribeEvent
    public void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player) {
            event.setDistance(event.getDistance() - VampirePlayer.get(player).getSkillProperties().getJumpBoost());
        }
    }

    @SubscribeEvent
    public void isEntityInvulnerable(EntityInvulnerabilityCheckEvent event) {
        if (event.getEntity() instanceof Player player && VampirePlayer.get(player).getSkillProperties().mist && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setInvulnerable(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onLivingHurt(LivingDamageEvent.Pre event) {
        DamageContainer d = event.getContainer();
        if (!d.getSource().is(DamageTypeTags.WITCH_RESISTANT_TO) && !d.getSource().is(DamageTypeTags.BYPASSES_ARMOR) && event.getEntity() instanceof Player) {
            if (VampirePlayer.get((Player) event.getEntity()).getSkillProperties().bat) {
                d.setNewDamage(event.getContainer().getNewDamage() * 2);
            }
        }

        // reduce damage for vampires
        if (event.getEntity() instanceof Player player && Helper.isVampire(player)) {
            VampirePlayer vampire = VampirePlayer.get(player);
            float mod = (float) (0.2 * (float)vampire.getLevel()/ (float)vampire.getMaxLevel());
            d.setNewDamage(d.getNewDamage() * (1 - mod));
        }

        if (event.getEntity() instanceof Player player && Helper.isHunter(player)) {
            float swiftnessDodgeChance = (float) Arrays.stream(EquipmentSlot.values()).filter(EquipmentSlot::isArmor).map(player::getItemBySlot).filter(s -> s.is(ModItemTags.ARMOR_OF_SWIFTNESS)).mapToDouble(x -> 0.025d).sum();
            if (swiftnessDodgeChance == 0.1f) {
                swiftnessDodgeChance = 0.2f;
            }
            if (player.getRandom().nextFloat() < swiftnessDodgeChance) {
                event.setNewDamage(0);
                return;
            }
            if (event.getSource().getEntity() != null && !Helper.isHunter(event.getSource().getEntity())) {
                float coatReduction = (float) Arrays.stream(EquipmentSlot.values()).filter(EquipmentSlot::isArmor).map(player::getItemBySlot).filter(s -> s.is(ModItemTags.HUNTER_COAT)).mapToDouble(x -> 0.025d).sum();
                if (coatReduction == 0.1f) {
                    coatReduction = 0.2f;
                }
                event.setNewDamage(event.getNewDamage() * (1f - coatReduction));
            }
        }
    }

    @SubscribeEvent
    public void onLivingJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof Player player) {
            event.getEntity().setDeltaMovement(event.getEntity().getDeltaMovement().add(0.0D, (float) VampirePlayer.get(player).getSkillProperties().getJumpBoost() * 0.1F, 0.0D));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onPlayerInteract(PlayerInteractEvent.RightClickBlock event) {

        //To replace glas bottles with blood bottles if interacting with a blood container
        //Also used to force block interaction with blood container if sneaking
        //DoesSneakByPassUse on the blood bottle is not enough, since the item in the offhand can still block
        if (event.getLevel().getWorldBorder().isWithinBounds(event.getPos())) {
            ItemStack heldStack = event.getItemStack();
            if (!heldStack.isEmpty() && heldStack.getCount() == 1) {
                boolean glassBottle = Items.GLASS_BOTTLE.equals(heldStack.getItem());
                boolean bloodBottle = ModItems.BLOOD_BOTTLE.get() == heldStack.getItem();
                if (bloodBottle || (glassBottle && ModConfig.common().autoConvertGlassBottles.get())) {
                    Block block = event.getLevel().getBlockState(event.getPos()).getBlock();
                    BlockState state = event.getLevel().getBlockState(event.getPos());
                    boolean convert = false;
                    if (glassBottle && state.hasBlockEntity()) {
                        BlockEntity entity = event.getLevel().getBlockEntity(event.getPos());
                        if (entity != null) {
                            convert = Optional.ofNullable(event.getLevel().getCapability(Capabilities.Fluid.BLOCK, event.getPos(), state, entity, event.getFace())).map(fluidHandler -> {
                                // Only simulate the extraction (transaction is not committed). The actual transfer is done by the block interaction afterward
                                try (Transaction transaction = Transaction.openRoot()) {
                                    int drain = fluidHandler.extract(FluidResource.of(ModFluids.BLOOD.get()), 1000, transaction);
                                    return drain >= IBottleBlood.MULTIPLIER;
                                }
                            }).orElse(false);

                        }
                    }
                    if ((bloodBottle || convert) && block instanceof BloodContainerBlock) {
                        event.setUseBlock(TriState.TRUE);
                    }
                    if (convert) {
                        //Dangerous, but only solution I found so far
                        //Changes the held stack while {@link NetHandlerPlayServer#processRightClickBlock} is running which has a hard reference to the old stack
                        InteractionHand hand = heldStack.equals(event.getEntity().getMainHandItem()) ? InteractionHand.MAIN_HAND : (heldStack.equals(event.getEntity().getOffhandItem()) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
                        heldStack = new ItemStack(ModItems.BLOOD_BOTTLE.get());
                        event.getEntity().setItemInHand(hand, heldStack);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public void onPlayerLeftClickedBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getFace() == null) return;
        Level world = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = world.getBlockState(pos);

        if (state.getBlock() == ModBlocks.ALCHEMICAL_FIRE.get()) {
            BlockPos pos1 = event.getPos().relative(event.getFace());
            BlockState state1 = world.getBlockState(pos);
            world.levelEvent(null, 1009, pos, 0);
            world.removeBlock(pos, false);
            event.setCanceled(true);
        } else if ((ModBlocks.GARLIC_DIFFUSER_NORMAL.get() == state.getBlock() || ModBlocks.GARLIC_DIFFUSER_LONG.get() == state.getBlock() || ModBlocks.GARLIC_DIFFUSER_STRONG.get() == state.getBlock()) && Helper.isVampire(event.getEntity())) {
            event.getEntity().addEffect(new MobEffectInstance(ModEffects.GARLIC));
        }
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        Level level = event.getEntity().level();

        if (!level.isClientSide() && event.getEntity() instanceof ServerPlayer serverPlayer) {
            ModAdvancements.TRIGGER_MAP_FOUND.get().trigger(serverPlayer, serverPlayer.getInventory());
        }
    }

    public static final Player.BedSleepingProblem COFFIN_TOO_FAR_AWAY = new Player.BedSleepingProblem(Component.translatable("message.vampirism.coffin.too_far_away"));
    public static final Player.BedSleepingProblem COFFIN_OBSTRUCTED = new Player.BedSleepingProblem(Component.translatable("message.vampirism.coffin.obstructed"));
    public static final Player.BedSleepingProblem COFFIN_DAY_ONLY = new Player.BedSleepingProblem(Component.translatable("message.vampirism.coffin.day_only"));

    @Nullable
    public Player.BedSleepingProblem checkVampireCanSleep(ServerPlayer player, BlockPos pos) {
        if (!player.level().getBlockState(pos).hasProperty(HorizontalDirectionalBlock.FACING)) {
            return null;
        } else {
            Direction direction = player.level().getBlockState(pos).getValue(HorizontalDirectionalBlock.FACING);
            if (!player.isSleeping() && player.isAlive()) {
                BedRule rule = player.level().environmentAttributes().getValue(EnvironmentAttributes.BED_RULE, pos);
                boolean canSleep = (rule.canSleep() == BedRule.Rule.WHEN_DARK) != rule.canSleep(player.level());
                boolean canSetSpawn = rule.canSetSpawn(player.level());
                if (!canSetSpawn && !canSleep) {
                    return convertProblem(rule.asProblem());
                } else if (!player.bedInRange(pos, direction)) {
                    return COFFIN_TOO_FAR_AWAY;
                } else if (player.bedBlocked(pos, direction)) {
                    return COFFIN_OBSTRUCTED;
                } else {
                    if (canSetSpawn) {
                        player.setRespawnPosition(new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(player.level().dimension(), pos, player.getYRot(), player.getXRot()), false), true);
                    }

                    if (!canSleep) {
                        return convertProblem(rule.asProblem());
                    } else {
                        if (!player.isCreative()) {
                            BalanceConfig config = ModConfig.balance();
                            boolean zombie = config.zombieIgnoreVampire.get();
                            boolean skeleton = config.skeletonIgnoreVampire.get();
                            boolean creeper = config.creeperIgnoreVampire.get();
                            Vec3 bedCenter = Vec3.atBottomCenterOf(pos);
                            List<Monster> monsters = player.level().getEntitiesOfClass(Monster.class, new AABB(bedCenter.x() - (double)8.0F, bedCenter.y() - (double)5.0F, bedCenter.z() - (double)8.0F, bedCenter.x() + (double)8.0F, bedCenter.y() + (double)5.0F, bedCenter.z() + (double)8.0F), (monster) -> {
                                return monster.isPreventingPlayerRest(player.level(), player)
                                        && (!(monster instanceof Zombie) || !zombie)
                                        && (!(monster instanceof AbstractSkeleton) || !skeleton)
                                        && (!(monster instanceof Creeper) || !creeper);
                            });
                            if (!monsters.isEmpty()) {
                                return Player.BedSleepingProblem.NOT_SAFE;
                            }
                        }
                        return null;
                    }
                }
            } else {
                return Player.BedSleepingProblem.OTHER_PROBLEM;
            }
        }
    }

    private static Player.BedSleepingProblem convertProblem(Player.BedSleepingProblem problem) {
        if (problem.message() != null && problem.message().getContents() instanceof TranslatableContents s && s.getKey().equals("block.minecraft.bed.no_sleep")) {
            problem = COFFIN_DAY_ONLY;
        }
        return problem;
    }

    @SubscribeEvent
    public void sleepTimeCheck(CanPlayerSleepEvent event) {
        if (Helper.isVampire(event.getEntity()) && event.getState().getBlock() instanceof CoffinBlock) {
            event.setProblem(checkVampireCanSleep(event.getEntity(), event.getPos()));
        }
    }

    @SubscribeEvent
    public void canContinueToSleep(CanContinueSleepingEvent event) {
        getCoffinBedRule(event.getEntity()).ifPresent(rule -> event.setContinueSleeping(isDaySleep(rule, event.getEntity().level())));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void sleepTimeFinish(SleepFinishedTimeEvent event) {
        if (event.getLevel() instanceof ServerLevel level && level.players().stream().anyMatch(player -> player.isSleeping() && getCoffinBedRule(player).filter(rule -> isDaySleep(rule, level)).isPresent())) {
            event.setAdjustment(new ClockAdjustment.Marker(ClockTimeMarkers.NIGHT));
        }
    }

    private static Optional<BedRule> getCoffinBedRule(LivingEntity entity) {
        if (!Helper.isVampire(entity)) {
            return Optional.empty();
        }
        Level level = entity.level();
        return entity.getSleepingPos()
                .filter(pos -> level.getBlockState(pos).getBlock() instanceof CoffinBlock)
                .map(pos -> level.environmentAttributes().getValue(EnvironmentAttributes.BED_RULE, entity.position()));
    }

    /**
     * Coffins invert {@link BedRule.Rule#WHEN_DARK}: a day sleep is one only a coffin permits, where a regular bed would not.
     */
    private static boolean isDaySleep(BedRule rule, Level level) {
        return rule.canSleep() == BedRule.Rule.WHEN_DARK && !rule.canSleep(level);
    }


    @SubscribeEvent
    public void onPlayerAttackCritical(CriticalHitEvent event) {
        ItemStack stack = event.getEntity().getMainHandItem();
        if (!stack.isEmpty()) {
            FactionSlayer factionSlayer = stack.get(FactionDataComponents.FACTION_SLAYER);
            Holder<? extends IFaction<?>> faction = IFactionHelper.get().getFaction(event.getTarget());
            if (factionSlayer != null && IFaction.contains(factionSlayer.slayedFactions(), faction)) {
                event.setDamageMultiplier(event.getDamageMultiplier() + (event.getVanillaMultiplier() * (factionSlayer.multiplier() - 1)));
            }
        }
    }

    @SubscribeEvent
    public void onPlayerGameMode(PlayerEvent.PlayerChangeGameModeEvent event) {
        if (event.getNewGameMode() == GameType.SPECTATOR) {
            IActionHandler.get(event.getEntity()).ifPresent(IActionHandler::deactivateAllActions);
        }
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        FactionPlayerHandler.get(event.getEntity()).checkSkillTreeLocks();
    }

    @SubscribeEvent
    public void joinLevelEvent(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            LevelGarlic.get(event.getLevel()).updatePlayer(player);
            LevelFog.get(event.getLevel()).updatePlayer(player);
        }
    }

    @SubscribeEvent
    public void gilderEquipped(LivingEquipmentChangeEvent event) {
        if (event.getEntity() instanceof Player player && event.getSlot() == EquipmentSlot.CHEST && event.getTo().has(DataComponents.GLIDER)) {
            IDraculaPlayer.getPresentDracula(player).ifPresent(IDraculaPlayer::closeWings);
        }
    }

    @SubscribeEvent
    public void checkHunterCoat(LivingEquipmentChangeEvent event) {
        if (event.getEntity() instanceof Player player) {
            HunterPlayer hunterPlayer = HunterPlayer.get(player);
            if (hunterPlayer.getLevel() > 0) {
                hunterPlayer.remove(ModDataComponents.HUNTER_COAT_TIER);
            } else {
                hunterPlayer.set(ModDataComponents.HUNTER_COAT_TIER, HunterCoatItem.isFullyEquipped(player));
            }
        }
    }

}
