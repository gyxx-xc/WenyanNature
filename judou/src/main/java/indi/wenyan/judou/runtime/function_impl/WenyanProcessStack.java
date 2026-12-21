package indi.wenyan.judou.runtime.function_impl;

import indi.wenyan.judou.api.values.IWenyanValue;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.NoSuchElementException;

/// warper of arraydeque
public final class WenyanProcessStack {
    private IWenyanValue[] data = new IWenyanValue[16];
    private int size;

    public void push(IWenyanValue v) {
        if (size == data.length) data = Arrays.copyOf(data, size << 1); // very less likely to reach
        data[size++] = v;
    }

    public IWenyanValue pop() {
        if (size == 0) throw new NoSuchElementException();
        return data[--size];
    }

    public IWenyanValue peek() {
        if (size == 0) return null;
        return data[size - 1];
    }
}
