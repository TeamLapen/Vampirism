package de.teamlapen.faction.client;

import de.teamlapen.faction.Services;
import de.teamlapen.faction.api.client.IFactionClientServices;
import de.teamlapen.faction.client.core.*;
import de.teamlapen.faction.client.entity.ClientEventHandler;
import de.teamlapen.faction.client.gui.overlay.CustomBossEventOverlay;
import de.teamlapen.faction.client.gui.screens.ScreenEventHandler;
import de.teamlapen.faction.client.world.ClientConnectionEventHandler;
import de.teamlapen.faction.common.config.FactionConfig;
import de.teamlapen.faction.common.core.FactionKeys;
import de.teamlapen.faction.api.client.ShaderHandler;
import de.teamlapen.library.client.renderer.ShaderPackDeferredRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

public class ClientServices extends Services implements IFactionClientServices {

    private final ScreenEventHandler screenEventHandler = new ScreenEventHandler();
    private final FactionKeys modKeys = new FactionKeys();
    private final CustomBossEventOverlay bossInfoOverlay = new CustomBossEventOverlay();
    private final ClientConnectionEventHandler worldEventHandler = new ClientConnectionEventHandler();
    private final ClientEventHandler entityEventHandler = new ClientEventHandler();
    private final DescriptionTooltips descriptionTooltips = new DescriptionTooltips();
    private final ItemBars itemBars = new ItemBars();
    private final ShaderPackDeferredRenderer shaderPackDeferredRenderer = new ShaderPackDeferredRenderer();

    public CustomBossEventOverlay bossInfoOverlay() {
        return bossInfoOverlay;
    }

    public ItemBars itemBars() {
        return itemBars;
    }

    public FactionKeys modKeys() {
        return modKeys;
    }

    public ScreenEventHandler screenEventHandler() {
        return screenEventHandler;
    }

    @Override
    public ShaderPackDeferredRenderer shaderRenderer() {
        return this.shaderPackDeferredRenderer;
    }

    @Override
    public void registerModBus(IEventBus bus) {
        bus.addListener(this.modKeys::registerKeyMapping);
        bus.addListener(FactionScreens::registerScreens);
        bus.addListener(FactionScreens::registerScreenOverlays);
        bus.addListener(FactionItemRenderer::registerColors);
        bus.addListener(FactionBlockRenderer::registerBlockEntityRenderers);
        bus.addListener(FMLClientSetupEvent.class, _ -> {
            FactionAppearanceScreens.init();
            this.itemBars.init();
            ShaderHandler.init(FactionConfig.client().enableShaderPackCompatibility);
        });
        bus.addListener(FactionParticleFactories::registerFactories);
        bus.addListener(FactionEntitiesRenderer::onRegisterLayers);
    }

    @Override
    public void registerGameBus(IEventBus bus) {
        bus.register(this.screenEventHandler);
        bus.register(this.modKeys);
        bus.register(this.worldEventHandler);
        bus.register(this.entityEventHandler);
        bus.register(this.descriptionTooltips);
        bus.register(this.shaderPackDeferredRenderer);
    }
}
