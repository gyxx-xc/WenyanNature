package indi.wenyan.judou.api.utils;

import indi.wenyan.judou.api.values.IWenyanValue;
import indi.wenyan.judou.api.values.exception.WenyanException;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/// This is currently a warper of unmodifiableMap, might change to other implementation method.
public class FastAttrResolver {
    private final Map<String, ThrowableSupplier> values;

    private FastAttrResolver(Map<String, ThrowableSupplier> values) {
        this.values = values;
    }

    public static ThrowableSupplier of(IWenyanValue value) {
        return () -> value;
    }

    public @Nullable IWenyanValue get(String symbol) throws WenyanException {
        ThrowableSupplier supplier = values.get(symbol);
        return supplier == null ? null : supplier.get();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private final HashMap<String, ThrowableSupplier> values = new HashMap<>();

        private Builder() {}

        @SuppressWarnings("unused")
        public Builder putAll(Map<String, ThrowableSupplier> values) {
            this.values.putAll(values);
            return this;
        }

        public Builder putAllStatic(Map<String, IWenyanValue> values) {
            values.forEach((s, v) -> this.values.put(s, () -> v));
            return this;
        }

        public Builder put(String symbol, IWenyanValue value) {
            values.put(symbol, () -> value);
            return this;
        }

        public Builder put(String symbol, ThrowableSupplier supplier) {
            values.put(symbol, supplier);
            return this;
        }

        public FastAttrResolver build() {
            return new FastAttrResolver(Collections.unmodifiableMap(values)); // to unmodifiable
        }
    }

    @FunctionalInterface
    public interface ThrowableSupplier {
        IWenyanValue get() throws WenyanException;
    }
}
