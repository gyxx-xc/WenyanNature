package indi.wenyan.judou.api.utils;

import indi.wenyan.judou.api.values.IWenyanValue;
import indi.wenyan.judou.api.values.exception.WenyanException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/// Immutable string-to-attribute lookup table.
///
/// The values are either ready-made values or suppliers. Ready-made values are
/// stored directly so the hot {@link #get(String)} path does not need to invoke
/// a lambda wrapper. Suppliers stay suppliers because their result can change
/// between calls (for example the length attribute of a list).
///
/// Lookup uses a small open-addressed table instead of a `HashMap` to avoid
/// the extra indirection through map entries and wrappers. A resolver is
/// effectively read-only after construction.
public class FastAttrResolver {
    /// One empty table is enough for every empty resolver.
    private static final FastAttrResolver EMPTY =
            new FastAttrResolver(new Binding[1], 0, null);

    /// Open-addressed lookup table. A null slot means the probe chain ends there.
    private final Binding[] table;
    /// `table.length - 1`; table length is always a power of two.
    private final int mask;

    private FastAttrResolver(Binding[] table, int mask, @Nullable Binding nullKey) {
        this.table = table;
        this.mask = mask;
    }

    /// Get the value of a symbol. Thread safe
    ///
    /// @param symbol The symbol to get.
    /// @return The value of the symbol, or null if the symbol does not exist.
    /// @throws WenyanException If the value of the symbol throws an exception when getting.
    public @Nullable IWenyanValue get(@NotNull String symbol) throws WenyanException {
        int hash = symbol.hashCode();
        Binding[] table = this.table;
        int mask = this.mask;
        int slot = (hash ^ (hash >>> 16)) & mask;
        while (true) {
            Binding binding = table[slot];
            if (binding == null)
                return null;
            // A compiled bytecode reuses the same String instance for repeated
            // identifiers, so this identity check usually skips equals().
            //noinspection StringEquality
            if (binding.key == symbol || (binding.hash == hash && binding.key.equals(symbol)))
                return value(binding);
            slot = (slot + 1) & mask;
        }
    }

    private static IWenyanValue value(Binding binding) throws WenyanException {
        ThrowableSupplier supplier = binding.supplier;
        return supplier == null ? binding.value : supplier.get();
    }

    /// Helper function to create a resolver from map
    /// @param map The map to create the resolver from.
    /// @return The created resolver.
    public static FastAttrResolver of(Map<String, IWenyanValue> map) {
        return FastAttrResolver.builder().putAllStatic(map).build();
    }

    /// Create a builder for the resolver.
    /// @return The builder.
    public static Builder builder() {
        return new Builder();
    }

    /// Builder for the resolver. Not thread safe
    public static class Builder {
        private final HashMap<String, Binding> values = new HashMap<>();

        private Builder() {}

        /// Put all the values into the builder.
        /// @param values The values to put.
        /// @return The builder.
        @SuppressWarnings("unused")
        public Builder putAll(Map<String, ThrowableSupplier> values) {
            values.forEach((symbol, supplier) ->
                    this.values.put(symbol, new Binding(symbol, null, supplier)));
            return this;
        }

        /// Put all the values into the builder.
        /// @param values The values to put.
        /// @return The builder.
        public Builder putAllStatic(Map<String, IWenyanValue> values) {
            values.forEach((symbol, value) ->
                    this.values.put(symbol, new Binding(symbol, value, null)));
            return this;
        }

        /// Put a value into the builder.
        /// @param symbol The symbol of the value.
        /// @param value The value.
        /// @return The builder.
        public Builder put(String symbol, IWenyanValue value) {
            values.put(symbol, new Binding(symbol, value, null));
            return this;
        }

        /// Put a value into the builder.
        /// @param symbol The symbol of the value.
        /// @param supplier The supplier of the value.
        /// @return The builder.
        public Builder put(String symbol, ThrowableSupplier supplier) {
            values.put(symbol, new Binding(symbol, null, supplier));
            return this;
        }

        /// Build the resolver.
        ///
        /// The built resolver owns an immutable snapshot. Mutating the builder
        /// afterwards cannot corrupt concurrent readers.
        /// @return The resolver.
        public FastAttrResolver build() {
            int size = values.size();
            if (size == 0)
                return EMPTY;

            boolean hasNullKey = values.containsKey(null);
            int count = hasNullKey ? size - 1 : size;
            Binding nullBinding = hasNullKey ? values.get(null) : null;

            if (count == 0)
                return new FastAttrResolver(new Binding[1], 0, nullBinding);

            int capacity = 2;
            // Keep the load factor at or below 1/2 to bound linear probing.
            while (count * 2 > capacity)
                capacity <<= 1;

            Binding[] table = new Binding[capacity];
            int mask = capacity - 1;
            for (Binding binding : values.values()) {
                if (binding.key == null)
                    continue;
                int slot = (binding.hash ^ (binding.hash >>> 16)) & mask;
                while (table[slot] != null)
                    slot = (slot + 1) & mask;
                table[slot] = binding;
            }
            return new FastAttrResolver(table, mask, nullBinding);
        }
    }

    /// One key and its value or supplier. Immutable after construction.
    private static final class Binding {
        final String key;
        final int hash;
        final @Nullable IWenyanValue value;
        final @Nullable ThrowableSupplier supplier;

        Binding(String key, @Nullable IWenyanValue value, @Nullable ThrowableSupplier supplier) {
            this.key = key;
            this.hash = key == null ? 0 : key.hashCode();
            this.value = value;
            this.supplier = supplier;
        }
    }

    /// Supplier that throws exception.
    @FunctionalInterface
    public interface ThrowableSupplier {
        IWenyanValue get() throws WenyanException;
    }
}
