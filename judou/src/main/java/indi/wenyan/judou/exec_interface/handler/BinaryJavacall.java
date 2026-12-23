package indi.wenyan.judou.exec_interface.handler;

import indi.wenyan.judou.utils.BuiltinBinaryOp;
import indi.wenyan.judou.api.language.JudouExceptionText;
import indi.wenyan.judou.api.runtime.IWenyanRunner;
import indi.wenyan.judou.api.values.IWenyanValue;
import indi.wenyan.judou.api.values.exception.WenyanException;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/// Fast synchronous binary operation handler used by the standard arithmetic,
/// comparison and boolean operators. The interpreter can call the binary form
/// directly without allocating an argument list.
public final class BinaryJavacall implements IJavacallHandler {

    private final boolean reduce;
    private final BuiltinBinaryOp op;

    public BinaryJavacall(BuiltinBinaryOp op) {
        this.reduce = op.reduce();
        this.op = op;
    }

    public IWenyanValue applyBinary(IWenyanValue a, IWenyanValue b) throws WenyanException {
        return op.apply(a, b);
    }

    @Override
    public void callWithReturn(@Nullable IWenyanValue self, IWenyanRunner thread, List<IWenyanValue> argsList,
                               Consumer<IWenyanValue> onReturn) throws WenyanException {
        IWenyanValue result;
        if (reduce) {
            if (argsList.size() <= 1)
                throw new WenyanException.WenyanVarException(JudouExceptionText.ArgsNumWrongRange.string(2, 156, argsList.size()));
            IWenyanValue value = argsList.getFirst();
            for (int i = 1; i < argsList.size(); i++) {
                value = op.apply(value, argsList.get(i));
            }
            result = value;
        } else {
            if (argsList.size() != 2)
                throw new WenyanException.WenyanVarException(JudouExceptionText.ArgsNumWrong.string(2, argsList.size()));
            result = op.apply(argsList.get(0), argsList.get(1));
        }
        onReturn.accept(result);
    }
}
