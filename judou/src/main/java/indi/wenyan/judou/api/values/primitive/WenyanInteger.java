package indi.wenyan.judou.api.values.primitive;

import indi.wenyan.judou.api.WenyanType;
import indi.wenyan.judou.api.language.JudouExceptionText;
import indi.wenyan.judou.api.language.JudouTypeText;
import indi.wenyan.judou.api.utils.ChineseUtils;
import indi.wenyan.judou.api.utils.WenyanValues;
import indi.wenyan.judou.api.values.IWenyanComparable;
import indi.wenyan.judou.api.values.IWenyanComputable;
import indi.wenyan.judou.api.values.IWenyanNumber;
import indi.wenyan.judou.api.values.IWenyanValue;
import indi.wenyan.judou.api.values.WenyanLeftValue;
import indi.wenyan.judou.api.values.exception.WenyanException;
import indi.wenyan.judou.utils.NumberChineseFormatter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigInteger;

/// Represents an integer value in Wenyan language.
/// Supports arithmetic operations and comparisons.
public final class WenyanInteger implements IWenyanComputable, IWenyanComparable, IWenyanNumber {
    /// Fast representation for values that fit in a long; null bigValue means longValue is used.
    private final long longValue;
    private final @Nullable BigInteger bigValue;

    public static final WenyanType<WenyanInteger> TYPE = new WenyanType<>(JudouTypeText.Int.string(), WenyanInteger.class);

    private WenyanInteger(long value) {
        this.longValue = value;
        this.bigValue = null;
    }

    private WenyanInteger(@NotNull BigInteger value) {
        this.longValue = 0;
        this.bigValue = value;
    }

    public static WenyanInteger valueOf(long i) {
        return i >= IntegerCache.MIN_CACHE && i <= IntegerCache.MAX_CACHE ? IntegerCache.cache[(int) (i + 128)] : new WenyanInteger(i);
    }

    private static final BigInteger LONG_MIN = BigInteger.valueOf(Long.MIN_VALUE);
    private static final BigInteger LONG_MAX = BigInteger.valueOf(Long.MAX_VALUE);
    public static WenyanInteger valueOf(@NotNull BigInteger i) {
        if (i.bitLength() <= 63) {
            return valueOf(i.longValue());
        }
        if (i.compareTo(LONG_MIN) >= 0 && i.compareTo(LONG_MAX) <= 0) {
            return valueOf(i.longValue());
        }
        return new WenyanInteger(i);
    }

    private static WenyanInteger from(IWenyanValue other) throws WenyanException.WenyanTypeException {
        // instanceof fast path
        if (other instanceof WenyanInteger integer) return integer;
        if (other instanceof WenyanLeftValue left) {
            IWenyanValue inner = left.getValue();
            if (inner instanceof WenyanInteger integer) return integer;
        }
        return other.as(TYPE);
    }

    // in most cases, long is enough; and is much better for other to deal with
    public long value() throws WenyanException {
        if (bigValue != null) {
            throw new WenyanException(JudouExceptionText.IntegerOverflow.string());
        }
        return longValue;
    }

    @Override
    public IWenyanValue add(IWenyanValue other) throws WenyanException {
        WenyanInteger o = from(other);
        if (bigValue == null && o.bigValue == null) {
            try {
                return valueOf(Math.addExact(longValue, o.longValue));
            } catch (ArithmeticException ignore) {
                // fall through to BigInteger
            }
        }
        return valueOf(toBig().add(o.toBig()));
    }

    @Override
    public IWenyanValue subtract(IWenyanValue other) throws WenyanException {
        WenyanInteger o = from(other);
        if (bigValue == null && o.bigValue == null) {
            try {
                return valueOf(Math.subtractExact(longValue, o.longValue));
            } catch (ArithmeticException ignore) {
                // fall through to BigInteger
            }
        }
        return valueOf(toBig().subtract(o.toBig()));
    }

    @Override
    public IWenyanValue multiply(IWenyanValue other) throws WenyanException {
        WenyanInteger o = from(other);
        if (bigValue == null && o.bigValue == null) {
            try {
                return valueOf(Math.multiplyExact(longValue, o.longValue));
            } catch (ArithmeticException ignore) {
                // fall through to BigInteger
            }
        }
        return valueOf(toBig().multiply(o.toBig()));
    }

    @Override
    public IWenyanValue divide(IWenyanValue other) throws WenyanException {
        WenyanInteger o = from(other);
        if (bigValue == null && o.bigValue == null) {
            try {
                return valueOf(Math.divideExact(longValue, o.longValue));
            } catch (ArithmeticException ignore) {
                // fall through to BigInteger, including division by zero
            }
        }
        BigInteger divisorBig = o.toBig();
        if (divisorBig.signum() == 0) {
            throw new WenyanException(JudouExceptionText.DivisionByZero.string());
        }
        return WenyanValues.of(toBig().divide(divisorBig));
    }

    public WenyanInteger mod(WenyanInteger other) throws WenyanException {
        if (bigValue == null && other.bigValue == null) {
            if (other.longValue == 0) {
                throw new WenyanException(JudouExceptionText.DivisionByZero.string());
            }
            if (other.longValue != Long.MIN_VALUE) {
                long divisor = Math.abs(other.longValue);
                return valueOf(Math.floorMod(longValue, divisor));
            }
        }
        BigInteger divisor = other.toBig();
        if (divisor.signum() == 0) {
            throw new WenyanException(JudouExceptionText.DivisionByZero.string());
        }
        return valueOf(toBig().mod(divisor.abs()));
    }

    @Override
    public WenyanType<?> type() {
        return TYPE;
    }

    @Override
    public boolean is(WenyanType<?> type) {
        return type == WenyanString.TYPE || type.tClass.isInstance(this)
                || type == WenyanDouble.TYPE || type == WenyanBoolean.TYPE;
    }

    @SuppressWarnings("unchecked")
    @Override
    public @Nullable <T extends IWenyanValue> T casting(WenyanType<T> type) {
        if (type == WenyanDouble.TYPE) {
            return (T) WenyanValues.of(bigValue == null ? (double) longValue : bigValue.doubleValue());
        }
        if (type == WenyanString.TYPE) {
            return (T) WenyanValues.of(toString());
        }
        if (type == WenyanBoolean.TYPE) {
            return (T) WenyanValues.of(bigValue == null ? longValue != 0 : bigValue.signum() != 0);
        }
        return null;
    }

    private boolean equalsInteger(WenyanInteger other) {
        if (bigValue == null && other.bigValue == null)
            return longValue == other.longValue;
        return toBig().equals(other.toBig());
    }

    @Override
    public int compareTo(@NotNull IWenyanValue value) throws WenyanException.WenyanTypeException {
        WenyanInteger other = from(value);
        if (bigValue == null && other.bigValue == null)
            return Long.compare(longValue, other.longValue);
        return toBig().compareTo(other.toBig());
    }

    @Override
    public @NotNull String toString() {
        if (bigValue == null) {
            if (longValue >= Integer.MIN_VALUE && longValue <= Integer.MAX_VALUE)
                return NumberChineseFormatter.format((int) longValue);
            return ChineseUtils.toChinese(BigInteger.valueOf(longValue));
        }
        return ChineseUtils.toChinese(bigValue);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj instanceof WenyanInteger other) {
            return equalsInteger(other);
        }
        if (obj instanceof IWenyanValue wenyanValue) {
            try {
                return wenyanValue.is(TYPE) && equalsInteger(from(wenyanValue));
            } catch (WenyanException.WenyanTypeException ignored) {
                // unreached
            }
        }
        return false;
    }

    @Override
    public int hashCode() {
        return bigValue == null ? BigInteger.valueOf(longValue).hashCode() : bigValue.hashCode();
    }

    // since bigint cache only has 37 values, not good for int
    // cache copy from java.lang.Integer, and del some jdk magic
    private static final class IntegerCache {
        static final int MIN_CACHE = -128;
        static final int MAX_CACHE = 256;
        static final WenyanInteger[] cache;

        static {
            int size = MAX_CACHE - MIN_CACHE + 1;
            cache = new WenyanInteger[size];
            int j = -128;

            for (int i = 0; i < size; ++i) {
                cache[i] = new WenyanInteger(j++);
            }
        }
    }

    private BigInteger toBig() {
        return bigValue != null ? bigValue : BigInteger.valueOf(longValue);
    }
}
