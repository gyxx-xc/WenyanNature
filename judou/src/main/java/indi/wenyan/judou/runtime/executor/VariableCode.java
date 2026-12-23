package indi.wenyan.judou.runtime.executor;

import indi.wenyan.judou.api.language.JudouExceptionText;
import indi.wenyan.judou.api.runtime.IWenyanRunner;
import indi.wenyan.judou.api.values.IWenyanValue;
import indi.wenyan.judou.api.values.WenyanLeftValue;
import indi.wenyan.judou.api.values.exception.WenyanException;
import indi.wenyan.judou.api.values.exception.WenyanUnreachedException;
import indi.wenyan.judou.runtime.function_impl.WenyanFrame;
import indi.wenyan.judou.structure.ParsableType;

/// Handles variable operations in the Wenyan interpreter.
public enum VariableCode {
    ;

    static void cast(int arg, IWenyanRunner thread) throws WenyanUnreachedException, WenyanException.WenyanTypeException {
        WenyanFrame runtime = thread.getCurrentRuntime();
        IWenyanValue value = runtime.getProcessStack().pop();
        IWenyanValue value1 = value.as(ParsableType.values()[arg].getType());
        runtime.getProcessStack().push(value1);
    }

    static void setValue(IWenyanRunner thread) throws WenyanException {
        WenyanFrame runtime = thread.getCurrentRuntime();
        IWenyanValue value = runtime.getProcessStack().pop();
        IWenyanValue variable = runtime.getProcessStack().pop();
        if (variable instanceof WenyanLeftValue lv) {
                lv.setValue(value);
        } else
            throw new WenyanException(JudouExceptionText.SetValueToNonLeftValue.string());
    }

    static void setValueRev(IWenyanRunner thread) throws WenyanException {
        WenyanFrame runtime = thread.getCurrentRuntime();
        IWenyanValue variable = runtime.getProcessStack().pop();
        IWenyanValue value = runtime.getProcessStack().pop();
        if (variable instanceof WenyanLeftValue lv) {
            lv.setValue(value);
        } else
            throw new WenyanException(JudouExceptionText.SetValueToNonLeftValue.string());
    }

    static void store(int arg, IWenyanRunner thread) throws WenyanUnreachedException {
        WenyanFrame runtime = thread.getCurrentRuntime();
        IWenyanValue value = runtime.getProcessStack().pop();
        runtime.setLocal(arg, WenyanLeftValue.varOf(value));
    }

    static void loadGlobal(int arg, IWenyanRunner thread) throws WenyanException {
        WenyanFrame runtime = thread.getCurrentRuntime();
        String id = runtime.getBytecode().getIdentifier(arg);
        IWenyanValue value = thread.getGlobalResolver().getGlobal(id);
        runtime.getProcessStack().push(value);
    }

    static void loadRef(int arg, IWenyanRunner thread) throws WenyanUnreachedException {
        WenyanFrame runtime = thread.getCurrentRuntime();
        IWenyanValue value = runtime.getReferences().get(arg);
        runtime.getProcessStack().push(value);
    }

    static void load(int arg, IWenyanRunner thread) throws WenyanUnreachedException {
        WenyanFrame runtime = thread.getCurrentRuntime();
        IWenyanValue value = runtime.getLocals().get(arg);
        runtime.getProcessStack().push(value);
    }
}
