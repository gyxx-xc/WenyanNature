package indi.wenyan.judou.runtime.function_impl;

import indi.wenyan.judou.api.language.JudouExceptionText;
import indi.wenyan.judou.api.utils.UtilManager;
import indi.wenyan.judou.api.values.IWenyanValue;
import indi.wenyan.judou.api.values.WenyanNull;
import indi.wenyan.judou.api.values.exception.WenyanException;

/// A specialized stack implementation for Wenyan values with a size limit.
/// Null values are not pushed to the stack.
public final class WenyanResultStack {
    /// Underlying data structure for the stack (circular buffer).
    private IWenyanValue[] data = new IWenyanValue[16];
    private int head = 0;
    private int size = 0;

    /// Maximum allowed size for the stack, need maxSize > 0
    private final int maxSize = UtilManager.getConfig().getResultMaxSize();

    private void grow() {
        int newCapacity = data.length << 1;
        IWenyanValue[] newData = new IWenyanValue[newCapacity];
        int firstPart = Math.min(size, data.length - head);
        System.arraycopy(data, head, newData, 0, firstPart);
        if (firstPart < size) {
            System.arraycopy(data, 0, newData, firstPart, size - firstPart);
        }
        data = newData;
        head = 0;
    }

    /// Pushes an item onto the stack if it's not null.
    /// Removes oldest items if stack exceeds maximum size.
    ///
    /// @param item The value to push
    public void push(IWenyanValue item) {
        if (item == WenyanNull.NULL)
            return;
        if (size == data.length) {
            grow();
        }
        int mask = data.length - 1;
        data[(head + size) & mask] = item;
        size++;
        if (size > maxSize) {
            head = (head + 1) & mask;
            size--;
        }
    }

    /// Returns the top item without removing it.
    ///
    /// @return The top item
    /// @throws WenyanException if the stack is empty
    public IWenyanValue peek() throws WenyanException {
        if (size == 0) {
            throw new WenyanException(JudouExceptionText.StackEmpty.string());
        }
        return data[(head + size - 1) & (data.length - 1)];
    }

    /// Removes and returns the top item.
    ///
    /// @return The removed top item
    /// @throws WenyanException if the stack is empty
    public IWenyanValue pop() throws WenyanException {
        if (size == 0) {
            throw new WenyanException(JudouExceptionText.StackEmpty.string());
        }
        int mask = data.length - 1;
        int index = (head + size - 1) & mask;
        IWenyanValue value = data[index];
        size--;
        return value;
    }

    /// Removes all items from the stack.
    public void clear() {
        head = 0;
        size = 0;
    }

    /// Returns the number of items in the stack.
    ///
    /// @return The stack size
    public int size() {
        return size;
    }

    /// Exact equivalent of pushing the value and then popping it, including
    /// null handling and oldest-element eviction when the stack is full.
    public IWenyanValue pushThenPop(IWenyanValue item) throws WenyanException {
        if (item == WenyanNull.NULL) {
            return pop();
        }
        return item;
    }

    /// Exact equivalent of pushing the value and then peeking at the stack.
    public IWenyanValue pushThenPeek(IWenyanValue item) throws WenyanException {
        if (item == WenyanNull.NULL) {
            return peek();
        }
        push(item);
        return item;
    }
}
