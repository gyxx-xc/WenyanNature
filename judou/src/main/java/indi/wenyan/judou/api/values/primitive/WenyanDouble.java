package indi.wenyan.judou.api.values.primitive;

import indi.wenyan.judou.api.WenyanType;
import indi.wenyan.judou.api.language.JudouTypeText;
import indi.wenyan.judou.api.utils.ChineseUtils;
import indi.wenyan.judou.api.utils.WenyanValues;
import indi.wenyan.judou.api.values.IWenyanComparable;
import indi.wenyan.judou.api.values.IWenyanComputable;
import indi.wenyan.judou.api.values.IWenyanNumber;
import indi.wenyan.judou.api.values.IWenyanValue;
import indi.wenyan.judou.api.values.WenyanLeftValue;
import indi.wenyan.judou.api.values.exception.WenyanException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/// Represents a double-precision floating point value in Wenyan language.
/// Supports arithmetic operations and comparisons.
public record WenyanDouble(double value)
        implements IWenyanComputable, IWenyanComparable, IWenyanNumber {
    public static final WenyanType<WenyanDouble> TYPE = new WenyanType<>(JudouTypeText.Double.string(), WenyanDouble.class);

    @Override
    public WenyanType<?> type() {
        return TYPE;
    }

    @Override
    public boolean is(WenyanType<?> type) {
        return type == WenyanString.TYPE || type.tClass.isInstance(this)
                || type == WenyanInteger.TYPE || type == WenyanBoolean.TYPE;
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends IWenyanValue> @Nullable T casting(WenyanType<T> type) {
        if (type == WenyanInteger.TYPE) {
            return (T) WenyanValues.of((int) value);
        }
        if (type == WenyanString.TYPE) {
            return (T) WenyanValues.of(toString());
        }
        if (type == WenyanBoolean.TYPE) {
            return (T) WenyanValues.of(value != 0);
        }
        return null;
    }

    private static double from(IWenyanValue other) throws WenyanException.WenyanTypeException {
        // instanceof fast path
        if (other instanceof WenyanDouble(double value1)) return value1;
        if (other instanceof WenyanLeftValue left) {
            IWenyanValue inner = left.getValue();
            if (inner instanceof WenyanDouble(double value1)) return value1;
        }
        return other.as(TYPE).value;
    }

    @Override
    public WenyanDouble add(IWenyanValue other) throws WenyanException.WenyanTypeException {
        return new WenyanDouble(value + from(other));
    }

    @Override
    public WenyanDouble subtract(IWenyanValue other) throws WenyanException.WenyanTypeException {
        return new WenyanDouble(value - from(other));
    }

    @Override
    public WenyanDouble multiply(IWenyanValue other) throws WenyanException.WenyanTypeException {
        return new WenyanDouble(value * from(other));
    }

    @Override
    public WenyanDouble divide(IWenyanValue other) throws WenyanException.WenyanTypeException {
        return new WenyanDouble(value / from(other));
    }

    @Override
    public int compareTo(IWenyanValue value) throws WenyanException.WenyanTypeException {
        return Double.compare(this.value, from(value));
    }

    @Override
    public @NotNull String toString() {
        // replace "點" with "又"
        return ChineseUtils.toChinese(value);
    }
}
