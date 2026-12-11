package de.teamlapen.sync;

import com.google.common.collect.Iterators;
import de.teamlapen.faction.api.util.FIdentifier;
import de.teamlapen.faction.common.util.collections.CollectionUtil;
import de.teamlapen.sync.api.ISyncable;
import de.teamlapen.sync.api.MutableDataComponentMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectArrayMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMaps;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.util.Unit;
import net.neoforged.neoforge.common.CommonHooks;
import org.jetbrains.annotations.MustBeInvokedByOverriders;
import org.jspecify.annotations.Nullable;

import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * A freely mutable {@link DataComponentMap} with no prototype and no default values.
 * <p>
 * Unlike {@link net.minecraft.core.component.PatchedDataComponentMap}, values are not diffed against a prototype,
 * so a component is simply either present or absent.
 */
public class SimpleMutableDataComponentMap extends PropertySync implements MutableDataComponentMap {

    private Reference2ObjectArrayMap<DataComponentType<?>, Object> map = new Reference2ObjectArrayMap<>();
    @Nullable
    private final ISyncable syncable;

    public SimpleMutableDataComponentMap(@Nullable ISyncable syncable) {
        this.syncable = syncable;
    }

    public SimpleMutableDataComponentMap() {
        this(null);
    }

    public void clear() {
        this.map.clear();
    }

    @Override
    public <T> @Nullable T get(DataComponentType<? extends T> type) {
        //noinspection unchecked
        return (T) this.map.get(type);
    }

    @Override
    public void sync() {
        if (this.syncable != null) {
            this.syncable.sync();
        }
    }

    @MustBeInvokedByOverriders
    @Override
    protected void registerProperties() {
        this.registerProperty(FIdentifier.mod("data")).map(DataComponentType.VALUE_MAP_CODEC).commonLoader(x -> map = new Reference2ObjectArrayMap<>(x), new CollectionUtil.MapHashComparator<>()).provider(() -> map).register();
    }

    @Override
    public boolean has(DataComponentType<?> type) {
        return this.map.containsKey(type);
    }

    @Override
    public Set<DataComponentType<?>> keySet() {
        return this.map.keySet();
    }

    @Override
    public Iterator<TypedDataComponent<?>> iterator() {
        return Iterators.transform(Reference2ObjectMaps.fastIterator(this.map), entry -> TypedDataComponent.createUnchecked(entry.getKey(), entry.getValue()));
    }

    @Override
    public int size() {
        return this.map.size();
    }

    @SuppressWarnings("UnstableApiUsage")
    @Override
    public <T> @Nullable T set(DataComponentType<T> type, @Nullable T value) {
        CommonHooks.validateComponent(value);
        //noinspection unchecked
        return (T) (value == null ? this.map.remove(type) : this.map.put(type, value));
    }

    @Override
    public <T> @Nullable T set(Supplier<DataComponentType<T>> type, @Nullable T value) {
        return set(type.get(), value);
    }

    @Override
    public void set(Supplier<DataComponentType<Unit>> type, boolean value) {
        if (value) {
            set(type, Unit.INSTANCE);
        } else {
            remove(type.get());
        }
    }

    @Override
    public <T> @Nullable T remove(DataComponentType<? extends T> type) {
        //noinspection unchecked
        return (T) this.map.remove(type);
    }

    @Override
    public <T> @Nullable T remove(Supplier<DataComponentType<? extends T>> type) {
        return remove(type.get());
    }

    public void applyPatch(DataComponentPatch patch) {
        for (Map.Entry<DataComponentType<?>, Optional<?>> entry : patch.entrySet()) {
            DataComponentType<?> type = entry.getKey();
            Optional<?> value = entry.getValue();
            if (value.isPresent()) {
                this.setUnchecked(type, value.get());
            } else {
                this.map.remove(type);
            }
        }
    }

    private <T> void setUnchecked(DataComponentType<T> type, Object value) {
        //noinspection unchecked
        this.set(type, (T) value);
    }

    public void setAll(DataComponentMap components) {
        for (TypedDataComponent<?> entry : components) {
            this.setUnchecked(entry.type(), entry.value());
        }
    }

    @Override
    public String toString() {
        return "{" + this.stream().map(TypedDataComponent::toString).collect(Collectors.joining(", ")) + "}";
    }
}
