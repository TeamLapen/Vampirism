package de.teamlapen.vampirism.common.world.blockentity;

import de.teamlapen.vampirism.api.world.entity.vampire.IVampire;
import de.teamlapen.vampirism.common.config.ModConfig;
import de.teamlapen.vampirism.common.core.ModBlockEntities;
import de.teamlapen.vampirism.common.core.ModEffects;
import de.teamlapen.vampirism.common.util.Helper;
import de.teamlapen.vampirism.common.world.entity.player.vampire.VampirePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;

public class SunscreenBeaconBlockEntity extends BlockEntity {

    @Nullable
    private BlockPos oldPos;
    private Predicate<@Nullable Entity> selector = (_) -> false;
    @Nullable
    private AABB area;

    public SunscreenBeaconBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SUNSCREEN_BEACON.get(), pos, state);
    }


    public static void serverTick(Level level, BlockPos pos, BlockState state, SunscreenBeaconBlockEntity blockEntity) {
        if (level.getGameTime() % 80L == 0L) {
            //Position check is probably not necessary, but not sure
            if (blockEntity.oldPos == null || blockEntity.area == null || !blockEntity.oldPos.equals(pos)) {
                blockEntity.oldPos = pos;
                final BlockPos center = new BlockPos(pos.getX(), 0, pos.getZ());
                final int radius = ModConfig.server().sunscreenBeaconRadius.get();
                final int distSq = radius * radius;
                blockEntity.area = new AABB(pos.getX() - radius, level.getMinY(), pos.getZ() - radius, pos.getX() + radius + 1, level.getMaxY() + 1, pos.getZ() + radius + 1);
                blockEntity.selector = input -> {
                    if (input == null) return false;
                    BlockPos player = new BlockPos((int) input.getX(), 0, (int) input.getZ());
                    return player.distSqr(center) < distSq;
                };
            }

            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, blockEntity.area, x -> Helper.isVampire(x) && x.isAlive() && blockEntity.selector.test(x))) {
                entity.addEffect(new MobEffectInstance(ModEffects.SUNSCREEN, 160, 5, true, false));
            }
        }
    }

}