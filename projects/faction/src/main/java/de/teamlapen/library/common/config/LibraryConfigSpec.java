package de.teamlapen.library.common.config;

import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ModConfigSpec;

public class LibraryConfigSpec {

    public static class SecondValue {
        private final ModConfigSpec.IntValue configValue;

        public SecondValue(ModConfigSpec.IntValue configValue) {
            this.configValue = configValue;
        }

        public int asTicks(Level level) {
            int seconds = configValue.getAsInt();
            return (int) (seconds * level.tickRateManager().tickrate());
        }

        public int asSeconds() {
            return configValue.getAsInt();
        }

    }
}
