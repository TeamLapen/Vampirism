package de.teamlapen.vampirism.common.world.fluids;

import de.teamlapen.vampirism.common.core.ModBlocks;
import de.teamlapen.vampirism.common.core.ModFluids;
import de.teamlapen.vampirism.common.core.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

public abstract class BloodFluid {

    public static final BaseFlowingFluid.Properties PROPERTIES = new BaseFlowingFluid.Properties(ModFluids.BLOOD_TYPE, ModFluids.BLOOD, ModFluids.FLOWING_BLOOD).bucket(ModItems.BLOOD_BUCKET).block(ModBlocks.BLOOD).explosionResistance(100.0F).tickRate(9);

    /**
     * Lava must not flow down into blood, otherwise it would just delete the blood instead of creating netherrack. See {@link ModFluids#registerFluidInteractions()}
     */
    private static boolean canBeReplacedWith(Fluid fluid) {
        return fluid.getFluidType() != NeoForgeMod.LAVA_TYPE.value();
    }

    public static class Flowing extends BaseFlowingFluid.Flowing {

        public Flowing(Properties properties) {
            super(properties);
        }

        @Override
        protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid fluidIn, Direction direction) {
            return BloodFluid.canBeReplacedWith(fluidIn) && super.canBeReplacedWith(state, level, pos, fluidIn, direction);
        }

        // TODO: Fix that, add some particles that would float in blood and represent some sort of red blood cells. Currently it does not work at all for an unknown reason
        @Override
        protected void animateTick(Level level, BlockPos pos, FluidState state, RandomSource random) {
            if ((state.isSource() || state.getValue(FALLING)) && random.nextInt(10) == 0) {
                level.addParticle(
                        ParticleTypes.UNDERWATER,
                        (double) pos.getX() + random.nextDouble(),
                        (double) pos.getY() + random.nextDouble(),
                        (double) pos.getZ() + random.nextDouble(),
                        0.0,
                        0.0,
                        0.0
                );
            }
        }
    }

    public static class Source extends BaseFlowingFluid.Source {

        public Source(Properties properties) {
            super(properties);
        }

        @Override
        protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid fluidIn, Direction direction) {
            return BloodFluid.canBeReplacedWith(fluidIn) && super.canBeReplacedWith(state, level, pos, fluidIn, direction);
        }

        // TODO: Fix that, add some particles that would float in blood and represent some sort of red blood cells. Currently it does not work at all for an unknown reason
        @Override
        protected void animateTick(Level level, BlockPos pos, FluidState state, RandomSource random) {
            if ((state.isSource() || state.getValue(FALLING)) && random.nextInt(10) == 0) {
                level.addParticle(
                        ParticleTypes.UNDERWATER,
                        (double) pos.getX() + random.nextDouble(),
                        (double) pos.getY() + random.nextDouble(),
                        (double) pos.getZ() + random.nextDouble(),
                        0.0,
                        0.0,
                        0.0
                );
            }
        }
    }
}
