package de.teamlapen.faction.client.gui.screens.radial;

import de.teamlapen.faction.client.gui.radialmenu.GuiRadialMenu;
import de.teamlapen.faction.client.gui.radialmenu.RadialMenu;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.Util;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

public abstract class DualSwitchingRadialMenu<T> extends GuiRadialMenu<T> {

    /**
     * Minimum time in ms the key has to be held for its release to trigger the selected item. Shorter presses keep the menu open.
     */
    private static final long HOLD_THRESHOLD = 250;

    private final long openedAt = Util.getMillis();
    private boolean wasKeyReleased = false;
    private final @Nullable KeyMapping keyMapping;
    private final @NotNull Consumer<@NotNull KeyMapping> rotatingScreens;

    public DualSwitchingRadialMenu(@NotNull RadialMenu<T> radialMenu) {
        this(radialMenu, null, k -> {
        });
    }

    public DualSwitchingRadialMenu(@NotNull RadialMenu<T> radialMenu, @Nullable KeyMapping keyMapping, @NotNull Consumer<@NotNull KeyMapping> otherScreens) {
        super(radialMenu, true);
        this.keyMapping = keyMapping;
        this.rotatingScreens = otherScreens;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.wasKeyReleased && this.keyMapping != null && this.keyMapping.matches(event)) {
            this.rotatingScreens.accept(this.keyMapping);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(@NotNull KeyEvent event) {
        if (this.keyMapping != null && this.keyMapping.matches(event)) {
            boolean wasHeld = !this.wasKeyReleased && Util.getMillis() - this.openedAt >= HOLD_THRESHOLD;
            this.wasKeyReleased = true;
            if (wasHeld) {
                this.triggerSelectedItem();
                return true;
            }
        }
        return super.keyReleased(event);
    }
}
