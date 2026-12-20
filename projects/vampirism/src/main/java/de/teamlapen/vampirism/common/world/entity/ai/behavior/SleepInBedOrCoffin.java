package de.teamlapen.vampirism.common.world.entity.ai.behavior;

import com.google.common.collect.ImmutableMap;
import de.teamlapen.vampirism.common.world.blocks.CoffinBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.InteractWithDoor;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Copy of {@link net.minecraft.world.entity.ai.behavior.SleepInBed} that also accepts (horizontal, open) coffins as the home of the entity
 */
public class SleepInBedOrCoffin extends Behavior<LivingEntity> {

    private long nextOkStartTime;

    public SleepInBedOrCoffin() {
        super(ImmutableMap.of(
                MemoryModuleType.HOME, MemoryStatus.VALUE_PRESENT,
                MemoryModuleType.LAST_WOKEN, MemoryStatus.REGISTERED,
                MemoryModuleType.LAST_SLEPT, MemoryStatus.REGISTERED,
                MemoryModuleType.WALK_TARGET, MemoryStatus.REGISTERED,
                MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE, MemoryStatus.REGISTERED
        ));
    }

    /**
     * @param home the home position of the entity (point of interest position)
     * @return whether the given home is a bed or an open coffin that is not occupied
     */
    public static boolean isFreeSleepingPlace(BlockGetter level, BlockPos home) {
        BlockState state = level.getBlockState(home);
        if (state.is(BlockTags.BEDS)) {
            return !state.getValue(BedBlock.OCCUPIED);
        }
        return isFreeCoffin(level, home);
    }

    /**
     * @param home the point of interest position of the coffin. See {@link CoffinBlock#isHomePart(BlockState)}
     * @return whether the coffin is open and not occupied
     */
    public static boolean isFreeCoffin(BlockGetter level, BlockPos home) {
        if (!CoffinBlock.isHomePart(level.getBlockState(home))) return false;
        BlockState head = level.getBlockState(getSleepPos(level, home));
        return head.getBlock() instanceof CoffinBlock && !head.getValue(CoffinBlock.CLOSED) && !head.getValue(BedBlock.OCCUPIED);
    }

    /**
     * Vertical coffins use their foot as point of interest, so they can be reached from the ground, but entities sleep in the head part like players do
     *
     * @return the position the entity should sleep at for the given home position
     */
    public static BlockPos getSleepPos(BlockGetter level, BlockPos home) {
        BlockState state = level.getBlockState(home);
        if (state.getBlock() instanceof CoffinBlock && state.getValue(CoffinBlock.VERTICAL) && state.getValue(CoffinBlock.PART) == CoffinBlock.CoffinPart.FOOT) {
            return home.above();
        }
        return home;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, LivingEntity body) {
        if (body.isPassenger()) {
            return false;
        }
        Brain<?> brain = body.getBrain();
        GlobalPos target = brain.getMemory(MemoryModuleType.HOME).get();
        if (level.dimension() != target.dimension()) {
            return false;
        }
        Optional<Long> lastWokenMemory = brain.getMemory(MemoryModuleType.LAST_WOKEN);
        if (lastWokenMemory.isPresent()) {
            long timeSinceLastWoken = level.getGameTime() - lastWokenMemory.get();
            if (timeSinceLastWoken > 0L && timeSinceLastWoken < 100L) {
                return false;
            }
        }
        return target.pos().closerToCenterThan(body.position(), 2.0) && isFreeSleepingPlace(level, target.pos());
    }

    @Override
    protected boolean canStillUse(ServerLevel level, LivingEntity body, long timestamp) {
        Optional<GlobalPos> memory = body.getBrain().getMemory(MemoryModuleType.HOME);
        if (memory.isEmpty()) {
            return false;
        }
        BlockPos bedPos = memory.get().pos();
        if (!body.getBrain().isActive(Activity.REST)) {
            return false;
        }
        if (body.getSleepingPos().filter(pos -> level.getBlockState(pos).getBlock() instanceof CoffinBlock).isPresent()) {
            // the position inside a coffin differs from the one in a bed (see CoffinBlock#setCoffinSleepPosition)
            return body.isSleeping();
        }
        return body.getY() > bedPos.getY() + 0.4 && bedPos.closerToCenterThan(body.position(), 1.14);
    }

    @Override
    protected void start(ServerLevel level, LivingEntity body, long timestamp) {
        if (timestamp > this.nextOkStartTime) {
            Brain<?> brain = body.getBrain();
            if (brain.hasMemoryValue(MemoryModuleType.DOORS_TO_CLOSE)) {
                Set<GlobalPos> doors = brain.getMemory(MemoryModuleType.DOORS_TO_CLOSE).get();
                Optional<List<LivingEntity>> nearestEntities = brain.hasMemoryValue(MemoryModuleType.NEAREST_LIVING_ENTITIES) ? brain.getMemory(MemoryModuleType.NEAREST_LIVING_ENTITIES) : Optional.empty();
                InteractWithDoor.closeDoorsThatIHaveOpenedOrPassedThrough(level, body, null, null, doors, nearestEntities);
            }

            body.startSleeping(getSleepPos(level, brain.getMemory(MemoryModuleType.HOME).get().pos()));
            brain.setMemory(MemoryModuleType.LAST_SLEPT, timestamp);
            brain.eraseMemory(MemoryModuleType.WALK_TARGET);
            brain.eraseMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
        }
    }

    @Override
    protected boolean timedOut(long timestamp) {
        return false;
    }

    @Override
    protected void stop(ServerLevel level, LivingEntity body, long timestamp) {
        if (body.isSleeping()) {
            body.stopSleeping();
            this.nextOkStartTime = timestamp + 40L;
        }
    }
}
