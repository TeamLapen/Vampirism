package de.teamlapen.vampirism.client;

import de.teamlapen.faction.client.gui.screens.ILastScreenProvider;
import de.teamlapen.faction.client.gui.screens.MinionStatsScreen;
import de.teamlapen.vampirism.VampirismMod;
import de.teamlapen.vampirism.client.gui.screens.*;
import de.teamlapen.vampirism.client.resources.sounds.SphereSoundInstance;
import de.teamlapen.vampirism.common.proxy.CommonProxy;
import de.teamlapen.vampirism.common.world.blockentity.AltarInfusionBlockEntity;
import de.teamlapen.vampirism.common.world.blocks.CoffinBlock;
import de.teamlapen.vampirism.common.world.blocks.TentBlock;
import de.teamlapen.vampirism.common.world.entity.minion.HunterMinionEntity;
import de.teamlapen.vampirism.common.world.entity.minion.VampireMinionEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.client.resources.language.LanguageInfo;
import net.minecraft.client.resources.language.LanguageManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static de.teamlapen.vampirism.common.world.blocks.TentBlock.FACING;
import static de.teamlapen.vampirism.common.world.blocks.TentBlock.POSITION;

/**
 * Clientside Proxy
 */
public class ClientProxy extends CommonProxy {
    private final Map<UUID, ResourceKey<SoundEvent>> bossEventSounds = new HashMap<>();
    public ClientProxy() {
    }

    @Override
    public void displayNameSwordScreen(ItemStack stack) {
        openScreen(new NameSwordScreen(stack));
    }

    @Override
    public void displayRevertBackScreen() {
        openScreen(new RevertBackScreen());
    }

    @Override
    public void displayHeritageBookScreen(String targetName) {
        openScreen(new HeritageScreen(ILastScreenProvider.current(), targetName));
    }

    @Override
    public void displayVampireMinionAppearanceScreen(VampireMinionEntity entity, Runnable back) {
        openScreen(new VampireMinionAppearanceScreen(entity, back::run));
    }

    @Override
    public void displayVampireMinionStatsScreen(VampireMinionEntity entity, Runnable back) {
        openScreen(new MinionStatsScreen<>(entity, back::run));
    }

    @Override
    public void displayHunterMinionAppearanceScreen(HunterMinionEntity entity, Runnable back) {
        openScreen(new HunterMinionAppearanceScreen(entity, back::run));
    }

    @Override
    public void displayHunterMinionStatsScreen(HunterMinionEntity entity, Runnable back) {
        openScreen(new MinionStatsScreen<>(entity, back::run));
    }

    @Nullable
    @Override
    public Entity getMouseOverEntity() {
        HitResult r = Minecraft.getInstance().hitResult;
        if (r instanceof EntityHitResult) return ((EntityHitResult) r).getEntity();
        return null;
    }

    @Override
    public void handleSleepClient(@NotNull Player player) {
        if (player.isSleeping()) {
            player.getSleepingPos().ifPresent(pos -> {
                if (player.level().getBlockState(pos).getBlock() instanceof TentBlock) {
                    TentBlock.setTentSleepPosition(player, pos, player.level().getBlockState(pos).getValue(POSITION), player.level().getBlockState(pos).getValue(FACING));
                } else if (player.level().getBlockState(pos).getBlock() instanceof CoffinBlock) {
                    CoffinBlock.setCoffinSleepPosition(player, pos, player.level().getBlockState(pos));
                }
            });
        }
    }

    @Override
    public void showDBNOScreen(@NotNull Player playerEntity, @Nullable Component deathMessage) {
        if (playerEntity == Minecraft.getInstance().player && !playerEntity.isDeadOrDying()) {
            openScreen(new DBNOScreen(deathMessage));
        }
    }

    @Override
    public void sendToServer(CustomPacketPayload packetPayload) {
        //noinspection DataFlowIssue
        Minecraft.getInstance().getConnection().send(packetPayload);
    }

    /**
     * copied but which much lesser particles
     */
    @Override
    public void spawnParticles(Level world, @NotNull BlockPos pos, @NotNull BlockState state) {
        if (!(world instanceof ClientLevel)) return;
        VoxelShape voxelshape = state.getShape(world, pos);
        voxelshape.forAllBoxes((p_199284_3_, p_199284_5_, p_199284_7_, p_199284_9_, p_199284_11_, p_199284_13_) -> {
            double d1 = Math.min(1.0D, p_199284_9_ - p_199284_3_);
            double d2 = Math.min(1.0D, p_199284_11_ - p_199284_5_);
            double d3 = Math.min(1.0D, p_199284_13_ - p_199284_7_);
            int i = Math.max(2, Mth.ceil(d1 / 0.25D));
            int j = Math.max(2, Mth.ceil(d2 / 0.25D));
            int k = Math.max(2, Mth.ceil(d3 / 0.25D));

            for (int l = 0; l < i / 2; ++l) {
                for (int i1 = 0; i1 < j / 2; ++i1) {
                    for (int j1 = 0; j1 < k / 2; ++j1) {
                        double d4 = ((double) l + 0.5D) / (double) i;
                        double d5 = ((double) i1 + 0.5D) / (double) j;
                        double d6 = ((double) j1 + 0.5D) / (double) k;
                        double d7 = d4 * d1 + p_199284_3_;
                        double d8 = d5 * d2 + p_199284_5_;
                        double d9 = d6 * d3 + p_199284_7_;
                        Minecraft.getInstance().particleEngine.add((new TerrainParticle((ClientLevel) world, (double) pos.getX() + d7, (double) pos.getY() + d8, (double) pos.getZ() + d9, d4 - 0.5D, d5 - 0.5D, d6 - 0.5D, state)));
                    }
                }
            }

        });
    }

    public static void runOnRenderThread(Runnable runnable) {
        Minecraft.getInstance().execute(runnable);
    }

    public static void openScreen(Screen screen) {
        runOnRenderThread(() -> Minecraft.getInstance().setScreen(screen));
    }

    public static ClientProxy get() {
        return (ClientProxy) VampirismMod.proxy;
    }

    @Override
    public void addBossEventSound(UUID bossEventUuid, ResourceKey<SoundEvent> sound) {
        this.bossEventSounds.put(bossEventUuid, sound);
    }

    public ResourceKey<SoundEvent> getBossEventSound(UUID bossEventUuid) {
        return this.bossEventSounds.get(bossEventUuid);
    }

    @Override
    public void addAltarOfInfusionSound(AltarInfusionBlockEntity blockEntity) {
        Minecraft.getInstance().getSoundManager().play(new SphereSoundInstance(blockEntity));
    }
    @Override
    public @NotNull String getActiveLanguageCode() {
        return Minecraft.getInstance().getLanguageManager().getSelected();
    }

    @Override
    public @NotNull String getActiveLanguageName() {
        LanguageInfo language = Minecraft.getInstance().getLanguageManager().getLanguage(getActiveLanguageCode());
        return language != null ? language.name() : LanguageManager.DEFAULT_LANGUAGE.name();
    }

    @Override
    public RegistryAccess registryAccess() {
        return Objects.requireNonNull(Minecraft.getInstance().level, "Level not loaded").registryAccess();
    }
}
