package de.teamlapen.integration;

import net.neoforged.api.distmarker.Dist;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/// # Annotation for integration providers
/// This work similar to [net.neoforged.fml.common.Mod] and [net.neoforged.fml.common.EventBusSubscriber]
///
/// Annotate a class with this annotation to register it as an integration provider. The class is automatically picked up by the integration loader.
///
/// An object of the annotated class is created during the mod loading process and registered to the mod event bus of the owning mod.
/// This only supports static event subscriber.
///
/// Classes that use this annotation are not loaded if the mod is not loaded. Be careful with accessing it
///
/// ## Version bounds
/// [#minVersions()] and [#maxVersions()] can be used to restrict the integration to a range of versions of the required mods.
/// The entries are matched to [#modIds()] by index. Missing entries or empty strings mean that there is no bound for that mod.
/// Versions are compared using maven version semantics (same as `versionRange` in `neoforge.mods.toml`).
///
/// Example: `@Integration(modIds = {"a", "b"}, minVersions = {"1.2", ""}, maxVersions = {"2.0"})`
/// loads the integration for `a` in `[1.2, 2.0)` and any version of `b`.
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Integration {

    String[] modIds();

    Dist[] dist() default { Dist.CLIENT, Dist.DEDICATED_SERVER };

    /// Minimum (inclusive) versions of the mods in [#modIds()], matched by index
    String[] minVersions() default {};

    /// Maximum (exclusive) versions of the mods in [#modIds()], matched by index
    String[] maxVersions() default {};
}
