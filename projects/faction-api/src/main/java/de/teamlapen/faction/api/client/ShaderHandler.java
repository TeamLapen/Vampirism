package de.teamlapen.faction.api.client;

import net.neoforged.fml.ModList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.function.BooleanSupplier;

public class ShaderHandler {

    private static final Logger LOGGER = LogManager.getLogger();

    private static boolean didCheck = false;
    private static boolean optifineLoaded = false;
    private static boolean irisLoaded = false;
    @Nullable
    private static BooleanSupplier optifineShaders;
    @Nullable
    private static BooleanSupplier irisShaders;
    @Nullable
    private static BooleanSupplier irisShadowPass;

    private static boolean isCompatibilityEnabled = false;

    public static boolean isOptifineLoaded() {
        return optifineLoaded;
    }

    public static boolean isIrisLoaded() {
        return irisLoaded;
    }

    public static boolean areOptifineShadersActive() {
        return isCompatibilityEnabled && isActive(optifineShaders);
    }

    /**
     * @return Whether any shader pack is currently rendering
     */
    public static boolean areShadersActive() {
        return isCompatibilityEnabled && (isActive(irisShaders) || isActive(optifineShaders));
    }

    /**
     * @return Whether Iris is currently rendering the shader pack's shadow map. Entities and block entities are
     * submitted for that pass as well, with poses relative to the shadow camera rather than the player's.
     */
    public static boolean isRenderingShadowPass() {
        return isCompatibilityEnabled && isActive(irisShadowPass);
    }


    public static IShaderPackDeferredRenderer renderer() {
        return FactionApiClient.services().shaderRenderer();
    }

    @ApiStatus.Internal
    public static void init(BooleanSupplier compatibilityEnabledProvider) {
        isCompatibilityEnabled = compatibilityEnabledProvider.getAsBoolean();

        if (didCheck) return;
        didCheck = true;

        resolveOptifine();
        resolveIris();
    }

    private static void resolveOptifine() {
        Class<?> configClass;
        try {
            configClass = Class.forName("net.optifine.Config");
        } catch (ClassNotFoundException | NoClassDefFoundError ignored) {
            return;
        }
        optifineLoaded = true;
        try {
            Method isShaders = configClass.getDeclaredMethod("isShaders");
            optifineShaders = () -> invoke(isShaders, null);
        } catch (NoSuchMethodException e) {
            LOGGER.error("Could not retrieve shader check method from Optifine config", e);
        }
    }

    private static void resolveIris() {
        if (!ModList.get().isLoaded("iris")) return;

        irisLoaded = true;
        try {
            Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            Method isShaderPackInUse = apiClass.getMethod("isShaderPackInUse");
            irisShaders = () -> invoke(isShaderPackInUse, api);
            Method isRenderingShadowPass = apiClass.getMethod("isRenderingShadowPass");
            irisShadowPass = () -> invoke(isRenderingShadowPass, api);
        } catch (ReflectiveOperationException | NoClassDefFoundError e) {
            LOGGER.error("Could not retrieve the shader check method from the Iris api", e);
        }
    }

    private static boolean isActive(@Nullable BooleanSupplier shaders) {
        return shaders != null && shaders.getAsBoolean();
    }

    private static boolean invoke(Method method, @Nullable Object instance) {
        try {
            return (Boolean) method.invoke(instance);
        } catch (IllegalAccessException | InvocationTargetException | ClassCastException ignored) {
        }
        return false;
    }
}