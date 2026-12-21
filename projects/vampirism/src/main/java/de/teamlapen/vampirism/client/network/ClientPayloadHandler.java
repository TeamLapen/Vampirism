package de.teamlapen.vampirism.client.network;

import com.mojang.blaze3d.platform.NativeImage;
import de.teamlapen.faction.common.core.FactionKeys;
import de.teamlapen.faction.common.world.entities.appearance.AppearanceKey;
import de.teamlapen.faction.common.world.entities.appearance.AppearancePacket;
import de.teamlapen.vampirism.VampirismMod;
import de.teamlapen.vampirism.api.util.VIdentifier;
import de.teamlapen.vampirism.client.VampirismModClient;
import de.teamlapen.vampirism.client.gui.screens.HeritageRunAwayScreen;
import de.teamlapen.vampirism.client.gui.screens.HeritageScreen;
import de.teamlapen.vampirism.client.gui.screens.VampireBookScreen;
import de.teamlapen.vampirism.client.renderer.VampireFaceFit;
import de.teamlapen.vampirism.common.network.packets.client.*;
import de.teamlapen.vampirism.common.network.packets.server.ServerboundAppearancePacket;
import de.teamlapen.vampirism.common.world.attachments.LevelFog;
import de.teamlapen.vampirism.common.world.attachments.LevelGarlic;
import de.teamlapen.vampirism.common.world.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.common.world.entity.player.vampire.properties.Customization;
import de.teamlapen.vampirism.misc.mixin.client.accessor.GuiAccessor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

public class ClientPayloadHandler {

    private static final int APPEARANCE_HINT_TICKS = 180;

    public static void handleBossEventSound(ClientboundBossEventSoundPacket msg, IPayloadContext context) {
        context.enqueueWork(() -> VampirismMod.proxy.addBossEventSound(msg.bossEventUuid(), msg.sound()));
    }

    public static void handleVampireBookPacket(ClientboundOpenVampireBookPacket msg, IPayloadContext context) {
        context.enqueueWork(() -> openScreen(new VampireBookScreen(msg.vampireBook())));
    }

    public static void handlePlayEventPacket(ClientboundPlayEventPacket msg, IPayloadContext context) {
        context.enqueueWork(() -> {
            switch (msg.event()) {
                case STOP_MUSIC:
                    Minecraft.getInstance().getMusicManager().stopPlaying();
                    break;
                case SHOW_APPEARANCE_HINT:
                    showAppearanceHint();
                    fitFaceOverlays();
                    break;
            }
        });
    }

    private static void showAppearanceHint() {
        KeyMapping key = FactionKeys.FACTION_MENU;
        Component hint = key.isUnbound()
                ? Component.translatable("message.vampirism.appearance_hint.no_key")
                : Component.translatable("message.vampirism.appearance_hint", key.getTranslatedKeyMessage());
        Gui gui = Minecraft.getInstance().gui;
        gui.setOverlayMessage(hint, false);
        ((GuiAccessor) gui).vampirism$setOverlayMessageTime(APPEARANCE_HINT_TICKS);
    }

    /**
     * Gives a new vampire eye and fang overlays that fit their skin, unless they already chose some.
     * Waits until the skin is loaded, the default skin stands in before that.
     */
    private static void fitFaceOverlays() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) return;
        minecraft.getSkinManager().get(player.getGameProfile()).thenRunAsync(() -> {
            if (minecraft.player != player) return;
            Customization customization = VampirePlayer.get(player).getCustomization();
            if (!customization.eyeType().equals(VIdentifier.EMPTY) || !customization.fangType().equals(VIdentifier.EMPTY)) return;
            fitSkin(player.getSkin().body(), Math.floorMod(player.getUUID().hashCode(), 2) == 1).ifPresent(fit -> {
                var map = new AppearanceKey.AppearanceMap();
                map.set(VampirePlayer.EyeType, VIdentifier.mod(fit.eye().type()));
                map.set(VampirePlayer.EyePosition, fit.eye().y() * Customization.FACE_SIZE + fit.eye().x());
                if (fit.fang() != null) {
                    map.set(VampirePlayer.FangType, VIdentifier.mod(fit.fang().type()));
                    map.set(VampirePlayer.FangPosition, fit.fang().y() * Customization.FACE_SIZE + fit.fang().x());
                }
                VampirismMod.proxy.sendToServer(new ServerboundAppearancePacket(player.getId(), new AppearancePacket(map)));
            });
        }, minecraft);
    }

    private static Optional<VampireFaceFit.Result> fitSkin(ClientAsset.Texture skin, boolean fangsRight) {
        Minecraft minecraft = Minecraft.getInstance();
        if (skin instanceof ClientAsset.DownloadedTexture && minecraft.getTextureManager().getTexture(skin.texturePath()) instanceof DynamicTexture texture) {
            return fitSkin(texture.getPixels(), fangsRight);
        }
        var resource = minecraft.getResourceManager().getResource(skin.texturePath());
        if (resource.isEmpty()) return Optional.empty();
        try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
            return fitSkin(image, fangsRight);
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    private static Optional<VampireFaceFit.Result> fitSkin(NativeImage skin, boolean fangsRight) {
        if (skin.getWidth() != 64 || skin.getHeight() < 16) return Optional.empty();
        return VampireFaceFit.fit(faceLayer(skin, 8), faceLayer(skin, 40), fangsRight);
    }

    private static int[][] faceLayer(NativeImage skin, int u) {
        int[][] layer = new int[Customization.FACE_SIZE][Customization.FACE_SIZE];
        for (int y = 0; y < Customization.FACE_SIZE; y++) {
            for (int x = 0; x < Customization.FACE_SIZE; x++) {
                layer[y][x] = skin.getPixel(u + x, 8 + y);
            }
        }
        return layer;
    }

    private static void openScreen(Screen screen) {
        Minecraft.getInstance().setScreen(screen);
    }

    public static void handleRemoveGarlicEmitterPacket(ClientboundRemoveGarlicEmitterPacket msg, IPayloadContext context) {
        context.enqueueWork(() -> LevelGarlic.get(context.player().level()).removeGarlicBlock(msg.emitterId()));
    }

    public static void handleAddGarlicEmitterPacket(ClientboundAddGarlicEmitterPacket msg, IPayloadContext context) {
        context.enqueueWork(() -> LevelGarlic.get(context.player().level()).registerGarlicBlock(msg.emitter().strength(), msg.emitter().pos()));
    }

    public static void handleUpdateGarlicEmitterPacket(ClientboundUpdateGarlicEmitterPacket msg, IPayloadContext context) {
        context.enqueueWork(() -> LevelGarlic.get(context.player().level()).fill(msg.emitters()));
    }

    public static void handleUpdateFogEmitterPacket(ClientboundUpdateFogEmitterPacket msg, IPayloadContext context) {
        context.enqueueWork(() -> LevelFog.get(context.player().level()).fill(msg.emitters(), msg.emittersTmp()));
    }

    public static void handleAddFogEmitterPacket(ClientboundAddFogEmitterPacket msg, IPayloadContext context) {
        context.enqueueWork(() -> LevelFog.get(context.player().level()).add(msg.emitter()));
    }

    public static void handleRemoveFogEmitterPacket(ClientboundRemoveFogEmitterPacket msg, IPayloadContext context) {
        context.enqueueWork(() -> LevelFog.get(context.player().level()).remove(msg.position(), msg.tmp()));
    }

    public static void handleUpdateDimensionPacket(ClientboundUpdateDimensionsPacket msg, IPayloadContext context) {
        context.enqueueWork(() -> {
            final LocalPlayer player = Minecraft.getInstance().player;
            if (player == null)
                return;

            final Set<ResourceKey<Level>> dimensionList = player.connection.levels();

            Consumer<ResourceKey<Level>> keyConsumer = msg.add()
                    ? dimensionList::add
                    : dimensionList::remove;

            msg.keys().forEach(keyConsumer);
        });
    }

    public static void handleDraculaEventPacket(ClientboundDraculaEventPacket msg, IPayloadContext context) {
        context.enqueueWork(() -> VampirismModClient.services().draculaEventOverlay().handle(msg));
    }

    public static void handleVelmorraCollapsePacket(ClientboundVelmorraCollapsePacket msg, IPayloadContext context) {
        context.enqueueWork(() -> VampirismModClient.services().velmorraCollapseHandler().setProgress(msg.progress()));
    }

    public static void handleHeritagePacket(ClientboundHeritagePacket msg, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (Minecraft.getInstance().screen instanceof HeritageScreen screen) {
                screen.setHeritage(msg);
            }
        });
    }

    public static void handleOpenLecternHeritagePacket(ClientboundOpenLecternHeritagePacket msg, IPayloadContext context) {
        context.enqueueWork(() -> {
            // the read-only screen opens first; the normal lectern interaction may then allow taking the book
            if (Minecraft.getInstance().screen instanceof HeritageScreen screen && screen.isShowingLectern(msg.pos())) {
                if (msg.canTakeBook()) {
                    screen.allowTakingBook();
                }
            } else {
                Minecraft.getInstance().setScreen(HeritageScreen.forLectern(msg.pos(), msg.canTakeBook()));
            }
        });
    }

    public static void handleConfirmRunAwayPacket(ClientboundConfirmRunAwayPacket msg, IPayloadContext context) {
        context.enqueueWork(() -> Minecraft.getInstance().setScreen(new HeritageRunAwayScreen(msg.pos())));
    }
}
