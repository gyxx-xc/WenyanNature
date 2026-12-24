package indi.wenyan.judou.structure;

import indi.wenyan.judou.api.values.IWenyanValue;

import java.util.Arrays;

/// warper of arraydeque
public final class WenyanProcessStack {
    // NOTE: jvm magic make the push function itself 2x faster (5000ms -> 4500ms total) if using field
    private IWenyanValue first;
    private IWenyanValue second;
    private IWenyanValue third;
    private IWenyanValue[] rest;
    private int size;

    public void push(IWenyanValue v) {
        int s = size++;
        if (s == 0) {
            first = v;
            return;
        }
        if (s == 1) {
            second = v;
            return;
        }
        if (s == 2) {
            third = v;
            return;
        }
        int i = s - 3;
        IWenyanValue[] r = rest;
        if (r == null) {
            rest = r = new IWenyanValue[16];
        } else if (i == r.length) {
            rest = r = Arrays.copyOf(r, i << 1); // very less likely to reach
        }
        r[i] = v;
    }

    public IWenyanValue pop() {
        assert size > 0;
        int s = --size;
        if (s >= 3) return rest[s - 3];
        if (s == 2) return third;
        if (s == 1) return second;
        return first;
    }

    public IWenyanValue peek() {
        assert size > 0;
        int s = size - 1;
        if (s >= 3) return rest[s - 3];
        if (s == 2) return third;
        if (s == 1) return second;
        return first;
    }
}
