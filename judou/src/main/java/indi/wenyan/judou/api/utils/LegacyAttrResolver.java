package indi.wenyan.judou.api.utils;

import indi.wenyan.judou.api.values.IWenyanValue;
import indi.wenyan.judou.api.values.exception.WenyanException;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/// Old resolver implementation kept for comparison and benchmarks.
/// @deprecated Use {@link FastAttrResolver}; this implementation is not optimized.
@SuppressWarnings("DeprecatedIsStillUsed")
@Deprecated
public class LegacyAttrResolver {
    private final Map<String, ThrowableSupplier> values;

    private LegacyAttrResolver(Map<String, ThrowableSupplier> values) {
        this.values = values;
    }

    /// Get the value of a symbol. Thread safe
    ///
    /// @param symbol The symbol to get.
    /// @return The value of the symbol, or null if the symbol does not exist.
    /// @throws WenyanException If the value of the symbol throws an exception when getting.
    public @Nullable IWenyanValue get(String symbol) throws WenyanException {
        ThrowableSupplier supplier = values.get(symbol);
        return supplier == null ? null : supplier.get();
    }

    /// Helper function to create a resolver from map
    /// @param map The map to create the resolver from.
    /// @return The created resolver.
    public static LegacyAttrResolver of(Map<String, IWenyanValue> map) {
        return LegacyAttrResolver.builder().putAllStatic(map).build();
    }

    /// Create a builder for the resolver.
    /// @return The builder.
    public static Builder builder() {
        return new Builder();
    }

    /// Builder for the resolver. Not thread safe
    public static class Builder {
        private final HashMap<String, ThrowableSupplier> values = new HashMap<>();

        private Builder() {}

        /// Put all the values into the builder.
        /// @param values The values to put.
        /// @return The builder.
        @SuppressWarnings("unused")
        public Builder putAll(Map<String, ThrowableSupplier> values) {
            this.values.putAll(values);
            return this;
        }

        /// Put all the values into the builder.
        /// @param values The values to put.
        /// @return The builder.
        public Builder putAllStatic(Map<String, IWenyanValue> values) {
            values.forEach((s, v) -> this.values.put(s, () -> v));
            return this;
        }

        /// Put a value into the builder.
        /// @param symbol The symbol of the value.
        /// @param value The value.
        /// @return The builder.
        public Builder put(String symbol, IWenyanValue value) {
            values.put(symbol, () -> value);
            return this;
        }

        /// Put a value into the builder.
        /// @param symbol The symbol of the value.
        /// @param supplier The supplier of the value.
        /// @return The builder.
        public Builder put(String symbol, ThrowableSupplier supplier) {
            values.put(symbol, supplier);
            return this;
        }

        /// Build the resolver.
        /// @return The resolver.
        public LegacyAttrResolver build() {
            return new LegacyAttrResolver(Collections.unmodifiableMap(values)); // to unmodifiable
        }
    }

    /// Supplier that throws exception.
    @FunctionalInterface
    public interface ThrowableSupplier {
        IWenyanValue get() throws WenyanException;
    }
}
