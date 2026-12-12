package de.teamlapen.faction.api.client;

import de.teamlapen.faction.api.FactionsApi;

import java.util.ServiceLoader;

public class FactionApiClient {

    public static IFactionClientServices services() {
        return FactionApiClient.Holder.SERVICES;
    }

    /**
     * Lazily loads the service implementation on first access, so the api can be used
     * without Factions having to explicitly hand its implementation over.
     */
    private static final class Holder {

        private static final IFactionClientServices SERVICES = load();

        private static IFactionClientServices load() {
            return ServiceLoader.load(IFactionClientServices.class, FactionsApi.class.getClassLoader())
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("No implementation of " + IFactionClientServices.class.getName() + " found. Is Factions installed correctly?"));
        }
    }
}
