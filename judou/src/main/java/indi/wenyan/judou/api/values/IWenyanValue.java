package indi.wenyan.judou.api.values;

import indi.wenyan.judou.api.WenyanType;
import indi.wenyan.judou.api.language.JudouExceptionText;
import indi.wenyan.judou.api.utils.WenyanValues;
import indi.wenyan.judou.api.values.exception.WenyanException;
import indi.wenyan.judou.api.values.exception.WenyanUnreachedException;
import indi.wenyan.judou.api.values.primitive.WenyanDouble;
import indi.wenyan.judou.api.values.primitive.WenyanInteger;
import indi.wenyan.judou.api.values.primitive.WenyanString;
import indi.wenyan.judou.structure.ParsableType;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/// Interface for all Wenyan language values
public interface IWenyanValue {

    /// @return The type of this value
    WenyanType<?> type();

    /// Attempts to cast this value to the specified type
    ///
    /// @apiNote use [#as(WenyanType)] instead
    @Nullable
    @ApiStatus.Internal
    default <T extends IWenyanValue> T casting(WenyanType<T> type) {
        return null;
    }

    /// Casts this value to the specified type or throws exception
    ///
    /// @param type Target type
    /// @param <T>  Type parameter
    /// @return Cast value
    /// @throws WenyanException.WenyanTypeException If casting fails
    @SuppressWarnings("unchecked")
    default <T extends IWenyanValue> T as(WenyanType<T> type) throws WenyanException.WenyanTypeException {
        if (getClass() == type.tClass ||
                type.tClass.isInstance(this)) {
            return (T) this;
        }
        T casted = casting(type);
        if (casted != null) {
            return casted;
        } else if (type == WenyanString.TYPE) {
            return (T) WenyanValues.of(toString());
        }
        throw new WenyanException.WenyanTypeException(JudouExceptionText.CannotCast.string(type().toString(), type.toString()));
    }

    /// Checks if this value can be cast to the specified type
    ///
    /// @param type Target type
    /// @return True if this value can be cast to the target type
    default boolean is(WenyanType<?> type) {
        return type == WenyanString.TYPE || type.tClass.isInstance(this) || casting(type) != null;
    }

    /// Attempts to cast this value to the specified type and returns an Optional
    ///
    /// @param type Target type
    /// @param <T>  Type parameter
    /// @return Optional containing the cast value or empty if casting fails
    default <T extends IWenyanValue> Optional<T> tryAs(WenyanType<T> type) {
        try {
            if (is(type))
                return Optional.of(as(type));
            return Optional.empty();
        } catch (WenyanException.WenyanTypeException ignore) {
            // should unreach
            return Optional.empty();
        }
    }

    private static IWenyanValue unwrap(IWenyanValue value) {
        return value instanceof WenyanLeftValue left ? left.getValue() : value;
    }


    private static IWenyanComputable toComputable(IWenyanValue self, IWenyanValue other) throws WenyanException {
        WenyanType<?> otherType = other.type();

        // Cast self only when the second type is wider, make self not instanceof self type, go fast path otherwise
        if (otherType == WenyanString.TYPE && !(self instanceof WenyanString)) {
            return self.as(WenyanString.TYPE);
        }
        if (otherType == WenyanDouble.TYPE && !(self instanceof WenyanDouble) && !(self instanceof WenyanString)) {
            return self.as(WenyanDouble.TYPE);
        }

        // Fast path: self is already computable
        if (self instanceof IWenyanComputable left) {
            return left;
        }

        // Fall back to casting self to the common computable type
        return self.as(IWenyanComputable.TYPE);
    }

    static IWenyanValue add(IWenyanValue self, IWenyanValue other) throws WenyanException {
        IWenyanValue left = unwrap(self);
        IWenyanValue right = unwrap(other);
        if (left instanceof WenyanInteger a && right instanceof WenyanInteger b) return a.add(b);
        if (left instanceof WenyanDouble a && right instanceof WenyanDouble b) return a.add(b);
        return toComputable(self, other).add(other);
    }

    /// Subtracts two Wenyan values
    ///
    /// @param self  First value
    /// @param other Second value
    /// @return Result of subtraction
    /// @throws WenyanException If subtraction fails
    static IWenyanValue sub(IWenyanValue self, IWenyanValue other) throws WenyanException {
        IWenyanValue left = unwrap(self);
        IWenyanValue right = unwrap(other);
        if (left instanceof WenyanInteger a && right instanceof WenyanInteger b) return a.subtract(b);
        if (left instanceof WenyanDouble a && right instanceof WenyanDouble b) return a.subtract(b);
        return toComputable(self, other).subtract(other);
    }

    /// Multiplies two Wenyan values
    ///
    /// @param self  First value
    /// @param other Second value
    /// @return Result of multiplication
    /// @throws WenyanException If multiplication fails
    static IWenyanValue mul(IWenyanValue self, IWenyanValue other) throws WenyanException {
        IWenyanValue left = unwrap(self);
        IWenyanValue right = unwrap(other);
        if (left instanceof WenyanInteger a && right instanceof WenyanInteger b) return a.multiply(b);
        if (left instanceof WenyanDouble a && right instanceof WenyanDouble b) return a.multiply(b);
        return toComputable(self, other).multiply(other);
    }

    /// Divides two Wenyan values
    ///
    /// @param self  First value
    /// @param other Second value
    /// @return Result of division
    /// @throws WenyanException If division fails
    static IWenyanValue div(IWenyanValue self, IWenyanValue other) throws WenyanException {
        IWenyanValue left = unwrap(self);
        IWenyanValue right = unwrap(other);
        if (left instanceof WenyanInteger a && right instanceof WenyanInteger b) return a.divide(b);
        if (left instanceof WenyanDouble a && right instanceof WenyanDouble b) return a.divide(b);
        return toComputable(self, other).divide(other);
    }

    /// Calculates modulus of two Wenyan integers
    ///
    /// @param self  First value
    /// @param other Second value
    /// @return Result of modulus operation
    /// @throws WenyanException If operation fails
    static WenyanInteger mod(IWenyanValue self, IWenyanValue other) throws WenyanException {
        IWenyanValue leftValue = unwrap(self);
        IWenyanValue rightValue = unwrap(other);
        if (leftValue instanceof WenyanInteger left && rightValue instanceof WenyanInteger right) {
            return left.mod(right);
        }
        WenyanInteger left = self.as(WenyanInteger.TYPE);
        WenyanInteger right = other.as(WenyanInteger.TYPE);
        return left.mod(right);
    }

    /// Checks equality between two Wenyan values
    ///
    /// @param self  First value
    /// @param other Second value
    /// @return True if values are equal
    /// @throws WenyanException If comparison fails
    static boolean equals(IWenyanValue self, IWenyanValue other) throws WenyanException {
        IWenyanValue right = unwrap(self);
        if (right.type() == WenyanDouble.TYPE) {
            return self.as(WenyanDouble.TYPE).equals(right);
        }
        return self.equals(other);
    }

    private static IWenyanComparable toComparable(IWenyanValue self, IWenyanValue other) throws WenyanException {
        // Cast self only when the second type is wider
        if (other.type() == WenyanDouble.TYPE && !(self instanceof WenyanDouble)) {
            return self.as(WenyanDouble.TYPE);
        }

        // Fast path: self is already comparable
        if (self instanceof IWenyanComparable left) {
            return left;
        }

        // Fall back to casting self to the common comparable type
        return self.as(IWenyanComparable.TYPE);
    }

    /// Compares two Wenyan values
    ///
    /// @param self  First value
    /// @param other Second value
    /// @return Comparison result (negative, zero, positive)
    /// @throws WenyanException If comparison fails
    static int compareTo(IWenyanValue self, IWenyanValue other) throws WenyanException {
        IWenyanValue left = unwrap(self);
        IWenyanValue right = unwrap(other);
        if (left instanceof WenyanInteger a && right instanceof WenyanInteger b) return a.compareTo(b);
        if (left instanceof WenyanDouble a && right instanceof WenyanDouble b) return a.compareTo(b);
        return toComparable(self, other).compareTo(other);
    }


    /// Creates an empty value of the specified type
    ///
    /// @param type Target type
    /// @return Empty value of the specified type
    static IWenyanValue emptyOf(ParsableType type) throws WenyanException {
        return switch (type) {
            case NUMBER -> WenyanValues.of(0);
            case STRING -> WenyanValues.of("");
            case BOOLEAN -> WenyanValues.of(false);
            default -> throw new WenyanUnreachedException();
        };
    }
}
