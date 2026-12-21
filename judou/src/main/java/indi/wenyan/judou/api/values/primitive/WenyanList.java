package indi.wenyan.judou.api.values.primitive;

import indi.wenyan.judou.api.WenyanType;
import indi.wenyan.judou.api.language.JudouExceptionText;
import indi.wenyan.judou.api.language.JudouTypeText;
import indi.wenyan.judou.api.language.Symbol;
import indi.wenyan.judou.api.utils.FastAttrResolver;
import indi.wenyan.judou.api.utils.WenyanValues;
import indi.wenyan.judou.api.values.IWenyanObject;
import indi.wenyan.judou.api.values.IWenyanValue;
import indi.wenyan.judou.api.values.IWenyanWarperValue;
import indi.wenyan.judou.api.values.exception.WenyanException;
import indi.wenyan.judou.exec_interface.handler.WenyanInlineJavacall;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/// A Wenyan array list implementation that wraps a Java List.
///
/// to make the list element mutable, use the left value as the element
/// to make the list immutable, use an immutable list as the value
public final class WenyanList
        implements IWenyanWarperValue<List<IWenyanValue>>, IWenyanObject {
    public static final WenyanType<WenyanList> TYPE = new WenyanType<>(JudouTypeText.List.string(), WenyanList.class);

    private static final Map<String, IWenyanValue> SHARED_ATTRS = Map.ofEntries(
            Map.entry(Symbol.ARRAY_GET_ID, new WenyanInlineJavacall((self, args) -> {
                if (args.size() != 1)
                    throw new WenyanException.WenyanVarException(JudouExceptionText.ArgsNumWrong.string(1, args.size()));
                return self.as(TYPE).get((int) args.getFirst().as(WenyanInteger.TYPE).value());
            })),
            Map.entry(Symbol.ITER_ID, new WenyanInlineJavacall((self, args) -> {
                if (!args.isEmpty())
                    throw new WenyanException.WenyanVarException(JudouExceptionText.ArgsNumWrong.string(1, args.size()));
                return new WenyanIterator(self.as(TYPE).value.iterator());
            })),
            Map.entry(Symbol.LIST_REMOVE_ID, new WenyanInlineJavacall((self, args) -> {
                if (args.size() != 1)
                    throw new WenyanException.WenyanVarException(JudouExceptionText.ArgsNumWrong.string(1, args.size()));
                return WenyanValues.of(self.as(TYPE).value.remove(args.getFirst()));
            })),
            Map.entry(Symbol.LIST_INCLUDE_ID, new WenyanInlineJavacall((self, args) -> {
                if (args.size() != 1)
                    throw new WenyanException.WenyanVarException(JudouExceptionText.ArgsNumWrong.string(1, args.size()));
                return WenyanValues.of(self.as(TYPE).value.contains(args.getFirst()));
            })),
            Map.entry(Symbol.LIST_CLEAR_ID, new WenyanInlineJavacall((self, args) -> {
                if (!args.isEmpty())
                    throw new WenyanException.WenyanVarException(JudouExceptionText.ArgsNumWrong.string(0, args.size()));
                self.as(TYPE).value.clear();
                return self;
            })),
            Map.entry(Symbol.LIST_NON_EMPTY_ID, new WenyanInlineJavacall((self, args) -> {
                if (!args.isEmpty())
                    throw new WenyanException.WenyanVarException(JudouExceptionText.ArgsNumWrong.string(0, args.size()));
                return WenyanValues.of(!self.as(TYPE).value.isEmpty());
            })),
            Map.entry(Symbol.LIST_INDEX_ID, new WenyanInlineJavacall((self, args) -> {
                if (args.size() != 1)
                    throw new WenyanException.WenyanVarException(JudouExceptionText.ArgsNumWrong.string(1, args.size()));
                return WenyanValues.of(self.as(TYPE).value.indexOf(args.getFirst()) + 1); // 1-based index
            })),
            Map.entry(Symbol.LIST_SUBLIST_ID, new WenyanInlineJavacall((self, args) -> {
                if (args.size() != 2)
                    throw new WenyanException.WenyanVarException(JudouExceptionText.ArgsNumWrong.string(2, args.size()));
                int fromIndex = (int) args.getFirst().as(WenyanInteger.TYPE).value() - 1; // 1-based to 0-based
                int toIndex = (int) args.get(1).as(WenyanInteger.TYPE).value(); // 1-based
                return WenyanValues.of(self.as(TYPE).value.subList(fromIndex, toIndex));
            }))
    );

    private static final FastAttrResolver STATIC_ATTRS = FastAttrResolver.of(SHARED_ATTRS);

    private final List<IWenyanValue> value;

    public WenyanList(List<IWenyanValue> value) {
        this.value = value;
    }

    public WenyanList() {
        this(new ArrayList<>());
    }

    /// Adds a value to this list.
    ///
    /// @param wenyanValue the value to add
    public void add(IWenyanValue wenyanValue) {
        value.add(wenyanValue);
    }

    /// Gets a value from this list at the specified index.
    /// Note: Wenyan uses 1-based indexing.
    ///
    /// @param index the 1-based index
    /// @return the value at the specified index
    /// @throws WenyanException if the index is out of bounds
    public IWenyanValue get(int index) throws WenyanException {
        if (index < 1 || index > value.size())
            throw new WenyanException.WenyanDataException(JudouExceptionText.IndexOutOfBounds.string());
        return value.get(index - 1);
    }

    @Override
    public IWenyanValue getAttribute(String name) throws WenyanException {
        //noinspection StringEquality
        if (name == Symbol.LONG_ID || Symbol.LONG_ID.equals(name))
            return WenyanValues.of(value.size());
        IWenyanValue attribute = STATIC_ATTRS.get(name);
        if (attribute == null)
            throw new WenyanException(JudouExceptionText.NoAttribute.string(name));
        return attribute;
    }

    @SuppressWarnings("unchecked")
    @Override
    public @Nullable <T extends IWenyanValue> T casting(WenyanType<T> type) {
        if (type == WenyanBoolean.TYPE) {
            return (T) WenyanValues.of(!value.isEmpty());
        }
        return null;
    }

    @Override
    public WenyanType<?> type() {
        return TYPE;
    }

    @Override
    public boolean is(WenyanType<?> type) {
        return type == WenyanString.TYPE || type.tClass.isInstance(this)
                || type == WenyanBoolean.TYPE;
    }

    @Override
    public List<IWenyanValue> value() {
        return value;
    }

    @Override
    public @NotNull String toString() {
        return value.toString();
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof IWenyanValue otherValue)) return false;
        try {
            if (!otherValue.is(TYPE)) return false;
            WenyanList list = otherValue.as(TYPE);
            int size = value.size();
            if (size != list.value.size()) return false;
            for (int i = 0; i < size; i++) {
                if (!IWenyanValue.equals(value.get(i), list.value.get(i))) return false;
            }
            return true;
        } catch (WenyanException ignore) {
            return false;
        }
    }

    /// Wrapper for an iterator of Wenyan values.
    /// Used for iteration operations in the language.
    public static final class WenyanIterator
            implements IWenyanWarperValue<Iterator<IWenyanValue>> {
        public static final WenyanType<WenyanIterator> TYPE = new WenyanType<>(JudouTypeText.Iterator.string(), WenyanIterator.class);
        private final Iterator<IWenyanValue> value;

        WenyanIterator(Iterator<IWenyanValue> value) {
            this.value = value;
        }

        @Override
        public WenyanType<?> type() {
            return TYPE;
        }

        @Override
        public Iterator<IWenyanValue> value() {
            return value;
        }
    }
}
